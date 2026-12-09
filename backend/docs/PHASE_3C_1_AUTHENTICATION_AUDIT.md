# CampusConnect V2 — Phase 3C.1 Authentication & Security Audit

**Status:** Audit-only; no authentication implementation or schema migration has been applied.  
**Scope:** Existing authentication-related schema, backend foundations, security gaps, and a proposed
Phase 3C.2 implementation/test plan.

## 1. Executive summary

- The V1 schema already has a user identity table, role/status lookups, an email-verification
  timestamp, and hashed single-use token storage. V2 seeds `EMAIL_VERIFICATION` and `PASSWORD_RESET`
  token types. Those structures are sufficient foundations for the approved verification and
  password-reset flows; no additional verification/reset table is indicated by the inspected DDL.
- The schema has no refresh-token/session table and no fields for failed-login count, temporary lock,
  or password-change time. P-1 and P-2 add those structures; P-9 adds the approved email-trimming
  constraint.
- The backend has a deny-by-default stateless Spring Security configuration and OAuth2 resource
  server dependencies, but no user entity/repository, authentication endpoints, JWT configuration,
  password encoder, refresh-token implementation, mail delivery, or authentication tests.
- The existing audit port is suitable for security events, but authentication must send only
  allow-listed, non-secret values. There is no audit-log controller or public audit API.
- This audit did not connect to any database, execute SQL, run Flyway, activate the integration
  profile, access `.env`, or run Maven.

## 2. Scope and evidence inspected

Read-only inspection covered:

- [Architecture decisions](ARCHITECTURE_DECISIONS.md), [database design](../../database/documentation/DATABASE_DESIGN.md),
  [table reference](../../database/documentation/TABLE_REFERENCE.md), and
  [ER diagram](../../database/documentation/ER_DIAGRAM.md).
- [V1 initial schema](../../database/schema/V1__initial_schema.sql), [V2 reference seed](../../database/seed/V2__reference_data.sql),
  and the database setup and verification SQL files. SQL files were read only and were not executed.
- The backend Maven configuration, runtime and test properties, Java source inventory, authentication
  package, security configuration, common API/error classes, reference enums/converters, audit
  foundation, architecture test, and existing MySQL Testcontainers test.

## 3. Existing backend implementation

### Authentication and security

- `com.campusconnect.auth` contains only package markers for controller, DTO, entity, exception,
  mapper, port, repository, and service packages. There is no implemented user entity or repository,
  authentication service/controller, token persistence, login/registration DTO, or auth-specific
  exception.
- [SecurityConfig](../src/main/java/com/campusconnect/config/SecurityConfig.java) disables HTTP
  Basic and form login, sets stateless sessions, disables CSRF, permits only health endpoints, and
  denies all other requests. It has an empty `InMemoryUserDetailsManager` to prevent Spring from
  creating a generated default password. It does not configure JWT decoding, bearer authentication,
  an authentication manager, role authorization, or API-specific 401/403 handlers.
- No `JwtEncoder`, `JwtDecoder`, signing-key properties, password-encoder bean, failed-login policy,
  lockout implementation, refresh-token code, email sender, or auth API mapping was found.
- The only current REST mapping found is `GET /api/health`.

### Existing dependencies and configuration

| Area | Current state |
|---|---|
| Runtime | Java 21; Spring Boot parent 4.1.1 |
| Security | `spring-boot-starter-security` and `spring-boot-starter-oauth2-resource-server` are present |
| Argon2 support | Bouncy Castle `bcprov-jdk18on` 1.81 is present at runtime; no Argon2 encoder bean or password policy exists |
| Email | No Spring Boot mail starter or SMTP/Mailpit configuration is present |
| JWT/mail secrets | No JWT or mail properties are present in `application.properties`; datasource values are required from the process environment |
| Persistence safety | `spring.jpa.hibernate.ddl-auto=none`, `spring.sql.init.mode=never`, and `spring.jpa.open-in-view=false` |
| Flyway | No Flyway dependency is listed in the POM. Integration test properties explicitly disable Flyway. The documentation describes a future Flyway baseline, so migration support remains a setup prerequisite, not something performed in this audit. |
| Security tests | No auth/security test classes or explicit Spring Security test dependency are present |
| Integration tests | Testcontainers MySQL 8.0 dependencies and an opt-in Maven profile exist; the current integration test uses a random disposable database and only reads the MySQL server version |

