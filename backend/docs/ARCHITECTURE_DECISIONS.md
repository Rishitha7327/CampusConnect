# Approved architecture decisions preserved for later phases

This document records approved future design constraints. Phase 3A scaffolds the backend and does
not implement feature modules, authentication flows, lookup tables, or timetable/attendance changes.

## Platform and API

- Java package root: `com.campusconnect`.
- API version prefix: `/api/v1`.
- Process health endpoint: `/api/health`.
- Entity-to-DTO mapping is handwritten.
- The 25 lookup tables will each be represented by a Java enum with a custom ID converter.

## Database and account management

- MySQL 8.0 is the target database.
- Flyway will baseline the existing development database at version V2; new migrations begin at V3.
- Database access will use separate `MIGRATOR`, `APP`, and `MAINT` accounts with distinct privileges.
- The first administrator is provisioned only through a secure, one-time bootstrap command.
- No hardcoded credentials or default administrator, faculty, or student accounts are permitted.
- The application must never access the legacy `campusconnect_fresh` database.

## Authentication and credentials

- Use Spring Security OAuth2 Resource Server with JWT signing algorithm HS256.
- Access tokens expire after 15 minutes.
- Refresh tokens rotate and are stored in the dedicated `refresh_tokens` table.
- Passwords use Argon2id with a minimum length of 12 characters.
- Access tokens are bearer tokens in the `Authorization` header; refresh tokens are sent in the JSON
  request body.

## P-10: group-aware timetable and attendance

New tables:

- `timetable_groups`
- `timetable_group_members`
- `course_enrollment_periods`

Changes to existing tables:

- `timetable_entries` becomes group-aware for scheduling.
- `attendance_sessions` becomes group-aware for attendance sessions.

Rules to preserve:

- Lab batch membership is assigned manually and historically preserved with `valid_from` and
  `valid_to`.
- Elective group membership is derived from `course_enrollments`.
- Enrollment history is retained using effective dates.
- Attendance applies strict historical group validation.
- A batch change does not invalidate already recorded attendance.
- Faculty, classroom, and student timetable clashes must be prevented.

P-10 remains a documented future constraint only in Phase 3A; none of its modules or schema
changes are implemented here.
