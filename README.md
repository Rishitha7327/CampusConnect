# CampusConnect 2.0

CampusConnect is a full-stack university workspace for student, faculty, and administrator
accounts. It brings account management, academic profiles, opportunities, faculty meetings,
announcements, and notifications together behind a role-aware web application.

> **Project status:** The features below describe the current application. Student-faculty direct
> messaging is not implemented; the interface reports it as unavailable.

## Problem and objectives

University workflows often spread account administration and communication across separate tools.
CampusConnect provides a shared web workspace with role-specific access to the workflows currently
implemented in the frontend and backend.

Project objectives:

- Provide authenticated workspaces for students, faculty, and administrators.
- Keep account, profile, and workflow access scoped by role and authenticated identity.
- Support opportunities and applications, faculty availability and meeting requests, announcements,
  and in-app notifications.
- Keep schema changes explicit and reviewable through ordered MySQL scripts.

## Features

- **Authentication:** student/faculty registration, login, email verification, verification resend,
  password recovery, and JWT-based sessions.
- **Administration:** user review and status actions, student and faculty profile management,
  departments, and announcement management.
- **Student workspace:** profile management, faculty directory, opportunity browsing and
  applications, faculty meeting requests, announcements, and notifications.
- **Faculty workspace:** faculty profile and availability management, meeting request handling,
  opportunity management, announcements, and notifications.
- **Opportunities:** browsing, department-aware listings, application status, and faculty/admin
  management.
- **Meetings:** dated faculty availability slots and student requests, with faculty accept/reject
  and student cancellation actions.
- **Notifications:** in-app notification history, read/delete actions, unread counts, and user
  preferences.
- **Email:** verification and password-reset email delivery through the backend's email delivery
  workflow. Local Mailpit capture is available for development.

## Roles

| Role | Current responsibilities |
| --- | --- |
| **Student** | Manage a student profile; browse the faculty directory and opportunities; apply to opportunities; request faculty meetings; view announcements and notifications. |
| **Faculty** | Manage a faculty profile and availability; manage opportunities; respond to meeting requests; view announcements and notifications. |
| **Administrator** | Review and manage accounts and profiles; manage departments and announcements; use the administrator workspace. |

Authorization is enforced by the backend using authenticated JWT identity and role checks. Frontend
route guards improve navigation but do not replace backend authorization.

## Technology

- **Frontend:** React, React Router, Axios, and Vite
- **Backend:** Java 21, Spring Boot, Spring MVC, Spring Data JPA, Spring Security, and Maven
- **Database:** MySQL 8 with InnoDB
- **Email:** Spring Mail; Brevo SMTP is supported
- **Testing:** JUnit 5, ArchUnit, Testcontainers, Node.js test runner, and Oxlint

## Architecture

```text
Browser (React/Vite)
        | /api requests
        v
Spring Boot REST API (JWT authentication and role authorization)
        | Spring Data JPA                 | email delivery
        v                                 v
MySQL 8                             Configured SMTP provider
```

The Vite development server proxies `/api` requests to the backend on port `8080`. The backend
uses a stateless bearer-token API and persists application data in MySQL. Database schema changes
are managed manually with ordered SQL scripts; the application does not apply migrations at
startup.

## Repository structure

```text
backend/                  Spring Boot application, tests, and local scripts
  src/main/java/          API, security, services, persistence, and domain code
  src/main/resources/     Spring configuration and email templates
  src/test/java/          Unit, security, architecture, and integration tests
  scripts/                Local startup, diagnostics, and demo-data utilities
database/
  setup/                  Database creation script
  schema/                 Ordered schema changes (V1, V3-V11)
  seed/                   Initial reference data (V2)
  dev-seed/               Development-only reference data
  verification/            Schema and constraint checks
  documentation/           Database design, table reference, and ER diagram
frontend/
  src/components/          Shared React components
  src/context/             Authentication context
  src/pages/               Route-level pages
  src/routes/               Route and role configuration
  src/services/             API clients
EMAIL_DELIVERY_ARCHITECTURE.md
EMAIL_PROVIDER_SETUP.md
NOTIFICATION_MANAGEMENT.md
```

## Prerequisites

- Java 21
- Maven
- Node.js and npm
- MySQL 8.0.19 or later with InnoDB
- Docker only if using local Mailpit or the opt-in Testcontainers integration tests

## Database setup

For a **new local database**, apply the following scripts using MySQL Workbench or the MySQL CLI:

1. `database/setup/create_database.sql`
2. `database/schema/V1__initial_schema.sql`
3. `database/seed/V2__reference_data.sql`
4. Schema migrations V3 through V11, in order:
   `V3`, `V4`, `V5`, `V6`, `V7`, `V8`, `V9`, `V10`, `V11`.

The scripts are manual and generally intended to run once. For an existing database, do not
re-run V1/V2 or apply a migration twice; first verify which schema updates are already present.
Back up existing data before applying schema changes. See
[`database/documentation/DATABASE_DESIGN.md`](database/documentation/DATABASE_DESIGN.md) and
[`backend/README.md`](backend/README.md) for migration details and initial administrator setup.

## Environment configuration

From the repository root, copy the backend template:

```powershell
Copy-Item .\backend\.env.example .\backend\.env
```

Edit `backend\.env` for your local environment. At minimum, the backend needs:

- `DB_URL`, `DB_USERNAME`, and `DB_PASSWORD` for MySQL
- `CAMPUSCONNECT_JWT_SECRET` (at least 32 UTF-8 bytes) and `CAMPUSCONNECT_JWT_ISSUER`
- Email settings for normal SMTP mode; local Mailpit mode instead needs
  `CAMPUSCONNECT_EMAIL_OUTBOX_ENCRYPTION_KEY`