`application-unit.properties` excludes datasource/JPA auto-configuration. The integration properties
keep schema creation disabled and Flyway disabled. No H2 dependency was found.

### Common API, reference, and audit foundations

- API success responses use `ApiResponse<T>` with a request ID. `ApiError` and
  `GlobalExceptionHandler` provide stable error envelopes for MVC/application exceptions. Spring
  Security filter-chain failures still need explicit handlers to use that envelope consistently.
- The 25 lookup enums are under `com.campusconnect.reference.enums`. `Role`, `AccountStatus`, and
  `TokenType` already map to seeded IDs. `LookupIdAttributeConverter` and
  `ReferenceIdConverters` use explicit `AttributeConverter`s with `autoApply=false`; unknown IDs
  raise `UnknownLookupIdException`, and null values remain null. Auth persistence should reuse these
  enum/converter conventions rather than ordinals or duplicated numeric constants.
- `common.port.AuditPort` accepts `AuditEvent`; `audit.service.AuditService` persists append-only
  audit rows using the repository's `append` method. `AuditLog` is Hibernate `@Immutable`; the
  repository exposes no update/delete methods. `AuditValueSanitizer` filters sensitive-looking JSON
  keys, but key filtering cannot guarantee that secret values never appear under innocuous keys.
  Auth callers must use allow-listed audit fields and never pass passwords, raw tokens, secrets, or
  authorization headers.
- `AuditEvent` has no description field and `AuditService` persists `description` as null. The audit
  DTO includes a description field because it maps the full table shape. There is no audit controller
  or API. Keep audit details out of public APIs unless a separate, explicitly authorized
  administrative requirement is approved.
- Existing ArchUnit rules include `auth`, `audit`, `reference`, and `notification` feature boundaries,
  prohibit package cycles, and restrict cross-feature dependencies to approved ports. Notification
  must remain a separate feature.

## 4. Authentication-related schema findings

All relevant tables use InnoDB, `utf8mb4`, and `utf8mb4_0900_ai_ci`. The schema documentation states
that time values are stored in UTC. The definitions below are from V1; lookup rows are from V2.

### `roles`

| Column | Definition |
|---|---|
| `role_id` | `TINYINT UNSIGNED NOT NULL AUTO_INCREMENT`, primary key |
| `code` | `VARCHAR(40) NOT NULL`, unique (`uq_roles_code`) |
| `name` | `VARCHAR(100) NOT NULL` |
| `description` | `VARCHAR(255) NULL` |
| `sort_order` | `SMALLINT UNSIGNED NOT NULL DEFAULT 0` |
| `is_active` | `TINYINT(1) NOT NULL DEFAULT 1` |
| `created_at` | `TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP` |
| `updated_at` | `TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP` |

V2 seeds `1=ADMIN`, `2=FACULTY`, and `3=STUDENT`. `users.role_id` has a restrictive FK to this table.
The FK guarantees a valid role row, not that public registration is allowed to assign every role.

### `account_statuses`

The columns and types match `roles`, with primary key `account_status_id` and unique key
`uq_account_statuses_code`. V2 seeds `1=PENDING`, `2=ACTIVE`, `3=REJECTED`, `4=SUSPENDED`, and
`5=DEACTIVATED`. `users.account_status_id` defaults to 1 (`PENDING`) and references this table with
`ON DELETE RESTRICT ON UPDATE CASCADE`.

### `users`

| Column | Definition |
|---|---|
| `user_id` | `BIGINT UNSIGNED NOT NULL AUTO_INCREMENT`, primary key |
| `name` | `VARCHAR(150) NOT NULL` |
| `email` | `VARCHAR(255) NOT NULL`, unique (`uq_users_email`) |
| `password_hash` | `VARCHAR(255) NOT NULL`; DDL comment says bcrypt/argon2 hash only, never plaintext |
| `phone` | `VARCHAR(20) NULL` |
| `role_id` | `TINYINT UNSIGNED NOT NULL` |
| `account_status_id` | `TINYINT UNSIGNED NOT NULL DEFAULT 1` |
| `profile_picture` | `VARCHAR(512) NULL` |
| `email_verified_at` | `DATETIME NULL` |
| `last_login_at` | `DATETIME NULL` |
| `status_reason` | `VARCHAR(500) NULL` |
| `status_changed_at` | `DATETIME NULL` |
| `status_changed_by` | `BIGINT UNSIGNED NULL` |
| `created_at` | `TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP` |
| `updated_at` | `TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP` |

