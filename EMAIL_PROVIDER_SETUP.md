# CampusConnect email provider setup

## Brevo SMTP setup

1. Enable transactional email in Brevo and create an SMTP key in its SMTP/API settings. Use the
   SMTP login shown by Brevo as `SPRING_MAIL_USERNAME` and the SMTP key as `SPRING_MAIL_PASSWORD`.
   Do not use the Brevo account password or an API key.
2. Verify the sender address in Brevo. For domain-based sending, authenticate the domain and publish
   the exact SPF/DKIM records Brevo provides. Configure DMARC according to university policy. Do
   not send until the sender is verified.
3. Configure the Brevo SMTP transport:

   | Variable | Value |
   | --- | --- |
   | `SPRING_MAIL_HOST` | `smtp-relay.brevo.com` |
   | `SPRING_MAIL_PORT` | `587` |
   | `CAMPUSCONNECT_SMTP_AUTH_ENABLED` | `true` |
   | `CAMPUSCONNECT_SMTP_STARTTLS_ENABLED` | `true` |
   | `CAMPUSCONNECT_SMTP_STARTTLS_REQUIRED` | `true` |
   | `CAMPUSCONNECT_SMTP_SSL_ENABLED` | `false` |

   Set `CAMPUSCONNECT_EMAIL_FROM` to the verified sender,
   `CAMPUSCONNECT_EMAIL_FROM_NAME` to the desired display name, and
   `CAMPUSCONNECT_FRONTEND_BASE_URL` to the deployed HTTPS frontend origin.
4. Generate the outbox encryption key with a cryptographically secure generator:

   ```powershell
   openssl rand -base64 32
   ```

5. Put the SMTP key and outbox encryption key in the deployment secret manager. Set non-secret
   transport and sender settings in the deployment environment. Spring Boot does not load `.env`
   automatically; `.env.example` is placeholder-only and must not be used as a secret store.

SMTP authentication defaults to enabled and is configurable using
`CAMPUSCONNECT_SMTP_AUTH_ENABLED`. Keep authentication enabled for Brevo. The default connection,
read, and write timeouts are 5 seconds each. Never disable TLS for production SMTP.

## Environment variables

Required for the normal SMTP profile:

| Variable | Purpose |
| --- | --- |
| `SPRING_MAIL_HOST` | Provider SMTP hostname |
| `SPRING_MAIL_PORT` | SMTP port |
| `SPRING_MAIL_USERNAME` | Provider-issued SMTP username |
| `SPRING_MAIL_PASSWORD` | Provider-issued SMTP credential |
| `CAMPUSCONNECT_EMAIL_FROM` | Provider-verified sender address |
| `CAMPUSCONNECT_EMAIL_FROM_NAME` | Optional visible sender name |
| `CAMPUSCONNECT_FRONTEND_BASE_URL` | Deployed frontend origin used by action links |
| `CAMPUSCONNECT_EMAIL_OUTBOX_ENCRYPTION_KEY` | Base64 for exactly 32 random bytes |

Transport configuration:

| Variable | Default | Purpose |
| --- | --- | --- |
| `CAMPUSCONNECT_SMTP_AUTH_ENABLED` | `true` | Enable SMTP AUTH; keep enabled for Brevo |
| `CAMPUSCONNECT_SMTP_STARTTLS_ENABLED` | `true` | Enable STARTTLS |
| `CAMPUSCONNECT_SMTP_STARTTLS_REQUIRED` | `true` | Refuse a plaintext fallback |
| `CAMPUSCONNECT_SMTP_SSL_ENABLED` | `false` | Use implicit TLS when required |
| `CAMPUSCONNECT_SMTP_CONNECTION_TIMEOUT_MS` | `5000` | Socket connection timeout |
| `CAMPUSCONNECT_SMTP_READ_TIMEOUT_MS` | `5000` | SMTP response timeout |
| `CAMPUSCONNECT_SMTP_WRITE_TIMEOUT_MS` | `5000` | SMTP write timeout |

## One-message SMTP smoke test

