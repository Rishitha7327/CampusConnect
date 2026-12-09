# CampusConnect 2.0 backend

This Maven project provides the CampusConnect backend, including authentication,
administrator account approval, and email verification for Student and Faculty registration.
Email verification marks an account's address as verified but leaves the account `PENDING`
until an administrator approves it.

## Stack

- Java 21
- Spring Boot 4.1.1
- Maven 3.10.0
- MySQL 8.0 with Spring Data JPA
- Spring Validation, Spring Security OAuth2 Resource Server, and Spring Mail
- JUnit 5, Testcontainers for MySQL 8.0, and ArchUnit

## API conventions

- Versioned feature endpoints use `/api/v1`.
- The process health endpoint remains `GET /api/health`; it does not query a database.
- Successful responses use `ApiResponse<T>`.
- Errors use `ApiError`, including a stable code, request ID, and validation details when relevant.
- `X-Request-Id` is validated as a UUID or replaced with a generated UUID, returned in the response
  header/body, and placed in the logging MDC for the duration of the request.

## Student profile

- `GET /api/v1/student/profile` and `PUT /api/v1/student/profile` operate on the authenticated student's profile.
- Student registration creates the login account but does not invent enrollment data. An administrator
  provisions a missing academic profile with
  `POST /api/v1/admin/students/{userId}/academic-profile`, supplying the official student number,
  active department/program IDs, current semester, and admission year. The endpoint locks and checks
  the target student account, validates the department/program relationship, and is idempotent for
  the same values; it never overwrites an existing academic profile. This uses the existing
  `student_profiles` table and requires no schema migration.
- In the Admin workspace, open **Student Management**, select the registered student's **View**
  action, then choose **Provision Academic Profile**. Enter the official student number, select an
  active department and one of its active programs, and enter the current semester and admission
  year from university records. This links the academic profile to that existing account's user ID;
  it does not create another login account or infer enrollment details.
- Use an administrator JWT to retrieve `GET /api/v1/admin/departments`, then retrieve
  `GET /api/v1/admin/students/academic-programs?departmentId={departmentId}` for active programs.
  The provision request requires a nonblank student number (maximum 30 characters), positive
  department and program IDs belonging together, semester 1-20, and admission year 1901-2155.
  Use the student's official records for every value; do not infer or generate enrollment details.
- `POST /api/v1/student/profile/picture` accepts a JPEG or PNG multipart part named `file` (maximum 5 MB);
  `GET /api/v1/student/profile/picture` returns that student's stored image.
- Profile photos and personal information require the additive
  `database/schema/V3__student_profile_personal_information.sql` schema update before deployment.
  The application does not modify the schema automatically.
- `GET /api/v1/auth/verify-email?token=...` validates and consumes a one-time email verification
  token. It does not activate the account or issue a JWT.
- `POST /api/v1/auth/resend-verification` accepts an email and returns the same response whether an
  eligible account exists or not. Resend invalidates prior unused verification tokens.

## Faculty directory

- Students browse active, published faculty at `GET /api/v1/student/faculty`, with optional
  `search`, `departmentId`, and `designation` filters; `GET /api/v1/student/faculty/{facultyId}`
  returns the profile, professional experience, contact email, and assigned cabin details.
- Student-only picture reads use `GET /api/v1/student/faculty/{facultyId}/picture`; unpublished
  profiles and their pictures are not exposed in the directory.
- Faculty read and update their own profile at `GET` / `PUT /api/v1/faculty/profile`. The server
  derives the owner from the JWT subject. `GET /api/v1/faculty/profile/departments` supplies active
  department options, and `POST /api/v1/faculty/profile/picture` uploads a JPEG/PNG (up to 5 MB).
- Faculty number and join date remain administration-managed. Administrators continue to provision
  and manage profiles through `/api/v1/admin/faculty-profiles`: pending accounts and provisioned
  profiles support `search` by name/email and, for provisioned profiles, faculty number; profile
  provisioning and edits can include the linked account phone and an assigned cabin location.
  `PATCH /api/v1/admin/faculty-profiles/{userId}/status` activates or deactivates the profile without
  creating or changing the linked login account.