Additional constraints/indexes:

- `uq_users_user_role` is unique on `(user_id, role_id)` for role-specific profile foreign keys.
- Indexes: `(role_id, account_status_id)`, `(account_status_id, created_at)`, `name`, and
  `status_changed_by`.
- `role_id` references `roles` with `ON DELETE RESTRICT ON UPDATE CASCADE`.
- `account_status_id` references `account_statuses` with `ON DELETE RESTRICT ON UPDATE CASCADE`.
- `status_changed_by` self-references `users(user_id)` with `ON DELETE SET NULL ON UPDATE CASCADE`.
- `chk_users_name` requires a non-empty trimmed name.
- The table collation makes the unique email comparison case-insensitive/accent-insensitive. No
  explicit email-normalization rule or status-transition rule is encoded in the DDL.
- No `failed_login_count`, `locked_until`, or `password_changed_at` columns exist.
- The DDL does not enforce that an account must be email-verified before it becomes `ACTIVE`.

### `token_types` and `user_tokens`

`token_types` has the same lookup-table shape as `roles` and is uniquely keyed by `token_type_id` and
`uq_token_types_code`. V2 seeds `1=EMAIL_VERIFICATION` and `2=PASSWORD_RESET`.

| `user_tokens` column | Definition |
|---|---|
| `token_id` | `BIGINT UNSIGNED NOT NULL AUTO_INCREMENT`, primary key |
| `user_id` | `BIGINT UNSIGNED NOT NULL` |
| `token_type_id` | `TINYINT UNSIGNED NOT NULL` |
| `token_hash` | `CHAR(64) NOT NULL`; DDL comment specifies SHA-256 of emailed token, raw token never stored |
| `expires_at` | `DATETIME NOT NULL` |
| `used_at` | `DATETIME NULL` |
| `requested_ip` | `VARCHAR(45) NULL` |
| `created_at` | `TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP` |

`token_hash` is unique (`uq_user_tokens_hash`). Other indexes are `(user_id, token_type_id,
used_at)` and `expires_at`. The user FK cascades on delete/update; the type FK restricts delete and
cascades update. The schema allows multiple tokens per user/type and does not encode rate limits,
single-active-token policy, or consumption rules; those must be enforced by transactional backend
logic.

### Role-specific profiles directly associated with user identity

The three profile tables use `user_id` as their primary key and a stored generated `role_id`
constant in a composite FK to `users(user_id, role_id)`. This prevents a profile from being attached
to a user with the wrong role. The profile FK cascades on user deletion and restricts role updates.

- `admin_profiles`: required `administrator_number VARCHAR(30)` (unique) and
  `designation VARCHAR(100)`.
- `faculty_profiles`: required `faculty_number VARCHAR(30)` (unique), `department_id
  INT UNSIGNED`, and `designation VARCHAR(100)`; optional qualification, cabin, visiting-hours note,
  research interests, bio, and joined date.
- `student_profiles`: required `student_number VARCHAR(30)` (unique), `department_id INT UNSIGNED`,
  `program_id INT UNSIGNED`, `current_semester_no TINYINT UNSIGNED DEFAULT 1`, and
  `admission_year YEAR`; `section_id INT UNSIGNED` is nullable.

The profile requirements mean registration must coordinate creation of a complete role profile; an
identity-only row is not a complete faculty/student registration flow.

### `audit_logs`

| Column | Definition |
|---|---|
| `audit_id` | `BIGINT UNSIGNED NOT NULL AUTO_INCREMENT`, primary key |
| `actor_user_id` | `BIGINT UNSIGNED NULL` |
| `actor_email` | `VARCHAR(255) NULL` |
| `actor_role_code` | `VARCHAR(40) NULL` |
| `is_admin_action` | `TINYINT(1) NOT NULL DEFAULT 0` |
| `action` | `VARCHAR(100) NOT NULL` |
| `entity_type` | `VARCHAR(100) NULL` |
| `entity_id` | `VARCHAR(64) NULL` |
| `description` | `VARCHAR(500) NULL` |
| `old_values`, `new_values` | `JSON NULL` |
| `ip_address` | `VARCHAR(45) NULL` |
| `user_agent` | `VARCHAR(512) NULL` |
| `created_at` | `TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP` |

