package com.campusconnect.notification.email;

import java.nio.file.Path;
import java.nio.charset.StandardCharsets;
import java.sql.Timestamp;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.List;
import java.util.UUID;
import java.util.Map;

import javax.sql.DataSource;

import com.campusconnect.notification.service.EmailService;
import com.campusconnect.testutil.MysqlIntegrationTestDatabase;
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
import org.springframework.mail.MailSendException;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.ObjectMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class EmailOutboxRepositoryIT {

    private static final String DATABASE_SUFFIX =
            UUID.randomUUID().toString().replace("-", "").substring(0, 16);
    private static final Instant NOW = Instant.parse("2026-03-10T12:00:00Z");

    private static final MysqlIntegrationTestDatabase MYSQL =
            MysqlIntegrationTestDatabase.create("outbox_" + DATABASE_SUFFIX);

    private DataSource dataSource;
    private JdbcTemplate jdbcTemplate;
    private EmailOutboxRepository repository;
    private TransactionTemplate transactions;
    private EmailPayloadCipher payloadCipher;

    @AfterAll
    static void closeDatabase() {
        MYSQL.close();
    }

    @BeforeAll
    void createSchema() {
        dataSource = new DriverManagerDataSource(
                MYSQL.getJdbcUrl(), MYSQL.getUsername(), MYSQL.getPassword());
        jdbcTemplate = new JdbcTemplate(dataSource);
        new ResourceDatabasePopulator(new FileSystemResource(
                Path.of("..", "database", "schema", "V8__email_delivery_outbox.sql").toFile()))
                .execute(dataSource);
    }

    @BeforeEach
    void setUp() {
        jdbcTemplate.update("delete from email_outbox");
        repository = new EmailOutboxRepository(jdbcTemplate);
        transactions = new TransactionTemplate(new DataSourceTransactionManager(dataSource));
        payloadCipher = new EmailPayloadCipher(
                new ObjectMapper(),
                Base64.getEncoder().encodeToString(new byte[32]));
    }

    @Test
    void duplicateEventsInsertOnceAndExpiredLeasesAreRecovered() {
        EmailPayload expectedPayload = new EmailPayload(
                "student@example.test",
                "Test Student",
                "Announcement",
                "The announcement is now available.",
                "Open announcement",
                "https://campus.test/student/announcements",
                Map.of("Announcement", "A private announcement preview."));
        EncryptedEmailPayload payload = payloadCipher.encrypt(expectedPayload);
        transactions.executeWithoutResult(status -> {
            repository.enqueue(
                    "event-key-hash", "recipient-hash", EmailTemplateType.ANNOUNCEMENT, payload, NOW);
            repository.enqueue(
                    "event-key-hash", "recipient-hash", EmailTemplateType.ANNOUNCEMENT, payload, NOW);
        });

        assertThat(jdbcTemplate.queryForObject(
                "select count(*) from email_outbox", Integer.class)).isEqualTo(1);
        byte[] storedCiphertext = jdbcTemplate.queryForObject(
                "select payload_ciphertext from email_outbox", byte[].class);
        assertThat(new String(storedCiphertext, StandardCharsets.UTF_8))
                .doesNotContain("student@example.test", "private announcement preview");

        List<EmailOutboxRecord> firstClaim = transactions.execute(status ->
                repository.claimDue(
                        10, 5, "worker-one", NOW, NOW.plusSeconds(5)));
        assertThat(firstClaim).hasSize(1);
        assertThat(firstClaim.get(0).attemptCount()).isEqualTo(1);
        assertThat(payloadCipher.decrypt(firstClaim.get(0).payload()))
                .isEqualTo(expectedPayload);

        List<EmailOutboxRecord> beforeLeaseExpiry = transactions.execute(status ->
                repository.claimDue(
                        10, 5, "worker-two", NOW.plusSeconds(4), NOW.plusSeconds(64)));
        assertThat(beforeLeaseExpiry).isEmpty();

        List<EmailOutboxRecord> recovered = transactions.execute(status ->
                repository.claimDue(
                        10, 5, "worker-two", NOW.plusSeconds(6), NOW.plusSeconds(66)));
        assertThat(recovered).hasSize(1);
        assertThat(recovered.get(0).attemptCount()).isEqualTo(2);
        assertThat(jdbcTemplate.queryForObject(
                "select delivery_status from email_outbox", String.class))
                .isEqualTo("PROCESSING");
        assertThat(jdbcTemplate.queryForObject(
                "select attempt_count from email_outbox", Integer.class)).isEqualTo(2);
    }

    @Test
    void verificationAndResetProducersPersistOnlyEncryptedTokens() {
        EmailService emailService = new EmailService(
                transactionalOutboxService(Clock.fixed(NOW, ZoneOffset.UTC)),
                "https://campus.test");

        transactions.executeWithoutResult(status -> {
            emailService.sendVerificationEmail(
                    "student@example.test", "Test Student", "verification-test-token");
            emailService.sendPasswordResetEmail(
                    "student@example.test", "Test Student", "password-reset-test-token");
        });

        assertThat(jdbcTemplate.queryForObject(
                "select count(*) from email_outbox", Integer.class)).isEqualTo(2);
        List<byte[]> ciphertexts = jdbcTemplate.query(
                "select payload_ciphertext from email_outbox",
                (resultSet, rowNumber) -> resultSet.getBytes(1));
        String storedCiphertext = ciphertexts.stream()
                .map(bytes -> new String(bytes, StandardCharsets.UTF_8))
                .reduce("", String::concat);
        assertThat(storedCiphertext.contains("verification-test-token")).isFalse();
        assertThat(storedCiphertext.contains("password-reset-test-token")).isFalse();

        List<EmailOutboxRecord> claimed = transactions.execute(status ->
                repository.claimDue(
                        10, 5, "token-worker", NOW, NOW.plusSeconds(60)));
        assertThat(claimed).hasSize(2);
        assertThat(claimed).anySatisfy(record -> {
            assertThat(record.templateType()).isEqualTo(EmailTemplateType.VERIFICATION);
            assertThat(payloadCipher.decrypt(record.payload()).actionUrl())
                    .contains("/verify-email?token=");
        });
        assertThat(claimed).anySatisfy(record -> {
            assertThat(record.templateType()).isEqualTo(EmailTemplateType.PASSWORD_RESET);
            assertThat(payloadCipher.decrypt(record.payload()).actionUrl())
                    .contains("/reset-password?token=");
        });
    }

    @Test
    void workerSendsOneDuplicateEventAndPersistsRetryThenSuccessOutsideTransactions() {
        Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
        EmailOutboxService outboxService = transactionalOutboxService(clock);
        EmailService emailService = new EmailService(outboxService, "https://campus.test");
        EmailDeliveryRequest announcement = new EmailDeliveryRequest(
                "announcement:501:student:11",
                "student@example.test",
                "Test Student",
                EmailTemplateType.ANNOUNCEMENT,
                "Campus announcement",
                "A new announcement is available.",
                "Open announcement",
                "https://campus.test/student/announcements",
                Map.of());
        EmailDeliveryRequest passwordReset = new EmailDeliveryRequest(
                "password-reset:502:student:11",
                "student@example.test",
                "Test Student",
                EmailTemplateType.PASSWORD_RESET,
                "Password reset",
                "Use the secure link to continue.",
                "Reset password",
                "https://campus.test/reset-password?token=encrypted-only-test-token",
                Map.of());
        emailService.enqueue(announcement);
        emailService.enqueue(announcement);
        emailService.enqueue(passwordReset);
        assertThat(jdbcTemplate.queryForObject(
                "select count(*) from email_outbox", Integer.class)).isEqualTo(2);

        SmtpEmailSender sender = mock(SmtpEmailSender.class);
        doAnswer(invocation -> {
                    assertThat(TransactionSynchronizationManager.isActualTransactionActive()).isFalse();
                    return null;
                })
                .when(sender)
                .send(eq(EmailTemplateType.ANNOUNCEMENT), any(EmailPayload.class));
        doAnswer(invocation -> {
                    assertThat(TransactionSynchronizationManager.isActualTransactionActive()).isFalse();
                    throw new MailSendException("controlled transient failure");
                })
                .doAnswer(invocation -> {
                    assertThat(TransactionSynchronizationManager.isActualTransactionActive()).isFalse();
                    return null;
                })
                .when(sender)
                .send(eq(EmailTemplateType.PASSWORD_RESET), any(EmailPayload.class));
        EmailDeliveryProcessor processor = new EmailDeliveryProcessor(
                outboxService, payloadCipher, sender);

        processor.processDueEmails();

        assertThat(jdbcTemplate.queryForObject(
                "select delivery_status from email_outbox where template_type = 'ANNOUNCEMENT'",
                String.class)).isEqualTo("SENT");
        assertThat(jdbcTemplate.queryForObject(
                "select delivery_status from email_outbox where template_type = 'PASSWORD_RESET'",
                String.class)).isEqualTo("RETRY");
        assertThat(jdbcTemplate.queryForObject(
                "select failure_reason from email_outbox where template_type = 'PASSWORD_RESET'",
                String.class)).isEqualTo("SMTP_DELIVERY_FAILED");
        verify(sender).send(eq(EmailTemplateType.ANNOUNCEMENT), any(EmailPayload.class));

        jdbcTemplate.update(
                "update email_outbox set next_attempt_at = ? where template_type = 'PASSWORD_RESET'",
                Timestamp.from(NOW.minusSeconds(1)));
        processor.processDueEmails();

        assertThat(jdbcTemplate.queryForObject(
                "select delivery_status from email_outbox where template_type = 'PASSWORD_RESET'",
                String.class)).isEqualTo("SENT");
        assertThat(jdbcTemplate.queryForObject(
                "select attempt_count from email_outbox where template_type = 'PASSWORD_RESET'",
                Integer.class)).isEqualTo(2);
        assertThat(jdbcTemplate.queryForObject(
                "select payload_ciphertext from email_outbox where template_type = 'PASSWORD_RESET'",
                byte[].class)).isNull();
        verify(sender, org.mockito.Mockito.times(2))
                .send(eq(EmailTemplateType.PASSWORD_RESET), any(EmailPayload.class));
    }

    private EmailOutboxService transactionalOutboxService(Clock clock) {
        return new EmailOutboxService(repository, payloadCipher, 10, 60, 5, 30, 1800, clock) {
            @Override
            public void enqueue(EmailDeliveryRequest request) {
                transactions.executeWithoutResult(status -> super.enqueue(request));
            }

            @Override
            public List<EmailOutboxRecord> claimDue(String workerId) {
                return transactions.execute(status -> super.claimDue(workerId));
            }

            @Override
            public void markSent(EmailOutboxRecord record, String workerId) {
                transactions.executeWithoutResult(status -> super.markSent(record, workerId));
            }

            @Override
            public boolean recordFailure(
                    EmailOutboxRecord record,
                    String workerId,
                    boolean retryable,
                    String failureCode) {
                return transactions.execute(status ->
                        super.recordFailure(record, workerId, retryable, failureCode));
            }
        };
    }
}
