package com.campusconnect.notification.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.file.Path;
import java.util.Base64;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import javax.sql.DataSource;

import com.campusconnect.auth.port.notification.NotificationRecipient;
import com.campusconnect.auth.port.notification.NotificationRecipientPort;
import com.campusconnect.notification.dto.NotificationPreferencesResponse;
import com.campusconnect.notification.email.EmailPayloadCipher;
import com.campusconnect.notification.email.EmailOutboxRepository;
import com.campusconnect.notification.email.EmailOutboxService;
import com.campusconnect.notification.port.events.NotificationEmailTemplate;
import com.campusconnect.notification.port.events.NotificationEvent;
import com.campusconnect.notification.port.events.NotificationEventPort;
import com.campusconnect.notification.port.events.NotificationKind;
import com.campusconnect.notification.service.AccountNotificationAdapter;
import com.campusconnect.notification.service.EmailService;
import com.campusconnect.notification.service.NotificationService;
import com.campusconnect.testutil.MysqlIntegrationTestDatabase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.springframework.core.io.FileSystemResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.ObjectMapper;

import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class NotificationRepositoryIT {

    private static final String DATABASE_SUFFIX =
            UUID.randomUUID().toString().replace("-", "").substring(0, 16);

    private static final MysqlIntegrationTestDatabase MYSQL =
            MysqlIntegrationTestDatabase.create("notifications_" + DATABASE_SUFFIX);

    private JdbcTemplate jdbc;
    private NotificationRepository notificationRepository;
    private NotificationPreferencesRepository preferencesRepository;

    @AfterAll
    void closeDatabase() {
        MYSQL.close();
    }

    @BeforeAll
    void setUp() {
        DataSource dataSource = new DriverManagerDataSource(
                MYSQL.getJdbcUrl(), MYSQL.getUsername(), MYSQL.getPassword());
        jdbc = new JdbcTemplate(dataSource);
        jdbc.execute("""
                create table users (
                    user_id bigint unsigned not null primary key
                ) engine=InnoDB
                """);
        jdbc.execute("""
                create table notification_types (
                    notification_type_id tinyint unsigned not null primary key,
                    code varchar(40) not null unique
                ) engine=InnoDB
                """);
        jdbc.execute("""
                create table notification_statuses (
                    notification_status_id tinyint unsigned not null primary key,
                    code varchar(40) not null unique
                ) engine=InnoDB
                """);
        jdbc.execute("""
                create table notifications (
                    notification_id bigint unsigned not null auto_increment primary key,
                    recipient_user_id bigint unsigned not null,
                    notification_type_id tinyint unsigned not null,
                    notification_status_id tinyint unsigned not null default 1,
                    title varchar(200) not null,
                    body varchar(1000) null,
                    action_url varchar(512) null,
                    entity_type varchar(50) null,
                    entity_id bigint unsigned null,
                    created_at timestamp not null default current_timestamp,
                    read_at datetime null
                ) engine=InnoDB
                """);
        jdbc.update(
                "insert into notification_types values "
                        + "(1, 'MEETING'), (2, 'ANNOUNCEMENT'), (3, 'ACCOUNT')");
        jdbc.update("insert into notification_statuses values (1, 'UNREAD'), (2, 'READ')");

        new ResourceDatabasePopulator(new FileSystemResource(
                Path.of("..", "database", "schema", "V8__email_delivery_outbox.sql").toFile()))
                .execute(dataSource);
        new ResourceDatabasePopulator(new FileSystemResource(
                Path.of("..", "database", "schema", "V9__notification_management.sql").toFile()))
                .execute(dataSource);
        notificationRepository = new NotificationRepository(jdbc);
        preferencesRepository = new NotificationPreferencesRepository(jdbc);
    }

    @BeforeEach
    void seedUsers() {
        jdbc.update("delete from email_outbox");
        jdbc.update("delete from notifications");
        jdbc.update("delete from notification_preferences");
        jdbc.update("delete from users");
        jdbc.update("insert into users (user_id) values (11), (12)");
    }

    @Test
    void migrationSupportsPerRecipientDeduplicationHistoryAndPreferenceDefaults() {
        NotificationEvent firstRecipientEvent = event(11L);
        NotificationEvent secondRecipientEvent = event(12L);
        String sharedEventHash = "ab".repeat(32);

        notificationRepository.createIfAbsent(firstRecipientEvent, sharedEventHash);
        notificationRepository.createIfAbsent(firstRecipientEvent, sharedEventHash);
        notificationRepository.createIfAbsent(secondRecipientEvent, sharedEventHash);

        assertThat(jdbc.queryForObject("select count(*) from notifications", Integer.class))
                .isEqualTo(2);
        assertThat(notificationRepository.findForRecipient(11L, 10, 0))
                .hasSize(1)
                .first()
                .satisfies(item -> {
                    assertThat(item.title()).isEqualTo("Meeting update");
                    assertThat(item.read()).isFalse();
                });

        assertThat(preferencesRepository.findForUser(11L))
                .isEqualTo(NotificationPreferencesResponse.defaults());
        NotificationPreferencesResponse updated =
                new NotificationPreferencesResponse(true, false, false, true, true, true, true);
        preferencesRepository.save(11L, updated);
        assertThat(preferencesRepository.findForUser(11L)).isEqualTo(updated);
    }

    @Test
    void notificationAndEncryptedOutboxShareTransactionAndRemainRecipientScoped() {
        NotificationRecipientPort recipientPort = mock(NotificationRecipientPort.class);
        when(recipientPort.findRecipients(anyCollection()))
                .thenReturn(Map.of(
                        11L, new NotificationRecipient(
                                11L, "Test Student", "student@example.test"),
                        12L, new NotificationRecipient(
                                12L, "Other Student", "not-an-email-address")));
        byte[] key = new byte[32];
        EmailPayloadCipher cipher = new EmailPayloadCipher(
                new ObjectMapper(), Base64.getEncoder().encodeToString(key));
        EmailOutboxRepository outboxRepository = new EmailOutboxRepository(jdbc);
        EmailOutboxService outboxService = new EmailOutboxService(
                outboxRepository, cipher, 10, 60, 5, 1, 60);
        EmailService emailService = new EmailService(outboxService, "https://campus.test");
        NotificationService notificationService = new NotificationService(
                notificationRepository,
                preferencesRepository,
                recipientPort,
                emailService,
                "https://campus.test");
        TransactionTemplate transactions = new TransactionTemplate(
                new DataSourceTransactionManager(jdbc.getDataSource()));
        NotificationEvent validEvent = announcementEvent(11L, "delivery:55");

        transactions.executeWithoutResult(status -> {
            notificationService.create(validEvent);
            notificationService.create(validEvent);
        });

        assertThat(jdbc.queryForObject(
                "select count(*) from notifications where recipient_user_id = 11 and entity_id = 55",
                Integer.class)).isEqualTo(1);
        assertThat(jdbc.queryForObject("select count(*) from email_outbox", Integer.class))
                .isEqualTo(1);
        assertThat(notificationRepository.findForRecipient(11L, 10, 0))
                .anySatisfy(notification ->
                        assertThat(notification.entityId()).isEqualTo(55L));
        assertThat(notificationRepository.findForRecipient(12L, 10, 0))
                .noneSatisfy(notification ->
                        assertThat(notification.entityId()).isEqualTo(55L));

        NotificationEvent invalidEmailEvent = announcementEvent(12L, "delivery:56");
        assertThatThrownBy(() -> transactions.executeWithoutResult(
                status -> notificationService.create(invalidEmailEvent)))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(jdbc.queryForObject(
                "select count(*) from notifications where recipient_user_id = 12 and entity_id = 56",
                Integer.class)).isZero();
        assertThat(jdbc.queryForObject("select count(*) from email_outbox", Integer.class))
                .isEqualTo(1);
    }

    @Test
    void accountMeetingAndAnnouncementEventsQueueTheirExistingTemplates() {
        NotificationService service = notificationService(recipientPortForTestUsers());
        AccountNotificationAdapter accountNotifications = new AccountNotificationAdapter(service);
        NotificationEventPort events = service;
        TransactionTemplate transactions = new TransactionTemplate(
                new DataSourceTransactionManager(jdbc.getDataSource()));

        transactions.executeWithoutResult(status -> {
            accountNotifications.accountStatusChanged(
                    11L,
                    "ACTIVE",
                    "USER_APPROVED",
                    LocalDateTime.of(2026, 12, 8, 12, 0));
            accountNotifications.accountStatusChanged(
                    11L,
                    "REJECTED",
                    "USER_REJECTED",
                    LocalDateTime.of(2026, 12, 8, 12, 1));
            events.create(new NotificationEvent(
                    "meeting:81:reminder:60:student:11",
                    11L,
                    NotificationKind.MEETING,
                    "Upcoming meeting",
                    "Your meeting starts soon.",
                    "MEETING",
                    81L,
                    "/student/meetings",
                    NotificationEmailTemplate.MEETING_REMINDER,
                    "View meeting",
                    Map.of("When", "Tomorrow")));
            events.create(announcementEvent(11L, "announcement:501:student:11"));
        });

        assertThat(jdbc.queryForList(
                "select template_type from email_outbox",
                String.class))
                .containsExactlyInAnyOrder(
                        "ACCOUNT_APPROVAL",
                        "ACCOUNT_REJECTION",
                        "MEETING_REMINDER",
                        "ANNOUNCEMENT");
        assertThat(jdbc.queryForObject("select count(*) from notifications", Integer.class))
                .isEqualTo(4);
        assertThat(jdbc.queryForList(
                "select payload_ciphertext from email_outbox",
                byte[].class))
                .allSatisfy(ciphertext -> assertThat(ciphertext).isNotEmpty());
    }

    @Test
    void emailDisabledPreferenceKeepsInAppNotificationButDoesNotQueueEmail() {
        preferencesRepository.save(
                11L,
                new NotificationPreferencesResponse(true, false, false, true, true, true, true));
        NotificationService service = notificationService(recipientPortForTestUsers());
        TransactionTemplate transactions = new TransactionTemplate(
                new DataSourceTransactionManager(jdbc.getDataSource()));

        transactions.executeWithoutResult(status ->
                service.create(announcementEvent(11L, "announcement:502:student:11")));

        assertThat(jdbc.queryForObject("select count(*) from notifications", Integer.class))
                .isEqualTo(1);
        assertThat(jdbc.queryForObject("select count(*) from email_outbox", Integer.class))
                .isZero();
    }

    @Test
    void verificationTokenIsNotWrittenToNotificationHistory() {
        EmailService emailService = emailService();
        NotificationService notificationService = notificationService(recipientPortForTestUsers());
        AccountNotificationAdapter accountNotifications =
                new AccountNotificationAdapter(notificationService);
        TransactionTemplate transactions = new TransactionTemplate(
                new DataSourceTransactionManager(jdbc.getDataSource()));

        transactions.executeWithoutResult(status -> {
            emailService.sendVerificationEmail(
                    "student@example.test", "Test Student", "notification-history-test-token");
            accountNotifications.registrationCompleted(11L, "STUDENT", List.of());
        });

        assertThat(jdbc.queryForObject(
                "select count(*) from notifications where body like '%notification-history-test-token%'",
                Integer.class)).isZero();
        byte[] ciphertext = jdbc.queryForObject(
                "select payload_ciphertext from email_outbox", byte[].class);
        assertThat(new String(ciphertext, java.nio.charset.StandardCharsets.UTF_8)
                .contains("notification-history-test-token")).isFalse();
    }

    private static NotificationEvent announcementEvent(long recipientUserId, String eventKey) {
        return new NotificationEvent(
                eventKey,
                recipientUserId,
                NotificationKind.ANNOUNCEMENT,
                "Announcement update",
                "A new announcement is available.",
                "ANNOUNCEMENT",
                eventKey.endsWith("55") ? 55L : 56L,
                "/student/announcements",
                NotificationEmailTemplate.ANNOUNCEMENT,
                "Open announcement",
                Map.of("Announcement", "announcement-preview-secret"));
    }

    private static NotificationEvent event(long recipientUserId) {
        return new NotificationEvent(
                "meeting:41:accepted",
                recipientUserId,
                NotificationKind.MEETING,
                "Meeting update",
                "Your meeting was accepted.",
                "MEETING",
                41L,
                "/student/communication",
                null,
                null,
                Map.of());
    }

    private NotificationService notificationService(NotificationRecipientPort recipientPort) {
        return new NotificationService(
                notificationRepository,
                preferencesRepository,
                recipientPort,
                emailService(),
                "https://campus.test");
    }

    private EmailService emailService() {
        EmailPayloadCipher cipher = new EmailPayloadCipher(
                new ObjectMapper(), Base64.getEncoder().encodeToString(new byte[32]));
        EmailOutboxService outboxService = new EmailOutboxService(
                new EmailOutboxRepository(jdbc), cipher, 10, 60, 5, 30, 1800);
        return new EmailService(outboxService, "https://campus.test");
    }

    private NotificationRecipientPort recipientPortForTestUsers() {
        NotificationRecipientPort recipientPort = mock(NotificationRecipientPort.class);
        when(recipientPort.findRecipients(anyCollection()))
                .thenReturn(Map.of(
                        11L, new NotificationRecipient(
                                11L, "Test Student", "student@example.test"),
                        12L, new NotificationRecipient(
                                12L, "Other Student", "other@example.test")));
        return recipientPort;
    }
}