Indexes cover `(actor_user_id, created_at)`, `(entity_type, entity_id)`, `(action, created_at)`,
`(is_admin_action, created_at)`, and `created_at`. The actor FK uses `ON DELETE SET NULL ON UPDATE
CASCADE`, preserving audit history. The database design document recommends granting the application
account `INSERT, SELECT` only; Hibernate immutability alone does not enforce database privileges.

### Verification/reset support and schema gaps

- **Email verification:** structurally supported by `users.email_verified_at`, the
  `EMAIL_VERIFICATION` token type, and hashed/expiring/one-use-capable `user_tokens` rows.
- **Password reset:** structurally supported by the `PASSWORD_RESET` token type and the same token
  columns. A separate reset table is not required by the inspected DDL.
- **Refresh tokens:** not modelled. `user_tokens` has no family, rotation, or revocation state and is
  documented as recovery/verification-token storage. A separate `refresh_tokens` table is required.
- **Login lockout/password changes:** the three approved P-2 user fields are absent.
- **Other authentication tables:** no separate password-reset, verification, session, or refresh
  table exists in V1. `audit_logs` is the only other directly relevant history table.

## 5. Required schema changes — proposal only, not applied

The following P-1, P-2, and P-9 definitions form the proposed authentication schema batch. They
follow the V1 type conventions and the approved decision register. They are **not migration files
and have not been executed**. The `revoked_reason` representation below is a proposed column type;
its permitted values remain undecided.

### Confirmed design constraints

- HS256 access JWTs expire after 15 minutes and are sent in the Authorization Bearer header;
  refresh tokens are sent in JSON.
- Refresh tokens are 256-bit random values, with only SHA-256 hashes stored; rotation/reuse
  detection uses a separate `refresh_tokens` table, a 7-day idle lifetime, and a 30-day absolute
  family lifetime.
- Passwords use Argon2id and have a 12-character minimum. No hardcoded credentials or default
  accounts are permitted.
- Email verification precedes account approval. Role assignment is backend-controlled; there is no
  public role-change API.
- The first administrator is provisioned only through the one-time interactive bootstrap in Phase
  3D. Security audit events use `AuditPort`.
- Email is sent after the relevant transaction commits; local development uses Mailpit and
  production uses SMTP.
- Database integration tests use disposable MySQL Testcontainers, never H2.

### P-1: `refresh_tokens`

A separate table is required for refresh credentials. Generate each raw refresh token using 256
bits of randomness and persist only its SHA-256 hexadecimal hash. `family_id` is a UUID-compatible
16-byte identifier. On initial issuance, set `absolute_expires_at` to 30 days after family creation.
For each newly issued token, set `expires_at` to the earlier of 7 days after issuance and the family
`absolute_expires_at`. Rotation consumes the old row (`used_at`, `replaced_by_id`) and inserts the
replacement in the same transaction. Keep consumed and revoked rows until the approved reuse
detection/retention window has elapsed. Do not store raw IP addresses.

```sql
CREATE TABLE refresh_tokens (
  refresh_token_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  user_id BIGINT UNSIGNED NOT NULL,
  token_hash CHAR(64) NOT NULL COMMENT 'SHA-256 hex digest; raw token is never stored',
  family_id BINARY(16) NOT NULL,
  expires_at DATETIME NOT NULL,
  absolute_expires_at DATETIME NOT NULL,
  used_at DATETIME NULL,
  replaced_by_id BIGINT UNSIGNED NULL,
  revoked_at DATETIME NULL,
  revoked_reason VARCHAR(100) NULL,
  last_used_at DATETIME NULL,
  user_agent VARCHAR(512) NULL COMMENT 'Truncated before persistence; raw IP is not stored',
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (refresh_token_id),
  UNIQUE KEY uq_refresh_tokens_hash (token_hash),
  KEY ix_refresh_tokens_user_family (user_id, family_id),
  KEY ix_refresh_tokens_family (family_id),
  KEY ix_refresh_tokens_expires (expires_at),
  KEY ix_refresh_tokens_absolute_expires (absolute_expires_at),
  CONSTRAINT fk_refresh_tokens_user
    FOREIGN KEY (user_id) REFERENCES users (user_id)
    ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT fk_refresh_tokens_replaced_by
    FOREIGN KEY (replaced_by_id) REFERENCES refresh_tokens (refresh_token_id)
    ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT chk_refresh_tokens_expiry
    CHECK (expires_at <= absolute_expires_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
```

