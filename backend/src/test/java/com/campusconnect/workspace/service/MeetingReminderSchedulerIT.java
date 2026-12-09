package com.campusconnect.workspace.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import javax.sql.DataSource;

import com.campusconnect.testutil.MysqlIntegrationTestDatabase;
import com.campusconnect.notification.port.events.NotificationEventPort;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.springframework.core.io.FileSystemResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.transaction.support.TransactionTemplate;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class MeetingReminderSchedulerIT {

    private static final String DATABASE_SUFFIX =
            UUID.randomUUID().toString().replace("-", "").substring(0, 16);
    private static final Instant NOW = Instant.parse("2026-03-05T03:15:00Z");
    private static final LocalDate MEETING_DATE = LocalDate.of(2026, 3, 5);
    private static final LocalTime MEETING_START = LocalTime.of(10, 0);

    private static final MysqlIntegrationTestDatabase MYSQL =
            MysqlIntegrationTestDatabase.create("reminders_" + DATABASE_SUFFIX);

    private JdbcTemplate jdbc;
    private TransactionTemplate transactions;
    private DataSource dataSource;

    @AfterAll
    void closeDatabase() {
        MYSQL.close();
    }

    @BeforeAll
    void createSchema() {
        dataSource = new DriverManagerDataSource(
                MYSQL.getJdbcUrl(), MYSQL.getUsername(), MYSQL.getPassword());
        jdbc = new JdbcTemplate(dataSource);
        jdbc.execute("""
                create table users (
                    user_id bigint unsigned not null primary key,
                    name varchar(150) not null
                ) engine=InnoDB
                """);
        jdbc.execute("""
                create table meeting_statuses (
                    meeting_status_id tinyint unsigned not null primary key,
                    code varchar(40) not null unique
                ) engine=InnoDB
                """);
        jdbc.execute("""
                create table faculty_availability_slots (
                    slot_id bigint unsigned not null primary key,
                    slot_date date not null,
                    start_time time not null,
                    end_time time not null,
                    location_note varchar(255) null
                ) engine=InnoDB
                """);
        jdbc.execute("""
                create table meeting_requests (
                    meeting_id bigint unsigned not null primary key,
                    slot_id bigint unsigned not null,
                    faculty_id bigint unsigned not null,
                    student_id bigint unsigned not null,
                    meeting_status_id tinyint unsigned not null
                ) engine=InnoDB
                """);
        new ResourceDatabasePopulator(new FileSystemResource(
                Path.of("..", "database", "schema", "V10__meeting_reminder_delivery.sql").toFile()))
                .execute(dataSource);
        transactions = new TransactionTemplate(new DataSourceTransactionManager(dataSource));
    }

    @BeforeEach
    void seedMeeting() {
        jdbc.update("delete from meeting_reminder_deliveries");
        jdbc.update("delete from meeting_requests");
        jdbc.update("delete from faculty_availability_slots");
        jdbc.update("delete from meeting_statuses");
        jdbc.update("delete from users");
        jdbc.update("insert into users (user_id, name) values (20, 'Student'), (30, 'Faculty')");
        jdbc.update("insert into meeting_statuses values (1, 'APPROVED'), (2, 'CANCELLED'), (3, 'REJECTED')");
        jdbc.update(
                "insert into faculty_availability_slots values (70, ?, ?, ?, ?)",
                MEETING_DATE,
                MEETING_START,
                LocalTime.of(10, 30),
                "Room 12");
        jdbc.update(
                "insert into meeting_requests values (81, 70, 30, 20, 1)");
    }

    @Test
    void reconcilesSlotChangesAndCancelsMeetingsThatAreNoLongerApproved() {
        MeetingReminderScheduler scheduler = scheduler(mock(NotificationEventPort.class));

        scheduler.schedule(81L);
        assertThat(jdbc.queryForObject(
                "select count(*) from meeting_reminder_deliveries where delivery_status = 'PENDING'",
                Integer.class)).isEqualTo(2);

        jdbc.update(
                "update faculty_availability_slots set start_time = ? where slot_id = 70",
                LocalTime.of(11, 0));
        transactions.executeWithoutResult(status -> scheduler.reconcileUpcomingMeetings());

        assertThat(jdbc.queryForObject(
                """
                select count(*) from meeting_reminder_deliveries
                where meeting_start_local = ? and delivery_status = 'CANCELLED'
                """,
                Integer.class,
                LocalDateTime.of(MEETING_DATE, MEETING_START))).isEqualTo(2);
        assertThat(jdbc.queryForObject(
                """
                select count(*) from meeting_reminder_deliveries
                where meeting_start_local = ? and delivery_status = 'PENDING'
                """,
                Integer.class,
                LocalDateTime.of(MEETING_DATE, LocalTime.of(11, 0)))).isEqualTo(2);

        jdbc.update("update meeting_requests set meeting_status_id = 2 where meeting_id = 81");
        transactions.executeWithoutResult(status -> scheduler.reconcileUpcomingMeetings());
        assertThat(jdbc.queryForObject(
                "select count(*) from meeting_reminder_deliveries where delivery_status = 'PENDING'",
                Integer.class)).isZero();

        jdbc.update("update meeting_requests set meeting_status_id = 1 where meeting_id = 81");
        transactions.executeWithoutResult(status -> scheduler.reconcileUpcomingMeetings());
        assertThat(jdbc.queryForObject(
                "select count(*) from meeting_reminder_deliveries where delivery_status = 'PENDING'",
                Integer.class)).isEqualTo(2);
    }

    @Test
    void competingSchedulersSkipLockedRowsAndPendingRowsRecoverAfterLockRelease() throws Exception {
        NotificationEventPort notificationEventPort = mock(NotificationEventPort.class);
        MeetingReminderScheduler scheduler = scheduler(notificationEventPort);
        jdbc.update(
                """
                insert into meeting_reminder_deliveries (
                    meeting_id, recipient_user_id, reminder_interval_minutes,
                    meeting_start_local, scheduled_at_utc, delivery_status
                ) values (81, 20, 60, ?, ?, 'PENDING')
                """,
                LocalDateTime.of(MEETING_DATE, MEETING_START),
                LocalDateTime.ofInstant(NOW.minusSeconds(60), ZoneOffset.UTC));
        Long reminderId = jdbc.queryForObject(
                "select reminder_id from meeting_reminder_deliveries where meeting_id = 81",
                Long.class);

        CountDownLatch rowLocked = new CountDownLatch(1);
        CountDownLatch releaseLock = new CountDownLatch(1);
        ExecutorService executor = Executors.newSingleThreadExecutor();
        try {
            var lockHolder = executor.submit(() -> transactions.executeWithoutResult(status -> {
                jdbc.queryForObject(
                        "select reminder_id from meeting_reminder_deliveries where reminder_id = ? for update",
                        Long.class,
                        reminderId);
                rowLocked.countDown();
                try {
                    if (!releaseLock.await(10, TimeUnit.SECONDS)) {
                        throw new IllegalStateException("Timed out waiting to release the reminder row lock.");
                    }
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    throw new IllegalStateException("The reminder row lock wait was interrupted.", exception);
                }
            }));
            assertThat(rowLocked.await(5, TimeUnit.SECONDS)).isTrue();

            transactions.executeWithoutResult(status -> scheduler.dispatchDueReminders());
            verifyNoInteractions(notificationEventPort);
            assertThat(jdbc.queryForObject(
                    "select delivery_status from meeting_reminder_deliveries where reminder_id = ?",
                    String.class,
                    reminderId))
                    .isEqualTo("PENDING");

            releaseLock.countDown();
            lockHolder.get(10, TimeUnit.SECONDS);
            transactions.executeWithoutResult(status -> scheduler.dispatchDueReminders());

            verify(notificationEventPort).createAll(argThat(events ->
                    events.size() == 1 && events.get(0).recipientUserId() == 20L));
            assertThat(jdbc.queryForObject(
                    "select delivery_status from meeting_reminder_deliveries where reminder_id = ?",
                    String.class,
                    reminderId)).isEqualTo("PROCESSED");
        } finally {
            releaseLock.countDown();
            executor.shutdownNow();
        }
    }

    private MeetingReminderScheduler scheduler(NotificationEventPort notificationEventPort) {
        return new MeetingReminderScheduler(
                jdbc,
                notificationEventPort,
                ZoneId.of("Asia/Kolkata"),
                List.of(30),
                100,
                Clock.fixed(NOW, ZoneOffset.UTC));
    }
}
