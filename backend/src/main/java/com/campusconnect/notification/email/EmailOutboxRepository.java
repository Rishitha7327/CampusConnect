package com.campusconnect.notification.email;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;

import org.springframework.jdbc.core.BatchPreparedStatementSetter;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

@Repository
public class EmailOutboxRepository {

    private static final RowMapper<EmailOutboxRecord> CLAIMED_EMAIL_ROW_MAPPER =
            EmailOutboxRepository::mapClaimedEmail;

    private final JdbcTemplate jdbcTemplate;

    public EmailOutboxRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public void enqueue(
            String eventKeyHash,
            String recipientReference,
            EmailTemplateType templateType,
            EncryptedEmailPayload payload,
            Instant now) {
        jdbcTemplate.update(
                """
                insert into email_outbox (
                    event_key_hash,
                    recipient_reference,
                    template_type,
                    delivery_status,
                    payload_nonce,
                    payload_ciphertext,
                    attempt_count,
                    next_attempt_at
                ) values (?, ?, ?, 'PENDING', ?, ?, 0, ?)
                on duplicate key update event_key_hash = event_key_hash
                """,
                eventKeyHash,
                recipientReference,
                templateType.name(),
                payload.nonce(),
                payload.ciphertext(),
                Timestamp.from(now));
    }

    public void enqueueAll(List<EnqueueEntry> entries, Instant now) {
        if (entries.isEmpty()) {
            return;
        }
        Timestamp createdAt = Timestamp.from(now);
        jdbcTemplate.batchUpdate(
                """
                insert into email_outbox (
                    event_key_hash,
                    recipient_reference,
                    template_type,
                    delivery_status,
                    payload_nonce,
                    payload_ciphertext,
                    attempt_count,
                    next_attempt_at
                ) values (?, ?, ?, 'PENDING', ?, ?, 0, ?)
                on duplicate key update event_key_hash = event_key_hash
                """,
                new BatchPreparedStatementSetter() {
                    @Override
                    public void setValues(java.sql.PreparedStatement statement, int index)
                            throws SQLException {
                        EnqueueEntry entry = entries.get(index);
                        statement.setString(1, entry.eventKeyHash());
                        statement.setString(2, entry.recipientReference());
                        statement.setString(3, entry.templateType().name());
                        statement.setBytes(4, entry.payload().nonce());
                        statement.setBytes(5, entry.payload().ciphertext());
                        statement.setTimestamp(6, createdAt);
                    }

                    @Override
                    public int getBatchSize() {
                        return entries.size();
                    }
                });
    }

    public List<EmailOutboxRecord> claimDue(
            int batchSize,
            int maxAttempts,
            String workerId,
            Instant now,
            Instant leaseExpiresAt) {
        Timestamp nowTimestamp = Timestamp.from(now);
        jdbcTemplate.update(
                """
                update email_outbox
                set delivery_status = 'FAILED',
                    failure_reason = 'MAX_ATTEMPTS_EXCEEDED',
                    payload_nonce = null,
                    payload_ciphertext = null,
                    locked_by = null,
                    lease_expires_at = null
                where delivery_status = 'PROCESSING'
                  and lease_expires_at <= ?
                  and attempt_count >= ?
                """,
                nowTimestamp,
                maxAttempts);

        List<EmailOutboxRecord> due = jdbcTemplate.query(
                """
                select email_event_id, recipient_reference, template_type,
                       payload_nonce, payload_ciphertext, attempt_count
                from email_outbox
                where (
                    (delivery_status in ('PENDING', 'RETRY') and next_attempt_at <= ?)
                    or (delivery_status = 'PROCESSING' and lease_expires_at <= ?)
                )
                  and attempt_count < ?
                order by next_attempt_at, email_event_id
                limit ?
                for update skip locked
                """,
                CLAIMED_EMAIL_ROW_MAPPER,
                nowTimestamp,
                nowTimestamp,
                maxAttempts,
                batchSize);

        Timestamp leaseTimestamp = Timestamp.from(leaseExpiresAt);
        for (EmailOutboxRecord record : due) {
            jdbcTemplate.update(
                    """
                    update email_outbox
                    set delivery_status = 'PROCESSING',
                        attempt_count = ?,
                        last_attempt_at = ?,
                        locked_by = ?,
                        lease_expires_at = ?
                    where email_event_id = ?
                    """,
                    record.attemptCount() + 1,
                    nowTimestamp,
                    workerId,
                    leaseTimestamp,
                    record.eventId());
        }

        return due.stream()
                .map(record -> new EmailOutboxRecord(
                        record.eventId(),
                        record.recipientReference(),
                        record.templateType(),
                        record.payload(),
                        record.attemptCount() + 1))
                .toList();
    }

    public boolean markSent(long eventId, String workerId, Instant sentAt) {
        return jdbcTemplate.update(
                """
                update email_outbox
                set delivery_status = 'SENT',
                    delivered_at = ?,
                    failure_reason = null,
                    payload_nonce = null,
                    payload_ciphertext = null,
                    locked_by = null,
                    lease_expires_at = null
                where email_event_id = ?
                  and delivery_status = 'PROCESSING'
                  and locked_by = ?
                """,
                Timestamp.from(sentAt),
                eventId,
                workerId) == 1;
    }

    public boolean markRetry(
            long eventId,
            String workerId,
            Instant nextAttemptAt,
            String failureCode) {
        return jdbcTemplate.update(
                """
                update email_outbox
                set delivery_status = 'RETRY',
                    next_attempt_at = ?,
                    failure_reason = ?,
                    locked_by = null,
                    lease_expires_at = null
                where email_event_id = ?
                  and delivery_status = 'PROCESSING'
                  and locked_by = ?
                """,
                Timestamp.from(nextAttemptAt),
                failureCode,
                eventId,
                workerId) == 1;
    }

    public boolean markFailed(long eventId, String workerId, String failureCode) {
        return jdbcTemplate.update(
                """
                update email_outbox
                set delivery_status = 'FAILED',
                    failure_reason = ?,
                    payload_nonce = null,
                    payload_ciphertext = null,
                    locked_by = null,
                    lease_expires_at = null
                where email_event_id = ?
                  and delivery_status = 'PROCESSING'
                  and locked_by = ?
                """,
                failureCode,
                eventId,
                workerId) == 1;
    }

    private static EmailOutboxRecord mapClaimedEmail(ResultSet resultSet, int rowNumber)
            throws SQLException {
        return new EmailOutboxRecord(
                resultSet.getLong("email_event_id"),
                resultSet.getString("recipient_reference"),
                EmailTemplateType.valueOf(resultSet.getString("template_type")),
                new EncryptedEmailPayload(
                        resultSet.getBytes("payload_nonce"),
                        resultSet.getBytes("payload_ciphertext")),
                resultSet.getInt("attempt_count"));
    }

    public record EnqueueEntry(
            String eventKeyHash,
            String recipientReference,
            EmailTemplateType templateType,
            EncryptedEmailPayload payload) {
    }
}
