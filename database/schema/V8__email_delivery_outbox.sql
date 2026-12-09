-- CampusConnect 2.0 - V8: durable asynchronous email delivery
-- Additive only. Apply manually after reviewing a backup; the application does not run migrations.
USE campusconnect_v2_dev;
CREATE TABLE email_outbox (
  email_event_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  event_key_hash CHAR(64) NOT NULL COMMENT 'SHA-256 of the caller-provided idempotency key and template type',
  recipient_reference CHAR(64) NOT NULL COMMENT 'SHA-256 of the normalized recipient address',
  template_type VARCHAR(50) NOT NULL,
  delivery_status VARCHAR(16) NOT NULL DEFAULT 'PENDING',
  payload_nonce BINARY(12) NULL,
  payload_ciphertext MEDIUMBLOB NULL COMMENT 'AES-256-GCM encrypted recipient and template data',
  attempt_count TINYINT UNSIGNED NOT NULL DEFAULT 0,
  created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  last_attempt_at DATETIME(6) NULL,
  next_attempt_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  locked_by CHAR(36) NULL,
  lease_expires_at DATETIME(6) NULL,
  delivered_at DATETIME(6) NULL,
  failure_reason VARCHAR(80) NULL COMMENT 'Sanitized failure code; never an exception message',
  PRIMARY KEY (email_event_id),
  UNIQUE KEY uq_email_outbox_event_key_hash (event_key_hash),
  KEY ix_email_outbox_claim (delivery_status, next_attempt_at, lease_expires_at, email_event_id),
  KEY ix_email_outbox_recipient_created (recipient_reference, created_at),
  CONSTRAINT chk_email_outbox_status
    CHECK (delivery_status IN ('PENDING', 'PROCESSING', 'RETRY', 'SENT', 'FAILED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
