# Contributing to CampusConnect 2.0

Thank you for considering a contribution. Keep changes focused, preserve existing behavior unless
the change is intentional, and document operational or API changes.

## Before you start

- Use Java 21, Maven, Node.js/npm, and MySQL 8 for the relevant work.
- Read the root [README](README.md), [backend guide](backend/README.md), and the applicable
  architecture or feature documentation.
- Check for an existing issue or discussion before beginning a large or behavior-changing change.

## Development workflow

1. Create a focused branch from the current `main` branch.
2. Keep the change limited to its intended feature or fix.
3. Add or update tests for behavior that changes.
4. Update directly related documentation, including environment-variable templates when settings
   change. Keep templates placeholder-only.
5. Review the final diff and confirm no generated files, local configuration, logs, or credentials
   are included.

## Validation

For frontend changes, run from `frontend`:

```powershell
npm test
npm run lint
npm run build
```

For backend changes, run from `backend`:

```powershell
mvn test
```

The opt-in backend integration tests require Docker:

```powershell
mvn -Pintegration-tests verify
```

Do not run schema scripts against a shared or production database as part of routine validation.
Do not send real SMTP messages from tests; use mocks or the local Mailpit capture profile.

## Database and API changes

- Schema changes must be additive where possible, ordered, and documented. Never silently change
  the order or intent of an existing migration.
- Update database documentation and endpoint behavior documentation when applicable.
- Preserve request validation, stable API errors, authenticated-user ownership checks, and
  server-side role authorization.
- Do not document a feature as implemented unless the corresponding frontend/backend behavior
  exists.

## Security and configuration

- Never commit `.env` files, passwords, signing keys, SMTP credentials, API tokens, private keys,
  personal data, or sensitive logs.
- Use `backend/.env.example` only for safe placeholder values; do not put working credentials in
  examples or tests.
- Keep user-provided data and account ownership checks on the server side.
- Report suspected secret exposure promptly; adding a file to `.gitignore` does not remove a secret
  from Git history.

## Pull requests

Provide a concise description, link the related issue when available, list the validation commands
you ran, and call out any database, configuration, or compatibility impact. Include screenshots
only for genuine UI changes and ensure they contain no personal or secret data.