| Column | Proposed meaning |
|---|---|
| `refresh_token_id` | Surrogate row identifier |
| `user_id` | Owning user; deletion is restricted while refresh history exists |
| `token_hash` | Unique SHA-256 hexadecimal hash; never the raw token |
| `family_id` | UUID-compatible 16-byte identifier shared by rotated tokens |
| `expires_at` | Per-token idle expiry, no later than the family absolute expiry |
| `absolute_expires_at` | Fixed family expiry, 30 days from family creation |
| `used_at` | Time the token was consumed by successful rotation |
| `replaced_by_id` | Nullable link to the replacement token row; deletion is restricted |
| `revoked_at` | Time the token/family was revoked |
| `revoked_reason` | Nullable reason code; allowed values are not decided here |
| `last_used_at` | Most recent server-processed presentation of the known token |
| `user_agent` | Optional user-agent snapshot, truncated to 512 characters; no IP column |
| `created_at` | Row creation timestamp |

The unique hash key is the token-hash lookup index. The `(user_id, family_id)` and `family_id`
indexes support user/family lookup and family-wide revocation; the two expiry indexes support idle
and absolute-expiry cleanup. Truncate `user_agent` to 512 characters before persistence. A token is
eligible for refresh only while it is unexpired, unused, and unrevoked. On successful rotation, set
`used_at` and `last_used_at`, and set `replaced_by_id` to the replacement row. On logout or family
revocation, set `revoked_at` and a policy-approved `revoked_reason`. Re-presenting a consumed token
must trigger reuse handling and family revocation. Keep both consumed and revoked token rows long
enough to detect reuse; the precise retry window and retention duration remain unresolved.

`ON DELETE RESTRICT` on both foreign keys preserves refresh-chain history and prevents deletion of a
referenced token or user. The user FK intentionally differs from `user_tokens`: refresh-token
history must not disappear as a side effect of deleting an account.

### P-2: login lockout and password-change fields on `users`

```sql
ALTER TABLE users
  ADD COLUMN failed_login_count SMALLINT UNSIGNED NOT NULL DEFAULT 0,
  ADD COLUMN locked_until DATETIME NULL,
  ADD COLUMN password_changed_at DATETIME NULL;
```

The default count preserves existing rows without inventing failed-attempt history; null
`password_changed_at` means no recorded change time. `locked_until` is temporary authentication
lockout state, distinct from administrative `account_status_id=SUSPENDED`. The threshold, duration,
counter reset, saturation behavior, and rate-limiting policy are unresolved and must not be inferred
from the column definitions.

### P-9: email normalization constraint on `users`

```sql
ALTER TABLE users
  ADD CONSTRAINT chk_users_email_trimmed
  CHECK (email = TRIM(email));
```

This enforces the approved no-leading/trailing-space rule without silently changing submitted email
values. Before applying the constraint to any populated database, check for existing
non-trimmed values and decide how to handle them; this audit neither queried nor changed data.

## 6. Proposed API endpoints and DTOs

All Phase 3C feature endpoints use `/api/v1`. These are proposals; no controller is implemented.

| Endpoint | Request/response shape |
|---|---|
| `POST /api/v1/auth/email-verification-requests` | `EmailVerificationRequest` (email); same generic response for existing/non-existing or already verified accounts |
| `POST /api/v1/auth/email-verifications` | `VerifyEmailRequest` (opaque token); response reports completion without exposing account internals |
| `POST /api/v1/auth/login` | `LoginRequest` (email, password); `TokenResponse` (access token, bearer type, expiry, refresh token) only for verified `ACTIVE` accounts |
| `POST /api/v1/auth/refresh` | `RefreshRequest` (refresh token in JSON body); rotated `TokenResponse` |
| `POST /api/v1/auth/logout` | `LogoutRequest` (refresh token in JSON body); generic success after revoking the presented session/family |
| `POST /api/v1/auth/password-reset-requests` | `PasswordResetRequest` (email); same generic response regardless of account existence |
| `POST /api/v1/auth/password-resets` | `ResetPasswordRequest` (token, new password); generic success/failure without leaking account details |
| `POST /api/v1/admin/users/{userId}/approval` | Admin-only `ApproveUserRequest`; reject approval until email verification is complete; does not change a user's role |

