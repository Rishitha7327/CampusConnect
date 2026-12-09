# DATABASE_DESIGN - CampusConnect 2.0

Target: MySQL 8.0 (tested on 8.0.46), InnoDB, `utf8mb4` / `utf8mb4_0900_ai_ci`, database `campusconnect_v2_dev`.
Scope: schema + reference data only. No backend code, no user accounts.

## 1. Files

| File | Purpose |
|---|---|
| `database/setup/create_database.sql` | Manual script: inspects the connection, then `CREATE DATABASE IF NOT EXISTS campusconnect_v2_dev`. Never drops or alters anything. |
| `database/schema/V1__initial_schema.sql` | Flyway migration: 75 tables + 1 view. |
| `database/seed/V2__reference_data.sql` | Flyway migration: idempotent reference data. |
| `database/schema/V3__student_profile_personal_information.sql` | Additive student profile fields and MySQL profile-photo storage. |
| `database/schema/V4__faculty_directory_profile_management.sql` | Additive faculty professional-experience field and MySQL profile-photo storage. |
| `database/verification/verify_schema.sql` | Read-only post-migration checks. |
| `database/verification/constraint_tests.sql` | Inserts test rows in one transaction and **rolls back**; proves constraints fire. |
| `database/documentation/*` | This document, ER diagrams, per-table reference. |

Flyway settings (the database comes from the URL, so migrations contain no `USE`/`CREATE DATABASE`):

```
flyway.url=jdbc:mysql://<host>:3306/campusconnect_v2_dev
flyway.locations=filesystem:database/schema,filesystem:database/seed
flyway.cleanDisabled=true
```

`cleanDisabled=true` stops `flyway clean` from ever dropping the schema.

## 2. Design principles

1. **One identity table, role-specific profiles.** `users` holds login data; `admin_profiles`, `faculty_profiles`, `student_profiles` use `user_id` as PK. Each profile has a *stored generated* constant `role_id` (1/2/3) in a composite FK to `users(user_id, role_id)`, so the database refuses a profile on a user of the wrong role.
2. **Lookups are tables, not ENUMs.** 25 small tables with `code` + `name`; seeded with fixed ids, new values can be added without a schema change, and FKs stop invalid values.
3. **Composite foreign keys enforce "belongs together".** Examples: a student's program must belong to the student's department; a timetable entry's faculty/section/semester must match its offering; an exam paper and its offering must share a semester; a correction request must target the requesting student's own record.
4. **Enrollment is the anchor.** `course_enrollments(offering, student)` is unique, and attendance records, assignment submissions and exam marks all carry `(offering_id, student_id)` with an FK to it. A student who is not enrolled in a subject offering cannot have attendance, a submission or marks for it.
5. **History is protected.** Academic records use `ON DELETE RESTRICT`; pure children (attachments, targets, participants, tokens) use `CASCADE`; optional "who did it" references use `SET NULL`. People are deactivated (`account_status`), not deleted.
6. **Time:** `TIMESTAMP` for created/updated (auto-maintained), `DATETIME` for business dates (due, start, expiry). Store UTC; run the app/JDBC in UTC.

## 3. Rules the database enforces (and how)

| Requirement | Mechanism |
|---|---|
| Unique email, student/faculty/admin numbers | UNIQUE keys (email is case-insensitive via collation) |
| Attendance unique per student per session | `UNIQUE (session_id, student_id)` on `attendance_records` |
| Only enrolled students get attendance/submissions/marks | Composite FK to `course_enrollments(offering_id, student_id)` |
| One submission per student per assignment | `UNIQUE (assignment_id, student_id)` |
| One mark per student per exam paper | `UNIQUE (exam_paper_id, student_id)` |
| No double-booked faculty slot | `meeting_bookings.slot_id` is the PK; a second approved meeting for the slot fails |
| One request per student per slot | `UNIQUE (slot_id, student_id)` on `meeting_requests` |
| No timetable clashes (section, faculty, room) | Three UNIQUE keys on `(semester, weekday, period, X)` |
| One current academic year / semester | Generated `current_marker` + UNIQUE |
| Messaging with any number of participants; sender must be a participant | `conversation_participants` + composite FK from `messages` |
| One direct chat per pair | `UNIQUE direct_pair_key` |
| Announcement targeting by role and department | `announcement_target_roles` / `_departments` (no rows = everyone) |
| Audit rows survive user changes | Actor snapshots + `ON DELETE SET NULL` |

