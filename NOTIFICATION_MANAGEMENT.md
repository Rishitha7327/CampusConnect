# CampusConnect notification management

## Architecture

The notification feature uses the existing `notifications` and notification lookup tables. It adds
recipient-owned pagination, read/unread operations, preferences, and a `NotificationEventPort` for
business services. The notification service persists in-app events and, when allowed by preferences,
queues email through the existing `EmailDeliveryPort`. It does not send SMTP directly.

Notification creation and email outbox insertion participate in the business transaction. A failure
to persist either event rolls the transaction back; SMTP delivery happens later through the existing
durable outbox worker. A stable event key is hashed before persistence and is unique per recipient,
so repeated events do not create duplicate in-app notifications. Existing notifications remain
visible and keep their original read state.

Meeting requests and responses/cancellations, internship application submissions, application
status changes, announcement publication, and account lifecycle transitions publish
recipient-specific events using that port. Announcement recipients are selected with the same
role/department rules as the announcement feed and active account status. Recipient IDs are read in
bounded pages; recipient data, preferences, notification rows, and eligible encrypted email outbox
rows are handled in batches. Editing announcement content alone does not resend notifications.
Changing targeting on a published announcement causes the current audience to be reconsidered;
stable recipient/event keys prevent repeats for users already notified.
Announcements with a future `publish_at` are excluded from notification fan-out until that time.
V11 persists a database dispatch row for future announcements when they are published, and a
scheduled worker claims due rows in a transaction. The announcement and current targeting are
rechecked at dispatch, so edits before publication are respected; archiving cancels a pending
dispatch. A unique event key prevents repeat in-app/outbox creation, and the dispatch row is marked
processed in the same transaction. On rollback or restart, pending rows remain available for retry.

Registration creates an in-app account notice and notifies active administrators of the pending
registration. Verification completion, approval, rejection, activation, and suspension each create
user-scoped in-app notices. Approval and rejection also use the existing account email templates and
encrypted outbox. Verification emails remain owned by the authentication workflow; tokens are never
copied into notifications. No system-wide broadcast was added because the inspected workflows had
no suitable system event with an explicitly defined recipient.

Approved meetings receive persisted reminders for both participants at the configured intervals.
The reminder scheduler reconciles pending records with current meeting status and slot time, so
cancelled/rejected meetings are not dispatched and rescheduled meetings get a new occurrence.
Due records are selected with MySQL `FOR UPDATE SKIP LOCKED`; notification and outbox writes and the
reminder state transition share a transaction. A rollback leaves the reminder pending for recovery
after a process restart or scheduler failure. The reminder state `PROCESSED` means the notification
event was handed to the notification service; provider attempt/success/failure remains tracked by
the email outbox and does not claim inbox delivery.

The database stores meeting dates and times as timezone-less `DATE`/`TIME` values. They are
interpreted in `Asia/Kolkata` by default, configurable with `CAMPUSCONNECT_MEETING_TIME_ZONE`.
Reminder due timestamps are stored as UTC `DATETIME(6)`. Default reminders are 24 hours and 1 hour
before the meeting; configure `CAMPUSCONNECT_MEETING_REMINDER_INTERVALS_MINUTES` as comma-separated
positive minutes. Reconciliation and dispatch intervals and batch size are configurable using the
`CAMPUSCONNECT_MEETING_REMINDER_*` variables in `backend/.env.example`.

## Database update

Apply `database/schema/V9__notification_management.sql` after V8, following a backup and staging
verification. The application does not run migrations automatically. V9:

- Adds an optional SHA-256 event key and recipient/event uniqueness to existing notifications.
- Adds a recipient/creation-time index for stable history pagination.
- Creates `notification_preferences`, linked to `users` with cascading deletion.
- Preserves all existing notification rows and lookup values; it does not drop or reset data.

Apply `database/schema/V10__meeting_reminder_delivery.sql` after V9 and before deploying meeting
reminders.
V10 adds only the persistent reminder schedule/state table with meeting/recipient foreign keys,
occurrence uniqueness, and due/status indexes. Existing meetings are not rewritten; the scheduler
backfills future approved meetings lacking schedules. Back up the database and verify both additive
migrations in staging first.

Apply `database/schema/V11__announcement_notification_dispatch.sql` after V10 and before deploying
future-announcement notifications. V11 creates a dispatch table linked to announcements and
backfills only already-published announcements scheduled for a future time (`publish_at` later than
`published_at`), including schedules that are already due when V11 is applied. This adds queue
metadata without changing announcement content or existing notification rows. The worker recovers pending
rows after restart; inspect `dispatch_status` and `scheduled_at` when diagnosing delays. Do not
manually set a row to `PROCESSED` unless its notification fan-out is known to have committed.

Apply migrations once, in version order, using MySQL 8.0.19+ with InnoDB. The application does not
apply or track migrations automatically. For a new database, load V2 reference data after V1;
never rerun V1/V2 on an existing production database. V5/V7 assign defaults to newly-added
non-null columns on existing rows. The complete sequence and recovery guidance are in
`EMAIL_DELIVERY_ARCHITECTURE.md` and `backend/README.md`.

## Authenticated APIs

All endpoints are under `/api/v1/notifications`, require an authenticated `ADMIN`, `FACULTY`, or
`STUDENT` JWT, and derive the recipient exclusively from the JWT subject.

| Method | Path | Purpose |
| --- | --- | --- |
| `GET` | `/` | List the caller's notifications (`page`, `size`, max size 100) |
| `GET` | `/unread-count` | Return the caller's unread count |
| `PATCH` | `/{notificationId}/read` | Mark one owned notification as read |
| `PATCH` | `/read-all` | Mark all of the caller's notifications as read |
| `DELETE` | `/{notificationId}` | Delete one owned notification |
| `GET` | `/preferences` | Read the caller's preferences |
| `PUT` | `/preferences` | Replace the caller's validated preference settings |

Attempts to access another user's notification behave as not found. The API does not accept a
recipient ID for ordinary user operations.

## Preference behavior

When no saved preferences exist, in-app delivery and all email categories default to enabled.
Users can independently disable in-app delivery, all non-essential email, or meeting, announcement,
internship, academic, and non-security account email categories. Disabling email globally overrides
the category switches. Verification and password-reset emails bypass ordinary preferences.

The frontend dashboard bell shows an unread count and recent notifications. The notification history
supports read/delete actions and pagination. The preferences screen exposes in-app and email controls
with loading, error, and save feedback.

## Testing and operational limits

Backend unit/security tests use mocked email delivery; frontend tests exercise API contracts and
notification view helpers without sending network requests. SMTP acceptance is tracked by the
existing email outbox and is not proof of inbox delivery. Run a real provider smoke test separately
after configuring verified sender identity, credentials, DNS, and the production frontend URL.

Tests cover announcement publication/targeting behavior, database-backed delayed dispatch,
account transitions, preference-aware batch delivery, timezone conversion, reminder idempotency,
cancellation/reapproval reconciliation, and multi-instance-safe due claims. The optional
`mvn -Pintegration-tests verify` profile uses disposable MySQL 8.0 Testcontainers instances and
requires Docker. Without Docker, MySQL persistence, locking, rollback, and recovery checks are
skipped and must not be treated as passed. SMTP integration tests do not send real messages.