`POST /api/v1/auth/registrations` is deferred to Phase 3D, together with role-specific profile
creation. First-admin creation is also a Phase 3D one-time interactive command, not an HTTP endpoint.
Phase 3C may implement the account-status transition service and protected approval endpoint, but
the first-admin bootstrap that makes an initial administrator available is deferred. Do not add a
public audit endpoint. Apply the existing `ApiResponse`/`ApiError` conventions, with security
filter-chain 401/403 handlers that do not reveal internal details.

## 7. Proposed security architecture and implementation plan

Phase 3C implementation should remain inside `com.campusconnect` and the existing feature
boundaries: `auth.controller`, `auth.dto`, `auth.entity`, `auth.exception`, `auth.mapper`,
`auth.port`, `auth.repository`, and `auth.service`. Keep `notification` separate and route audit
events through the existing `common.port.AuditPort`.

### Phase 3C

1. **Security skeleton**
   - Classes: update `SecurityConfig`; add JWT properties/encoder/decoder, authentication converter,
     and security-specific 401/403 handlers.
   - Keep stateless behavior and deny-by-default authorization. Permit only the approved login,
     refresh, logout, password-reset, and email-verification routes; protect all other routes by
     authentication and role. Keep access tokens in the Authorization Bearer header and refresh
     tokens in JSON bodies.
   - Tests: public/protected route matrix, valid/invalid bearer handling, and `ApiError` responses for
     401/403.

2. **Auth core**
   - Classes: `User`, `UserToken`, and `RefreshToken` entities; their repositories; DTO/error
     foundations; and explicit reference enum converters for role/status/token type.
   - Apply the approved P-1, P-2, and P-9 schema batch only after migration approval. Enforce
     Argon2id and the 12-character minimum. The common-password list source remains unresolved.
   - Tests: MySQL column mappings, enum conversion, unique email/token hash, email trim check,
     refresh self-reference, restrictive deletes, and validation boundaries.

3. **Login**
   - Classes: `LoginRequest`, `TokenResponse`, `AuthenticationService`, `UserRepository`,
     `PasswordPolicy`, and a configured `PasswordEncoder`.
   - Endpoint: `POST /api/v1/auth/login`.
   - Require a correct Argon2id password, verified email, `ACTIVE` account status, valid
     backend-stored role, and no active temporary lock. Use a uniform external failure response for
     unknown, unverified, pending, locked, and bad-password accounts. Issue a 15-minute HS256 access
     token and initial refresh token only when all checks pass.
   - Tests: credential cases, account-state gates, lockout, token claims/lifetime, and uniform
     external errors.

4. **Refresh and reuse detection**
   - Classes: `RefreshTokenService`, `RefreshTokenRepository`, refresh request/response DTOs, and
     family-lock/revoke repository operations.
   - Endpoint: `POST /api/v1/auth/refresh`.
   - Generate a 256-bit random token, return the raw token only in JSON, and store only its SHA-256
     hash. Enforce 7-day idle and 30-day absolute expiry. On rotation set `used_at`,
     `replaced_by_id`, and `last_used_at`; retain the prior row. On replay of a consumed token, revoke
     its entire family in the same committed transaction. Never store an IP address or raw token.
   - Tests: rotation, expiry boundaries, replay, family revocation, concurrency, and committed
     revocation after an authentication failure.

5. **Logout**
   - Classes: `LogoutService` and refresh-token repository.
   - Endpoint: `POST /api/v1/auth/logout`.
   - Revoke the selected refresh-token scope and set `revoked_at`/`revoked_reason`. Whether that
     scope is one family or all families for a user remains unresolved. Access tokens remain usable
     until expiry unless an immediate-revocation mechanism is approved.
   - Tests: valid/unknown/already-revoked token, repeat logout, selected scope, and access-token
     expiry expectations.

6. **Password reset**
   - Classes: `PasswordRecoveryService`, `PasswordResetRequest`, `ResetPasswordRequest`,
     `PasswordPolicy`, `UserTokenRepository`, and `RefreshTokenRepository`.
   - Endpoints: `POST /api/v1/auth/password-reset-requests` and
     `POST /api/v1/auth/password-resets`.
   - Use the existing `PASSWORD_RESET` token type and hashed/expiring `user_tokens` rows. Return
     indistinguishable reset-request responses, consume reset tokens once, enforce Argon2id and the
     12-character minimum, set `password_changed_at`, reset failed-login state according to the
     approved policy, and revoke refresh sessions. Do not invent composition rules or a common-list
     source.
   - Tests: no-enumeration response, token hash/expiry/reuse, password boundaries, session revocation,
     and post-commit mail behavior.

