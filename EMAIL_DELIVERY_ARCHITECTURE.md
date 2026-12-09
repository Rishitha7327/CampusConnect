# CampusConnect email delivery architecture

## Scope and guarantees

The backend exposes a shared `EmailDeliveryPort` and typed template catalog so business modules
can request email without depending on SMTP. Account verification and password-reset flows use this
port today. Approval, meeting, internship, announcement, academic, and reminder templates are
available to event producers through the same port.

The durable outbox provides **at-least-once delivery attempts**, not exactly-once delivery and not
proof that a message reached an inbox. SMTP providers may accept a message and the application can
crash before it persists `SENT`; that event may then be retried. Verify inbox delivery and provider
delivery logs during a real deployment smoke test.

## Message lifecycle

1. A business operation creates an `EmailDeliveryRequest` with an idempotency key, recipient,
   template type, content, optional action link, and event details.
2. The service validates the email and HTTP(S) action URL, encrypts the payload using AES-256-GCM,
   and inserts a row in `email_outbox`. The event hash is unique per template and recipient, so
   retrying the same event does not create another row, while another recipient can receive the
   same event.
3. Inserts join the caller's transaction. For authentication messages, the token/account state and
   queued email event commit together. Queueing a verification message does **not** verify the
   account; verification still requires consuming a valid token.
4. A scheduled worker claims due rows inside a database transaction using MySQL 8
   `SELECT ... FOR UPDATE SKIP LOCKED`, increments the attempt count, and assigns a time-bounded
   lease. It commits the claim before rendering or making a network request.
5. The worker renders the HTML and plain-text alternatives, sends the message, then updates the
   outbox status. Successful SMTP acceptance becomes `SENT`; permanent errors or exhausted retries
   become `FAILED`; temporary errors become `RETRY` with bounded exponential backoff.
6. Expired worker leases are reclaimable after restart. Concurrent instances skip rows held by
   another worker. A configured attempt limit prevents infinite retries.

## Stored data and privacy

`database/schema/V8__email_delivery_outbox.sql` stores the event ID, recipient hash, template type,
status, encrypted payload, attempt count, timestamps, lease owner/expiry, and a sanitized failure
code. Recipient address, name, message, action URL, and event details are encrypted at rest; they
are removed when the row reaches a terminal state. The event and recipient references are SHA-256
hashes. SMTP credentials, raw verification/reset tokens, and exception messages are not written to
logs.

The encryption key must be Base64 for exactly 32 random bytes. Keep it in the runtime secret
manager and keep it stable while pending/retryable rows exist. Rotation requires draining the
outbox or a controlled decrypt/re-encrypt migration. Backups may contain ciphertext and must still
be access-controlled.

Failure codes are categories such as `SMTP_DELIVERY_FAILED` and
`SMTP_PERMANENT_FAILURE`, not provider exception strings. Logs include event ID, template type,
attempt number, and the sanitized code. A `SENT` state means the configured SMTP provider accepted
the send request; it does not mean an inbox delivery was confirmed.

## Templates and producers

The Thymeleaf templates share a responsive CampusConnect layout, escape dynamic HTML values, use
the configured frontend origin for the footer link, and include a plain-text alternative. Available
types are verification, password reset, account approval/rejection, meeting request/status update,
internship application, announcement, and meeting reminder.

The reusable producer API is `EmailDeliveryPort.enqueue(EmailDeliveryRequest)` (with a batched
enqueue path for audience fan-out). Business services should provide event-specific idempotency keys
and only the minimum details needed by the recipient; they should not access `JavaMailSender`.
Authentication verification and reset are wired to the outbox. Meeting lifecycle, account
approval/rejection, announcement, and scheduled meeting-reminder events use the shared notification
service, which queues eligible email events through this outbox.
Announcement audience selection uses the same role/department targeting as the in-app feed and is
processed in bounded batches. Meeting reminders are scheduled in the database, and their reminder
state is committed atomically with the notification and any eligible encrypted outbox event.
Reminder `PROCESSED` status means event enqueueing succeeded; actual SMTP attempts and acceptance
remain tracked by `email_outbox`. The in-app history, per-user preferences, read/unread APIs,
dashboard bell, and event-to-notification port are described in
[NOTIFICATION_MANAGEMENT.md](NOTIFICATION_MANAGEMENT.md).

Example request shape:

```java
new EmailDeliveryRequest(
    "meeting:123:accepted:student:456",
    "student@example.edu",
    "Student",
    EmailTemplateType.MEETING_STATUS_UPDATE,
    "Meeting accepted",
    "Your faculty meeting request was accepted.",
    "View meeting",
    "https://app.example.edu/meetings/123",
    Map.of("When", "2026-03-20 14:00"));
```

Use an event identity that is stable across retries and includes the event, recipient role/ID, and
notification kind. Do not include passwords, JWTs, raw tokens, or unrelated private data.

## Schema and operations

The application does not run Flyway or apply SQL automatically. Use MySQL 8.0.19 or later with
InnoDB and `utf8mb4_0900_ai_ci` (the schema uses enforced check constraints and the application
uses MySQL 8 SQL features). On a new database, create the database, apply V1, and load V2 reference
data. On an existing database, do not rerun V1 or V2; apply only the approved additive schema
updates that are not already present, in order: V3, V4, V5, V6, V7, V8, V9, V10, and V11.
V3-V7 support profile, opportunity, and provider features; V8 adds the email outbox, V9 adds
notification deduplication/preferences, V10 adds meeting reminders, and V11 adds future-announcement
dispatch. Back up and verify each migration in staging first. These SQL files are one-time,
ordered migrations, not idempotent scripts; check the schema before retrying after a partial DDL
failure.

