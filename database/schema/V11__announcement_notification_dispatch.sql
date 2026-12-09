-- Additive durable dispatch queue for announcements published at a future time.


CREATE TABLE announcement_notification_dispatches (
  announcement_id BIGINT UNSIGNED NOT NULL,
  scheduled_at DATETIME(6) NOT NULL,
  dispatch_status VARCHAR(16) NOT NULL DEFAULT 'PENDING',
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (announcement_id),
  KEY ix_announcement_dispatch_due (dispatch_status, scheduled_at, announcement_id),
  CONSTRAINT fk_announcement_dispatch_announcement
    FOREIGN KEY (announcement_id) REFERENCES announcements (announcement_id)
    ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT chk_announcement_dispatch_status
    CHECK (dispatch_status IN ('PENDING', 'PROCESSING', 'PROCESSED', 'CANCELLED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- Only future announcements were intentionally excluded from previous notification fan-out.
INSERT INTO announcement_notification_dispatches (
  announcement_id,
  scheduled_at,
  dispatch_status
)
SELECT announcement.announcement_id, announcement.publish_at, 'PENDING'
FROM announcements announcement
JOIN announcement_statuses status
  ON status.announcement_status_id = announcement.announcement_status_id
WHERE status.code = 'PUBLISHED'
  AND announcement.publish_at IS NOT NULL
  AND announcement.published_at IS NOT NULL
  AND announcement.publish_at > announcement.published_at;