The smoke test is an opt-in Failsafe test, not a public HTTP endpoint. It bypasses account
workflows and the outbox so it tests the configured SMTP connection without creating user
records. It sends exactly one generic message to `CAMPUSCONNECT_SMTP_TEST_RECIPIENT`. Use only a
non-production inbox you control and authorize. The test logs only that the provider accepted the
smoke message and its template type; it does not log the recipient, body, SMTP settings, credentials,
or provider exception text.

1. Set the normal SMTP configuration plus `CAMPUSCONNECT_SMTP_TEST_RECIPIENT` in the current
   process environment through approved configuration tooling. Do not put credentials in command
   arguments or shell history.
2. For this single invocation only, set `CAMPUSCONNECT_SMTP_SMOKE_TEST_AUTHORIZED=true`.
3. From `backend`, run:

   ```powershell
   mvn -Pintegration-tests -Dit.test=SmtpProviderSmokeTestIT -Dcampusconnect.smtp-smoke-test=true verify
   ```

   Both gates are required: the system property in the command and the authorization environment
   variable. If either is absent, the test is skipped and sends nothing. Remove the authorization
   setting after the run. Never enable it in CI, shared environments, or a deployed service.
4. A passing test means the SMTP server accepted one message. Confirm receipt in the controlled
   inbox and check Brevo's transactional email logs for delivery/bounce status. Provider acceptance
   alone is not proof of inbox delivery.

Optional worker controls are `CAMPUSCONNECT_EMAIL_OUTBOX_POLL_INTERVAL_MS`,
`CAMPUSCONNECT_EMAIL_OUTBOX_BATCH_SIZE`, `CAMPUSCONNECT_EMAIL_OUTBOX_LEASE_SECONDS`,
`CAMPUSCONNECT_EMAIL_OUTBOX_MAX_ATTEMPTS`,
`CAMPUSCONNECT_EMAIL_OUTBOX_RETRY_INITIAL_SECONDS`, and
`CAMPUSCONNECT_EMAIL_OUTBOX_RETRY_MAX_SECONDS`.

Use the transport configuration specified by the provider. Authenticated STARTTLS commonly uses
port 587. Implicit TLS commonly uses port 465; for that mode disable STARTTLS and enable
`CAMPUSCONNECT_SMTP_SSL_ENABLED`. These are common conventions, not universal provider guarantees.
Never disable TLS for a production SMTP connection.

For services such as Brevo or Amazon SES, use the provider's SMTP endpoint for the account/region,
SMTP-specific username and password, and the sender identity verified in that provider. SES SMTP
credentials are distinct from ordinary AWS access keys. Follow each provider's current onboarding,
rate-limit, sandbox, and DNS instructions; the application does not verify provider readiness for
you.

## Local Mailpit capture

Mailpit captures mail for local inspection; it does not send mail to real inboxes. Run it bound to
loopback:

```powershell
docker run --rm --name campusconnect-mailpit -p 127.0.0.1:1025:1025 -p 127.0.0.1:8025:8025 axllent/mailpit
```

Then start the backend from `backend`:

```powershell
.\scripts\run-local.ps1 -LocalMailCapture
```

The launcher uses `application-local-mail-capture.properties`, points SMTP at
`127.0.0.1:1025`, and uses `http://localhost:5173` for frontend links. The backend still requires
database/JWT configuration and an outbox encryption key. Open `http://127.0.0.1:8025` to inspect
messages. Keep this UI local-only because verification and reset emails contain one-time links.

For intentionally unavailable local mail, use `.\scripts\run-local.ps1 -LocalNoMail`. That profile
does not create an SMTP sender; registration fails explicitly and rolls back. It is not a production
configuration.

## Key rotation and incident handling

Do not replace `CAMPUSCONNECT_EMAIL_OUTBOX_ENCRYPTION_KEY` while encrypted pending or retryable
events remain. Drain the queue first, or perform a reviewed re-encryption migration with the old
and new keys available only to the controlled migration process. Restrict key access and never
print it in diagnostics.

Provider authentication and sender-verification failures are terminal for the affected event and
are recorded with a sanitized failure code. Temporary SMTP failures retry with bounded exponential
backoff. After correcting a permanent configuration problem, new events can be sent; failed rows
require an explicitly reviewed operational replay procedure rather than an automatic infinite
retry.