- Apply `database/schema/V4__faculty_directory_profile_management.sql` after V3 before deploying
  the updated backend. V4 only adds professional experience and faculty-picture storage; it does not
  rewrite existing faculty records. The application does not modify the schema.
- Apply `database/schema/V5__faculty_profile_activation.sql` after V4 before deploying profile
  activation support. V5 adds `faculty_profiles.is_active` with a default of active and does not
  rewrite or delete existing faculty/student records. Inactive faculty profiles are excluded from
  the student directory and faculty availability operations.
- Administrators manage departments through `GET` / `POST /api/v1/admin/departments`,
  `PUT /api/v1/admin/departments/{departmentId}`, and
  `PATCH /api/v1/admin/departments/{departmentId}/status`. These endpoints reuse the existing
  `departments` table and its `is_active` column; no additional table or migration is required.
  Faculty profile provisioning continues to use the active-only department options endpoint.

## Student workspace and faculty meetings

- Students can read their own profile-backed metrics at `GET /api/v1/student/dashboard`.
- Student opportunity results and applications are available at
  `GET /api/v1/student/opportunities`, `POST /api/v1/student/opportunities/{id}/applications`,
  and `GET /api/v1/student/applications`. The student identity always comes from the JWT;
  opportunities are filtered to active, in-deadline listings available to the student's department.
- Dashboard, opportunity, application, and student-meeting list reads remain available before
  academic provisioning. Without a profile, dashboard completion uses available account data,
  opportunities are limited to listings open to all departments, and applications/meetings return
  only records belonging to the authenticated user (normally empty). Applying or creating/cancelling
  meeting requests still requires the academic profile; the API explains that an administrator must
  provision it.
- Students create meeting requests with `POST /api/v1/student/meetings`, providing a published
  `slotId`, purpose, and optional details. `GET /api/v1/student/meetings` only returns the
  authenticated student's requests. A student can cancel only their own pending request with
  `POST /api/v1/student/meetings/{meetingId}/cancel`.
- Faculty manage their own meeting requests through `GET /api/v1/faculty/meetings` and the
  `/accept` or `/reject` actions beneath a meeting ID. Acceptance creates the existing unique
  slot booking transactionally; a slot with a pending request or booking cannot be requested again.
- Admins and faculty manage opportunities through `/api/v1/management/opportunities`. Active
  opportunity types are listed at `/types`; administrators may assign any active department, while
  faculty posts are constrained to their own active department. Opportunity creators and admins can
  list applications and update an application's status using
  `PATCH /api/v1/management/opportunities/{opportunityId}/applications/{applicationId}`.
  `APPLIED` is returned to students as `SUBMITTED` for the workspace status vocabulary.
- Apply `database/schema/V6__opportunity_skills.sql` before deploying the opportunity skills
  integration. It adds only the skills child table; it does not change or seed existing opportunity,
  application, student, or faculty records. Meeting and application ownership continues to use the
  existing `internship_applications`, `faculty_availability_slots`, `meeting_requests`, and
  `meeting_bookings` schema.
- Basic student-faculty messaging is not implemented by the backend. The UI explicitly reports
  messaging as unavailable. Meeting requests are implemented separately: students can request
  published slots, list their own requests and cancel pending requests; faculty can list requests
  for themselves and accept or reject them.

## Email delivery

Email is queued in the same database transaction as its business operation, then delivered by a
scheduled worker. The outbox payload is encrypted with AES-256-GCM; the event key and recipient
reference are stored as SHA-256 hashes. The worker claims due records with MySQL 8
`FOR UPDATE SKIP LOCKED`, applies a lease, records attempts, retries temporary errors with bounded
exponential backoff, and clears encrypted payloads after terminal success or failure. This gives
durable at-least-once delivery: a process crash after an SMTP provider accepts a message but before
the database records it can cause a duplicate retry. SMTP acceptance does not prove delivery to an
inbox.

