-- CampusConnect 2.0 - V10: persisted meeting reminder schedules
-- Additive only. Apply manually after V9; no existing business rows are rewritten.
USE campusconnect_v2_dev;
CREATE TABLE meeting_reminder_deliveries (
  reminder_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  meeting_id BIGINT UNSIGNED NOT NULL,
  recipient_user_id BIGINT UNSIGNED NOT NULL,
  reminder_interval_minutes SMALLINT UNSIGNED NOT NULL,
  meeting_start_local DATETIME NOT NULL,
  scheduled_at_utc DATETIME(6) NOT NULL,
  delivery_status VARCHAR(16) NOT NULL DEFAULT 'PENDING',
  attempt_count TINYINT UNSIGNED NOT NULL DEFAULT 0,
  last_processed_at_utc DATETIME(6) NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (reminder_id),
  UNIQUE KEY uq_meeting_reminder_occurrence (
    meeting_id,
    recipient_user_id,
    reminder_interval_minutes,
    meeting_start_local
  ),
  KEY ix_meeting_reminder_due (delivery_status, scheduled_at_utc, reminder_id),
  KEY ix_meeting_reminder_status (meeting_id, delivery_status),
  CONSTRAINT fk_meeting_reminder_meeting
    FOREIGN KEY (meeting_id) REFERENCES meeting_requests (meeting_id)
    ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT fk_meeting_reminder_recipient
    FOREIGN KEY (recipient_user_id) REFERENCES users (user_id)
    ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT chk_meeting_reminder_interval
    CHECK (reminder_interval_minutes > 0),
  CONSTRAINT chk_meeting_reminder_status
    CHECK (delivery_status IN ('PENDING', 'PROCESSED', 'CANCELLED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