## 4. Rules the application must still enforce

These cannot be expressed as MySQL constraints without triggers; implement them in the backend (inside transactions):

- **Meeting workflow:** on approval insert into `meeting_bookings`; on reject/cancel delete that row; refuse requests for inactive or past slots. Overlapping slot *ranges* for one faculty are not blocked (only identical start times are).
- **Late flag:** set `assignment_submissions.is_late` / status `LATE` by comparing `submitted_at` with `assignments.due_at`.
- **Marks <= maximum:** `marks_obtained <= assignments.max_marks` / `exam_papers.max_marks` (cross-table).
- **Curriculum fit:** an offering's subject should exist in `program_subjects` for the section's program.
- **Attendance edits:** respect `attendance_sessions.is_locked`; apply approved corrections to `attendance_records` and write an audit row.
- **Status transitions** (e.g. PENDING -> APPROVED) and `ONGOING/COMPLETED` event status updates.
- **Audit log is append-only:** grant the app user `INSERT, SELECT` (no `UPDATE/DELETE`) on `audit_logs`.
- **Messages:** `conversations.last_message_at` maintenance; set `left_at` rather than deleting participants (deleting a participant cascades to their messages by design).

## 5. Reference data

See the "Lookup tables" section of `TABLE_REFERENCE.md`. Beyond the values you listed, these were added: account status `DEACTIVATED`; internship statuses `SHORTLISTED`, `WITHDRAWN`; plus lookups for attendance-correction status, enrollment status, exam type, subject type, program level, term type, room type, notification type, priority level, resource type, opportunity type, club member role, event category, event registration status and token type.
Ids are fixed. **Do not renumber**: role ids 1/2/3 are baked into the profile tables, and a few columns default to id 1/2 (documented in column comments).

`V2` uses `INSERT ... AS new_row ON DUPLICATE KEY UPDATE` on the primary key, so re-running it never duplicates rows. (Under Flyway it runs once; the idempotence matters for manual re-application.)

Not seeded on purpose: `timetable_periods` (institution-specific) and any account, department, program or classroom.

## 6. Adding accounts later

The V2 seed intentionally creates no user accounts. Create the first administrator only through the backend's one-time interactive CLI bootstrap; do not insert an Admin account manually or pass a password as a command-line argument.

From `backend`, with `DB_URL`, `DB_USERNAME`, and `DB_PASSWORD` set for the intended database and the V1/V2/V3 schema and reference data already present, run:

```powershell
mvn "-Dspring-boot.run.main-class=com.campusconnectbootstrap.InitialAdminBootstrapApplication" "-Dspring-boot.run.arguments=--confirm-initial-admin-bootstrap" spring-boot:run
```

Run this in an interactive terminal. It prompts for the administrator name, email, administrator number, designation, and password (without echoing the password). The command refuses to proceed if an Admin already exists; the user and `admin_profiles` record are created in one transaction. It runs without starting an HTTP server and does not create default credentials.

Faculty: same `users` insert with role `FACULTY`, then `faculty_profiles (user_id, faculty_number, department_id, designation, ...)`. Students: role `STUDENT`, then `student_profiles (user_id, student_number, department_id, program_id, current_semester_no, section_id, admission_year)`. Create the prerequisites first, in this order: `departments` -> `programs` -> `academic_years` -> `semesters` -> `class_sections`. Self-registered students/faculty should arrive as `PENDING` and be approved by an admin (set status `ACTIVE`, fill `status_changed_by/at`, write an `audit_logs` row).
If a profile insert fails with a foreign-key error on `(user_id, role_id)`, the user row has the wrong role.

## 7. Known limitations / decisions for you

- **Refresh tokens / login sessions** are not modelled (you only asked for recovery + verification tokens). Add a `user_sessions` table when the auth design is chosen.
- **Section history:** `student_profiles.section_id` is only the *current* section; past sections are implied by enrollments.
- **One faculty per offering.** Co-teaching would need an `offering_faculty` table.
- **Grades:** `exam_marks.grade_letter` is free text; there is no grade-scale table.
- **Mixed-case collation:** `utf8mb4_0900_ai_ci` is accent- and case-insensitive; this is what makes emails case-insensitive unique.