7. **Email verification**
   - Classes: `EmailVerificationService`, verification DTOs, `UserTokenRepository`, and an
     after-commit email event.
   - Endpoints: `POST /api/v1/auth/email-verification-requests` and
     `POST /api/v1/auth/email-verifications`.
   - Use the existing `EMAIL_VERIFICATION` token type. Store only a one-time token hash, consume it
     once, and set `email_verified_at`. Email verification must precede account approval; it does not
     itself activate an account. Phase 3D registration will create/send the initial verification
     token.
   - Tests: valid/expired/unknown/reused token, concurrent consumption, no-enumeration, and no
     activation before approval.

8. **Account-status transitions and role authorization**
   - Classes: status-transition service, approval DTO/controller, authorization rules, and authority
     converter.
   - Endpoint: admin-only `POST /api/v1/admin/users/{userId}/approval`.
   - Validate every transition server-side; reject approval until email verification is complete.
     Use persisted `Role` and `AccountStatus` values, never client-supplied JWT role data. There is no
     public role-change API. Protect transition operations with admin authority. The first admin
     needed to invoke approval is provisioned only in Phase 3D.
   - Tests: legal/illegal transitions, unverified approval rejection, student/faculty/admin access
     matrix, forged claims, and self-escalation attempts.

9. **Token purge**
   - Classes: `TokenPurgeService`, repositories, and a scheduled job or explicitly invoked
     maintenance task.
   - No public endpoint.
   - Purge expired/used verification and password-reset tokens and refresh-token rows only after the
     approved reuse-detection/retention window. Do not purge consumed/revoked refresh rows while
     replay detection still depends on them. The cadence and retention interval are unresolved.
   - Tests: eligible/ineligible purge boundaries, retained used/revoked rows, and idempotent cleanup.

10. **Security audit logging**
    - Classes: auth services call `common.port.AuditPort`; existing `AuditEvent`/`AuditService`
      remain the shared port and implementation.
    - No public API.
    - Record allow-listed login, verification, approval, refresh reuse, logout, reset, and
      status-transition events. Keep audit writes append-only. Do not include passwords, raw tokens,
      access tokens, secrets, authorization headers, IP addresses from refresh-token requests, or
      unrestricted request bodies.
    - Tests: event mapping, sensitive-value/key redaction, anonymous actor handling, append-only
      persistence, and transaction behavior.

11. **Email delivery**
    - Classes: auth-owned email event/port and notification-side listener/provider configuration;
      do not make auth depend on notification implementation classes.
    - Publish after token/user transactions commit. Use Mailpit locally and SMTP in production, with
      credentials supplied by deployment configuration. Do not log raw tokens or full verification/
      reset URLs.
    - Tests: no send before commit/on rollback, delivery failure behavior, provider configuration,
      and no raw-token logging. Whether delivery uses retryable best-effort events or a durable
      outbox remains unresolved.

### Phase 3D — explicitly deferred

- Implement academic/profile features and profile provisioning.
- Add registration and role-specific profile creation, including
  `POST /api/v1/auth/registrations`. Public registration must not assign `ADMIN`.
- Add the one-time interactive first-admin bootstrap. It must prompt securely, never accept or log
  command-line passwords, create no defaults, refuse if an `ACTIVE` admin exists, create the
  required `admin_profiles` row, and be race-safe. Its email-verification/activation sequence must
  be resolved without bypassing the approved email-verification-before-approval rule.
- Implement the faculty directory.

Tests for registration, profile atomicity, and bootstrap belong to Phase 3D, not the Phase 3C
implementation batch.

## 8. Testing strategy

### Unit and web/security tests

- Test password policy, Argon2id hash/verify behavior, and the common-password checker without
  external transmission of the candidate password.
- Test account-state gates, failed-login state updates and concurrency without assuming unresolved
  threshold/reset values, reset/verification token lifecycle, JWT signing/validation, refresh
  rotation/reuse, logout, and token purge.