The database schema is applied manually; Hibernate is configured with `ddl-auto=none` and the
application does not run Flyway or apply migrations automatically. Use MySQL 8.0.19+ with InnoDB.
On a new database, create the database, apply V1, then load V2 reference data. For an existing
database, do not rerun V1/V2; verify each migration version and apply missing schema updates in
order: V3, V4, V5, V6, V7, V8 (outbox), V9 (notifications/preferences), V10 (meeting reminders),
then V11 (future-announcement dispatch). Back up the database and test each additive migration
against a staging copy first. These scripts are ordered and one-time, not safe to rerun blindly.
V5 and V7 add non-null columns with defaults for existing rows; V11 only inserts rows into its new
dispatch table for already-published announcements scheduled later than their publication time,
including overdue schedules. No migration drops or resets tables.

Configure these values using the deployment environment or secret manager; do not commit secrets:

- `SPRING_MAIL_HOST`, `SPRING_MAIL_PORT`, `SPRING_MAIL_USERNAME`, `SPRING_MAIL_PASSWORD`
- `CAMPUSCONNECT_EMAIL_FROM` and optional `CAMPUSCONNECT_EMAIL_FROM_NAME`
- `CAMPUSCONNECT_FRONTEND_BASE_URL` — deployed frontend origin used by action links and templates
- `CAMPUSCONNECT_EMAIL_OUTBOX_ENCRYPTION_KEY` — Base64 encoding of exactly 32 cryptographically
  random bytes; keep it stable while encrypted pending events exist
- Optional authentication/TLS and timeout controls: `CAMPUSCONNECT_SMTP_AUTH_ENABLED`,
  `CAMPUSCONNECT_SMTP_STARTTLS_ENABLED`,
  `CAMPUSCONNECT_SMTP_STARTTLS_REQUIRED`, `CAMPUSCONNECT_SMTP_SSL_ENABLED`,
  `CAMPUSCONNECT_SMTP_CONNECTION_TIMEOUT_MS`, `CAMPUSCONNECT_SMTP_READ_TIMEOUT_MS`,
  `CAMPUSCONNECT_SMTP_WRITE_TIMEOUT_MS`
- Optional worker controls: `CAMPUSCONNECT_EMAIL_OUTBOX_POLL_INTERVAL_MS`,
  `CAMPUSCONNECT_EMAIL_OUTBOX_BATCH_SIZE`, `CAMPUSCONNECT_EMAIL_OUTBOX_LEASE_SECONDS`,
  `CAMPUSCONNECT_EMAIL_OUTBOX_MAX_ATTEMPTS`,
  `CAMPUSCONNECT_EMAIL_OUTBOX_RETRY_INITIAL_SECONDS`,
  `CAMPUSCONNECT_EMAIL_OUTBOX_RETRY_MAX_SECONDS`
- Announcement dispatch controls: `CAMPUSCONNECT_ANNOUNCEMENT_NOTIFICATION_DISPATCH_INTERVAL_MS`
  (default 15000) and `CAMPUSCONNECT_ANNOUNCEMENT_NOTIFICATION_DISPATCH_BATCH_SIZE`
  (default 20)

Default SMTP settings use authenticated STARTTLS and 5-second connection, read, and write
timeouts. `CAMPUSCONNECT_SMTP_AUTH_ENABLED` defaults to `true`; for Brevo use
`smtp-relay.brevo.com:587`, its SMTP login and SMTP key, STARTTLS enabled/required, and implicit SSL
disabled. Configure transport flags to match the provider. The sender identity must be verified by
the provider, and its recommended SPF/DKIM DNS records must be published before delivery testing.
`CAMPUSCONNECT_EMAIL_FROM_NAME` defaults to `CampusConnect`. The frontend URL must be an absolute
HTTP(S) origin. Never deploy with the Mailpit or `local-no-mail` profile.

Generate a key, for example with `openssl rand -base64 32`, and store it in a secret manager. Do
not rotate it while pending or retryable rows exist: those payloads cannot be decrypted with a new
key. Drain the queue or perform a controlled re-encryption migration before rotation. Keep logs,
database backups, and support access appropriately restricted.

