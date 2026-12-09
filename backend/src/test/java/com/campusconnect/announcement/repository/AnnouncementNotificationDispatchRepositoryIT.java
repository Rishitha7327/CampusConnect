package com.campusconnect.announcement.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import javax.sql.DataSource;

import com.campusconnect.testutil.MysqlIntegrationTestDatabase;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.springframework.core.io.FileSystemResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.transaction.support.TransactionTemplate;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class AnnouncementNotificationDispatchRepositoryIT {

    private static final String DATABASE_SUFFIX =
            UUID.randomUUID().toString().replace("-", "").substring(0, 16);
    private static final LocalDateTime FUTURE = LocalDateTime.of(2099, 1, 1, 12, 0);

    private static final MysqlIntegrationTestDatabase MYSQL =
            MysqlIntegrationTestDatabase.create("announcements_" + DATABASE_SUFFIX);

    private JdbcTemplate jdbc;
    private TransactionTemplate transactions;
    private AnnouncementNotificationDispatchRepository repository;

    @AfterAll
    void closeDatabase() {
        MYSQL.close();
    }

    @BeforeAll
    void setUpDatabase() {
        DataSource dataSource = new DriverManagerDataSource(
                MYSQL.getJdbcUrl(), MYSQL.getUsername(), MYSQL.getPassword());
        jdbc = new JdbcTemplate(dataSource);
        jdbc.execute("""
                create table announcement_statuses (
                    announcement_status_id tinyint unsigned not null primary key,
                    code varchar(40) not null unique
                ) engine=InnoDB
                """);
        jdbc.execute("""
                create table announcements (
                    announcement_id bigint unsigned not null primary key,
                    announcement_status_id tinyint unsigned not null,
                    publish_at datetime null,
                    published_at datetime null
                ) engine=InnoDB
                """);
        jdbc.update("insert into announcement_statuses values (1, 'DRAFT'), (2, 'PUBLISHED')");
        jdbc.update(
                "insert into announcements values (101, 2, ?, ?), (102, 2, ?, ?), (103, 1, ?, null)",
                FUTURE,
                LocalDateTime.of(2020, 1, 1, 0, 0),
                LocalDateTime.of(2020, 1, 1, 0, 0),
                LocalDateTime.of(2020, 1, 1, 0, 0),
                FUTURE);
        new ResourceDatabasePopulator(new FileSystemResource(
                Path.of("..", "database", "schema",
                        "V11__announcement_notification_dispatch.sql").toFile()))
                .execute(dataSource);
        transactions = new TransactionTemplate(new DataSourceTransactionManager(dataSource));
        repository = new AnnouncementNotificationDispatchRepository(jdbc);
    }

    @Test
    void backfillsOnlyFuturePublishedRowsAndClaimsDueWorkOnceAcrossTransactions()
            throws Exception {
        assertThat(jdbc.queryForList(
                "select announcement_id from announcement_notification_dispatches",
                Long.class))
                .containsExactly(101L);

        assertThat(repository.findDueAnnouncementIds(FUTURE, 10))
                .containsExactly(101L);

        try {
            transactions.executeWithoutResult(status -> {
                assertThat(repository.claim(101L, FUTURE)).isTrue();
                throw new IllegalStateException("rollback test");
            });
        } catch (IllegalStateException exception) {
            assertThat(exception).hasMessage("rollback test");
        }
        assertThat(jdbc.queryForObject(
                "select dispatch_status from announcement_notification_dispatches where announcement_id = 101",
                String.class))
                .isEqualTo("PENDING");
        assertThat(new AnnouncementNotificationDispatchRepository(jdbc)
                .findDueAnnouncementIds(FUTURE, 10))
                .containsExactly(101L);

        CountDownLatch firstClaimed = new CountDownLatch(1);
        CountDownLatch releaseFirstClaim = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            var firstTransaction = executor.submit(() -> transactions.executeWithoutResult(status -> {
                assertThat(repository.claim(101L, FUTURE)).isTrue();
                firstClaimed.countDown();
                try {
                    if (!releaseFirstClaim.await(10, TimeUnit.SECONDS)) {
                        throw new IllegalStateException("Timed out waiting to release dispatch claim.");
                    }
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    throw new IllegalStateException("Dispatch claim wait was interrupted.", exception);
                }
                repository.markProcessed(101L);
            }));
            assertThat(firstClaimed.await(5, TimeUnit.SECONDS)).isTrue();

            var secondTransaction = executor.submit(() ->
                    transactions.execute(status -> repository.claim(101L, FUTURE)));
            releaseFirstClaim.countDown();
            firstTransaction.get(10, TimeUnit.SECONDS);
            assertThat(secondTransaction.get(10, TimeUnit.SECONDS)).isFalse();
        } finally {
            releaseFirstClaim.countDown();
            executor.shutdownNow();
        }

        assertThat(jdbc.queryForObject(
                "select dispatch_status from announcement_notification_dispatches where announcement_id = 101",
                String.class))
                .isEqualTo("PROCESSED");
    }
}
