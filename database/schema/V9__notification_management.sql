-- CampusConnect 2.0 - V9: notification deduplication and user preferences
-- Additive only. Apply manually after reviewing a backup; the application does not run migrations.
USE campusconnect_v2_dev;
ALTER TABLE notifications
  ADD COLUMN event_key_hash CHAR(64) NULL AFTER notification_id,
  ADD UNIQUE KEY uq_notifications_recipient_event (recipient_user_id, event_key_hash),
  ADD KEY ix_notifications_recipient_created (recipient_user_id, created_at);

CREATE TABLE notification_preferences (
  user_id BIGINT UNSIGNED NOT NULL,
  in_app_enabled TINYINT(1) NOT NULL DEFAULT 1,
  email_enabled TINYINT(1) NOT NULL DEFAULT 1,
  meeting_emails_enabled TINYINT(1) NOT NULL DEFAULT 1,
  announcement_emails_enabled TINYINT(1) NOT NULL DEFAULT 1,
  internship_emails_enabled TINYINT(1) NOT NULL DEFAULT 1,
  academic_emails_enabled TINYINT(1) NOT NULL DEFAULT 1,
  account_emails_enabled TINYINT(1) NOT NULL DEFAULT 1,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (user_id),
  CONSTRAINT fk_notification_preferences_user
    FOREIGN KEY (user_id) REFERENCES users (user_id)
    ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