The `.env.example` file contains placeholders and safe sample settings only. Keep real credentials,
tokens, and encryption keys in the ignored `.env` file or a secrets manager; never commit them.
Generate an outbox encryption key with `openssl rand -base64 32` and keep it stable while encrypted
email events remain pending.

## Run the backend

Start MySQL first and ensure the database and schema are ready. From a PowerShell terminal:

```powershell
cd .\backend
.\scripts\run-local.ps1 -LocalNoMail
```

This local profile intentionally has no email sender; registration requiring verification email
will fail. To test email flows without sending real mail, start Mailpit in another terminal:

```powershell
docker run --rm --name campusconnect-mailpit -p 127.0.0.1:1025:1025 -p 127.0.0.1:8025:8025 axllent/mailpit
```

Then run the backend with:

```powershell
cd .\backend
.\scripts\run-local.ps1 -LocalMailCapture
```

Mailpit captures messages locally at `http://127.0.0.1:8025`; it does not deliver them to real
inboxes. For Brevo SMTP, configure the provider settings below in `backend\.env` and run
`.\scripts\run-local.ps1` without a local mail profile. See
[`EMAIL_PROVIDER_SETUP.md`](EMAIL_PROVIDER_SETUP.md) for additional safeguards and provider setup.

## Run the frontend

In a separate PowerShell terminal:

```powershell
cd .\frontend
npm install
npm run dev
```

Open the local URL printed by Vite (normally `http://localhost:5173`). The Vite proxy forwards
`/api` requests to `http://localhost:8080`. Set `VITE_API_BASE_URL` only when the API uses a
different base URL; the default is `/api/v1`.

## Brevo SMTP configuration

For direct local or deployment SMTP, use the SMTP-specific credentials from your Brevo account:

```dotenv
SPRING_MAIL_HOST=smtp-relay.brevo.com
SPRING_MAIL_PORT=587
SPRING_MAIL_USERNAME=<your-brevo-smtp-login>
SPRING_MAIL_PASSWORD=<your-brevo-smtp-key>
CAMPUSCONNECT_EMAIL_FROM=<verified-sender-address>
CAMPUSCONNECT_EMAIL_FROM_NAME=CampusConnect
CAMPUSCONNECT_FRONTEND_BASE_URL=http://localhost:5173
CAMPUSCONNECT_SMTP_AUTH_ENABLED=true
CAMPUSCONNECT_SMTP_STARTTLS_ENABLED=true
CAMPUSCONNECT_SMTP_STARTTLS_REQUIRED=true
CAMPUSCONNECT_SMTP_SSL_ENABLED=false
CAMPUSCONNECT_EMAIL_OUTBOX_ENCRYPTION_KEY=<base64-encoded-32-byte-key>
```

Verify the sender with Brevo and use the SMTP login/key, not an ordinary account password or API
key. Configure SPF/DKIM as recommended by the provider for production. Do not disable TLS for
production email. Never use real provider credentials in screenshots, logs, or committed files.

## API overview

Versioned endpoints use the `/api/v1` prefix and return the backend's standard response envelope.
The main route families are:

| Route family | Purpose |
| --- | --- |
| `/api/v1/auth/*` | Login, registration, email verification, and password recovery |
| `/api/v1/student/*` | Student dashboard/profile, faculty directory, opportunities, applications, and meeting requests |
| `/api/v1/faculty/*` | Faculty profile, availability, and meeting requests |
| `/api/v1/admin/*` | Administrator account, profile, department, and announcement management |
| `/api/v1/management/opportunities/*` | Faculty/admin opportunity management and applications |
| `/api/v1/announcements/*` | Published announcements |
| `/api/v1/notifications/*` | Notification history, read state, and preferences |
| `/api/health` | Process health check |

For request/response behavior and workflow details, see
[`backend/README.md`](backend/README.md),
[`NOTIFICATION_MANAGEMENT.md`](NOTIFICATION_MANAGEMENT.md), and
[`EMAIL_DELIVERY_ARCHITECTURE.md`](EMAIL_DELIVERY_ARCHITECTURE.md). The project does not currently
include generated OpenAPI/Swagger documentation.

## Tests and checks

Run frontend checks from `frontend`:

```powershell
npm test
npm run lint
npm run build
```

Run backend unit and architecture tests from `backend`:

```powershell
mvn test
```

The optional MySQL integration tests use disposable Testcontainers databases and require Docker:

```powershell
mvn -Pintegration-tests verify
```

Automated tests do not verify real SMTP provider credentials or inbox delivery. The optional
provider smoke test is separately gated; do not enable it unless you are using an inbox you
control and have reviewed [`EMAIL_PROVIDER_SETUP.md`](EMAIL_PROVIDER_SETUP.md).

## Screenshots

Screenshots are not included yet. Add genuine, current application screenshots here when available;
do not use mockups as evidence of implemented functionality.

## Future enhancements

- Add an OpenAPI specification for the implemented REST endpoints.
- Implement student-faculty direct messaging if it is approved as a product feature.
- Add deployment automation and production environment guidance.

## Author and repository

- **Author:** [Rishitha7327](https://github.com/Rishitha7327)
- **Repository:** [github.com/Rishitha7327/CampusConnect](https://github.com/Rishitha7327/CampusConnect)
- **License:** No license file is currently included; reuse and redistribution terms have not been
  specified.