Verification tokens remain hashed in `user_tokens` and expire after 24 hours. Password reset uses
the same table with one-hour, single-use token hashes. Both verification resends and password-reset
requests are limited to three per recipient in a rolling 15-minute window; reset requests use a
generic response. A successful queue insert does not verify an account: verification still occurs
only when the user consumes a valid token. Password reset does not approve or activate an account.
The public recovery flow is `POST /api/v1/auth/password-reset-requests` followed by
`POST /api/v1/auth/password-resets`; the frontend pages are `/forgot-password` and
`/reset-password`.

### Business notifications, announcement dispatch, and meeting reminders

Business producers reuse `NotificationEventPort`; email is preference-checked and queued through
the encrypted V8 email outbox in the same transaction. Announcement publication uses the existing
role/department target rules and bounded user batches. Revisions that only change announcement
content do not resend; targeting changes reconsider the current eligible audience with stable
recipient/event deduplication. Future-dated announcements become feed-visible at `publish_at`, but
are not notified until `publish_at`. They have a durable V11 dispatch row. The worker rechecks
current status and audience, processes rows in a transaction, and only marks a row processed when
notification/outbox writes commit. Editing a pending announcement changes the schedule/targeting
read at dispatch; archiving cancels its pending row. V11 backfills announcements scheduled to
publish after their `published_at`, including overdue schedules. After a process restart, pending
rows are retried by the next scheduler poll; check the dispatch table status and application
scheduler/database health if a row remains pending.

Registration, verification completion, and administrator account transitions create in-app
notifications. Approval and rejection emails use the existing account templates. Registration
also creates a pending-review notice for active administrators. Password verification/reset tokens
remain exclusively in the authentication mail flow.

After applying `database/schema/V10__meeting_reminder_delivery.sql` after V9, accepted meetings
persist reminder rows for both participants. The scheduler uses `FOR UPDATE SKIP LOCKED`, rechecks
the current meeting status and slot, and commits notification/outbox creation with reminder state.
Pending rows recover after restart; cancelled/rejected meetings are suppressed, and changed slot
times receive a new occurrence. `PROCESSED` indicates notification event enqueueing, not inbox
delivery; provider status remains in `email_outbox`.

V11 must be applied after V10 before deploying delayed announcement dispatch. A meeting status
cancellation followed by re-approval reactivates still-future cancelled reminders during
reconciliation; reminders whose scheduled time has already passed remain suppressed.

Meeting `slot_date`/`start_time` are stored without a timezone and are interpreted as `Asia/Kolkata`
by default. Set `CAMPUSCONNECT_MEETING_TIME_ZONE` to the campus IANA timezone if different.
Defaults send reminders 1440 and 60 minutes before a meeting. Configure
`CAMPUSCONNECT_MEETING_REMINDER_INTERVALS_MINUTES`,
`CAMPUSCONNECT_MEETING_REMINDER_RECONCILE_INTERVAL_MS`,
`CAMPUSCONNECT_MEETING_REMINDER_DISPATCH_INTERVAL_MS`, and
`CAMPUSCONNECT_MEETING_REMINDER_BATCH_SIZE` via the deployment environment. Apply V10 manually;
the application does not apply schema changes automatically.

No system-wide announcement/broadcast was added; the inspected system events did not establish a
specific recipient audience.

The process-only `GET /api/health` endpoint does not query dependencies. `/actuator/health` exposes
health status but hides component details; it can report database health and does not probe SMTP.
Automated tests do not prove provider credentials, SMTP acceptance, or real inbox delivery. Use a
verified provider sender and a dedicated non-production mailbox for a real smoke test, then verify
the inbox and provider delivery logs. Never include secret values in health output or logs.

For local email capture, run Mailpit bound to loopback:

```powershell
docker run --rm --name campusconnect-mailpit -p 127.0.0.1:1025:1025 -p 127.0.0.1:8025:8025 axllent/mailpit
```

Open `http://127.0.0.1:8025` and run `.\scripts\run-local.ps1 -LocalMailCapture`. The profile
uses the local Mailpit SMTP endpoint, disables SMTP authentication and TLS for that loopback
connection, and uses `http://localhost:5173` for links. The outbox encryption key is still required.
Keep the Mailpit UI local-only because verification and reset links contain one-time tokens.
Mailpit captures messages and does not send them to real inboxes.