The migrations do not delete existing business rows. V5 and V7 add non-null columns with defaults,
so existing rows receive those new-column defaults. V11 creates a new dispatch table and inserts
queue rows only for published announcements whose `publish_at` is later than `published_at`
(including overdue scheduled announcements); it does not rewrite announcement or notification
rows.

Example status-count query for operators:

```sql
SELECT delivery_status, COUNT(*) AS event_count
FROM email_outbox
GROUP BY delivery_status;
```

For a sanitized failure view, avoid selecting payload columns:

```sql
SELECT email_event_id, template_type, delivery_status, attempt_count,
       created_at, last_attempt_at, next_attempt_at, failure_reason
FROM email_outbox
WHERE delivery_status IN ('RETRY', 'FAILED')
ORDER BY created_at DESC
LIMIT 100;
```

Investigate persistent provider failures through provider configuration and sanitized failure
codes. Do not log or export encrypted payloads unless there is a specific authorized operational
need. Automated unit tests mock the SMTP sender. MySQL integration tests are opt-in and use
disposable Testcontainers databases. The application requires its own least-privilege database
identity and the `DB_URL`, `DB_USERNAME`, and `DB_PASSWORD` environment variables. Keep database
and application hosts synchronized to UTC; meeting slot values are interpreted in the configured
campus timezone.

## Real SMTP provider configuration

Set these variables in the deployment environment or secret manager; never put credential values
in logs, source control, or support output:

| Variable | Requirement / behavior |
| --- | --- |
| `SPRING_MAIL_HOST` | Required SMTP hostname |
| `SPRING_MAIL_PORT` | Required provider port |
| `SPRING_MAIL_USERNAME` | Required when SMTP authentication is enabled |
| `SPRING_MAIL_PASSWORD` | Required secret; never log or display it |
| `CAMPUSCONNECT_EMAIL_FROM` | Required verified sender address |
| `CAMPUSCONNECT_EMAIL_FROM_NAME` | Optional sender display name; defaults to `CampusConnect` |
| `CAMPUSCONNECT_FRONTEND_BASE_URL` | Required public HTTP(S) frontend origin used in email links |
| `CAMPUSCONNECT_EMAIL_OUTBOX_ENCRYPTION_KEY` | Required Base64 encoding of exactly 32 random bytes |

Transport controls and defaults:

| Variable | Default | Purpose |
| --- | --- | --- |
| `CAMPUSCONNECT_SMTP_AUTH_ENABLED` | `true` | Enable SMTP AUTH |
| `CAMPUSCONNECT_SMTP_STARTTLS_ENABLED` | `true` | Enable STARTTLS |
| `CAMPUSCONNECT_SMTP_STARTTLS_REQUIRED` | `true` | Fail if STARTTLS cannot be negotiated |
| `CAMPUSCONNECT_SMTP_SSL_ENABLED` | `false` | Use implicit TLS when enabled (commonly port 465) |
| `CAMPUSCONNECT_SMTP_CONNECTION_TIMEOUT_MS` | `5000` | Connection timeout |
| `CAMPUSCONNECT_SMTP_READ_TIMEOUT_MS` | `5000` | SMTP response/read timeout |
| `CAMPUSCONNECT_SMTP_WRITE_TIMEOUT_MS` | `5000` | Socket write timeout |

SMTP authentication defaults to enabled and is configurable with
`CAMPUSCONNECT_SMTP_AUTH_ENABLED`. Keep it enabled for Brevo. Use provider-required credentials
and transport settings. Do not enable both implicit SSL and STARTTLS unless the provider explicitly
requires that combination.

Outbox worker variables are `CAMPUSCONNECT_EMAIL_OUTBOX_POLL_INTERVAL_MS` (5000),
`CAMPUSCONNECT_EMAIL_OUTBOX_BATCH_SIZE` (20),
`CAMPUSCONNECT_EMAIL_OUTBOX_LEASE_SECONDS` (60),
`CAMPUSCONNECT_EMAIL_OUTBOX_MAX_ATTEMPTS` (5),
`CAMPUSCONNECT_EMAIL_OUTBOX_RETRY_INITIAL_SECONDS` (30), and
`CAMPUSCONNECT_EMAIL_OUTBOX_RETRY_MAX_SECONDS` (1800). Temporary `MailException` failures retry
with bounded exponential backoff; authentication, message-parse, payload, and rendering failures
are recorded as permanent. Exhausted retries become `FAILED`; inspect sanitized status/failure
codes and provider logs, then use an approved operational replay procedure rather than editing
payload columns. An expired worker lease is reclaimable on the next poll.

Future-announcement dispatch is controlled by `CAMPUSCONNECT_ANNOUNCEMENT_NOTIFICATION_DISPATCH_INTERVAL_MS`
(15000) and `CAMPUSCONNECT_ANNOUNCEMENT_NOTIFICATION_DISPATCH_BATCH_SIZE` (20). Pending database
rows are recovered by the next poll after a rollback or restart.

`/api/health` is a process-only check. `/actuator/health` reports health status without exposing
component details or configuration. The health endpoint does not test SMTP credentials or prove
provider connectivity, acceptance, or inbox delivery. The opt-in `SmtpProviderSmokeTestIT` sends
one generic message only when both `CAMPUSCONNECT_SMTP_SMOKE_TEST_AUTHORIZED=true` and the explicit
`-Dcampusconnect.smtp-smoke-test=true` flag are supplied, and it targets only
`CAMPUSCONNECT_SMTP_TEST_RECIPIENT`. It is not a public endpoint. Check the inbox and provider logs;
SMTP acceptance alone is not proof of inbox delivery. Automated tests otherwise mock the SMTP
sender and do not claim real provider delivery. See [EMAIL_PROVIDER_SETUP.md](EMAIL_PROVIDER_SETUP.md)
for Brevo settings and the smoke-test command.