- Use Spring MVC/security tests for endpoint validation, role matrix, 401/403 error shape,
  no-enumeration responses, and ensuring refresh values are accepted only in the JSON body.
- Verify audit events contain only approved metadata and never raw credentials/tokens.
- Verify email events are dispatched after successful commit only; cover rollback and delivery
  failure behavior.
- Defer registration/profile atomicity and first-admin bootstrap tests to Phase 3D.

### MySQL integration tests (future approved phase only)

- Use the existing Testcontainers MySQL 8.0 approach with a disposable random database and no H2.
  Build the test schema only from approved schema sources/migrations inside that disposable
  container; never use a developer database URL or `campusconnect_fresh`.
- Cover JPA mappings/converters, unique email/token hashes, token consumption and rotation
  transactions, row/family locking under concurrent refresh, lockout persistence, and audit JSON
  persistence.
- The current `MysqlRepositoryIT` only reads `SELECT VERSION()` and does not exercise user/auth
  tables. Its opt-in profile was not activated during this audit. Expand it only after the
  corresponding schema changes and test setup are approved.

## 9. Corrected implementation roadmap

Follow the approved phase boundary:

### Phase 3C

1. Security skeleton.
2. Auth core, including approved P-1/P-2/P-9 schema, entities, repositories, and password policy.
3. Login.
4. Refresh and reuse detection.
5. Logout.
6. Password reset.
7. Email verification.
8. Account-status transitions, with email verification required before approval.
9. Token purge, respecting the approved reuse-detection retention window.

Registration and role-specific profile creation are not Phase 3C work. The initial-admin bootstrap
is also not Phase 3C work.

### Phase 3D

1. Academic and profile implementation.
2. Registration and role-specific profile creation.
3. One-time interactive first-admin bootstrap.
4. Faculty directory.

Use the Phase 3C unit/security/architecture and disposable MySQL Testcontainers tests described
above. Registration, profile, bootstrap, and faculty-directory tests belong to Phase 3D. Run the
normal Maven build only after implementation is approved; keep the integration profile opt-in.

## 10. Unresolved decisions — no values assumed

1. **Lockout threshold and duration:** choose both values; neither is present in the schema or
   approved decisions.
2. **Failed-login counter reset and rate limiting:** decide when the counter resets, its cap, and
   request-rate controls. Do not infer these from the new columns.
3. **Common-password list source:** choose a local/offline checker and update policy. Do not send
   candidate passwords to a third party.
4. **JWT issuer/audience and signing-key rotation:** confirm the issuer and audience validation
   policy and the operational key-rotation process for HS256.
5. **Immediate access-token invalidation:** decide whether a suspension, logout, or password reset
   must invalidate already-issued access tokens before their 15-minute expiry. Without a
   database/version check or revocation list, status changes may otherwise take effect at expiry.
6. **Refresh-token retry window and retention:** define which retried requests are tolerated and how
   long used/revoked rows are retained for reuse detection before token purge.
7. **Logout scope:** decide whether logout revokes the current family or every refresh-token family
   for that user.
8. **Email delivery retry/outbox:** decide whether best-effort after-commit delivery plus resend is
   sufficient or whether a durable outbox is required.
9. **Email rate limits:** choose limits for verification and password-reset requests while preserving
   generic responses that do not enable account enumeration.
10. **Phase 3D registration/profile policy:** confirm which roles can self-register, required
    profile fields, and which profile service owns atomic creation. This work remains deferred to
    Phase 3D.
11. **Phase 3D bootstrap/email verification:** decide how the first admin proves email ownership
    before activation when no active admin exists, and how simultaneous bootstrap invocations are
    serialized.
12. **Audit privacy:** decide whether failed attempts for unknown addresses retain an actor-email
    snapshot. Prefer not to store raw, attacker-supplied values. Enforce database `INSERT, SELECT`
    privileges in deployment; `@Immutable` is not a database permission boundary.
13. **Migration tooling:** the database docs describe Flyway ownership, but the inspected POM has no
    Flyway dependency and integration properties disable Flyway. Decide and approve migration/test
    setup separately; no migration was created or run here.

## 11. Audit-stage completion

Only this Markdown report was created. No Java source, test, SQL, migration, or Maven dependency was
changed. No database was contacted, no SQL/Flyway/integration profile was run, and no `.env` file was
opened. No build or test command was run because this stage makes no code changes.