For local development without mail, use `.\scripts\run-local.ps1 -LocalNoMail`. Registration then
returns HTTP 503 (`VERIFICATION_EMAIL_FAILED`) and rolls back the user and token. This profile
does not create an SMTP sender and must never be used in production. Both local modes still require
database and JWT settings in the ignored `.env`; `.env.example` contains placeholders only.

Tests use mocked SMTP delivery. They do not prove provider configuration or inbox delivery. For a
deployment smoke test, use a verified provider sender and a dedicated non-production mailbox, then
opt into the one-message `SmtpProviderSmokeTestIT` using both authorization gates documented in
[EMAIL_PROVIDER_SETUP.md](../EMAIL_PROVIDER_SETUP.md). Confirm the message in the recipient inbox
and provider delivery logs. The test is skipped by default and no public send endpoint exists. See
[EMAIL_DELIVERY_ARCHITECTURE.md](../EMAIL_DELIVERY_ARCHITECTURE.md) and
[EMAIL_PROVIDER_SETUP.md](../EMAIL_PROVIDER_SETUP.md).

## Development demo data

From the project root, run `.\backend\scripts\seed-demo-data.ps1` and enter a shared demo
password when prompted. The script reads the ignored `backend\.env` without displaying its
values, and refuses any database URL that is not loopback `campusconnect_v2_dev`; the backend
also checks the selected profile, explicit confirmation, and actual connected database before
writing.

The idempotent seed creates five faculty accounts, six student accounts (the four required plus
two additional students and two additional faculty), linked demo profiles, demo-only departments
and programs, three active opportunities, and five pending meeting requests. All account passwords
are BCrypt encoded, and only these demo accounts are initialized as verified through
`users.email_verified_at`. Normal registration and email verification are unchanged. Reuse the
same password on subsequent runs; conflicting pre-existing records are rejected, not overwritten.
After a successful run, the script prints the demo emails and shared password.

## Tests

- `mvn test` runs unit and ArchUnit tests without connecting to MySQL.
- MySQL integration tests are opt-in: `mvn -Pintegration-tests verify`. They use disposable
  Testcontainers MySQL 8.0 instances and random credentials. Tests cover V8 encrypted payload
  persistence/retrieval and lease recovery, V9 notification/preference persistence and rollback
  consistency, V10 reminder locking/reconciliation, and V11 future-dispatch backfill/claim
  persistence. Docker is required; skipped Testcontainers tests are not evidence of database
  integration success.
- Automated tests mock SMTP; no real messages are sent.

## Database and credentials

Most features query and update existing MySQL tables; email requires V8, notification preferences
and deduplication require V9, meeting reminders require V10, and delayed future-announcement
notifications require V11.
`application.properties` requires externally supplied `DB_URL`,
`DB_USERNAME`, and `DB_PASSWORD`; it does not import `.env`. `.env.example` contains placeholders
only, and `.env` remains ignored by Git. Never reuse credentials from an earlier project or
environment.

See [docs/ARCHITECTURE_DECISIONS.md](docs/ARCHITECTURE_DECISIONS.md) for preserved architecture
decisions, including P-10.

## Notifications

The authenticated notification centre supports user-scoped history, unread counts, read/delete
actions, and saved delivery preferences. Meeting requests and responses/cancellations, plus
internship application submissions and status changes, create in-app events and queue eligible
emails through the existing outbox. Account verification and password-reset emails remain mandatory
and are not disabled by ordinary preferences.

Before deploying, back up the database and manually apply
`database/schema/V9__notification_management.sql` after V8. It adds deduplication and pagination
indexes and creates `notification_preferences`; it preserves existing notification rows. The
application does not apply schema changes automatically.

The API is under `/api/v1/notifications`: list `GET /`, unread count `GET /unread-count`, mark one
read `PATCH /{notificationId}/read`, mark all read `PATCH /read-all`, delete `DELETE /{notificationId}`,
and read/update preferences with `GET` / `PUT /preferences`. All routes derive user identity from
the authenticated JWT and do not accept a client-supplied recipient ID. See
[NOTIFICATION_MANAGEMENT.md](../NOTIFICATION_MANAGEMENT.md) for preference defaults, UI behavior,
event integrations, and features not covered by this phase.
