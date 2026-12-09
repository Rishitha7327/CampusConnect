# TABLE_REFERENCE

CampusConnect 2.0 - every table in `campusconnect_v2_dev` after V4. **77 tables** (25 lookup + 52 application) and 1 view. Flyway additionally creates `flyway_schema_history`.

Conventions: ids are `UNSIGNED`; PK of profile tables is `user_id`; weekday columns are ISO (1=Mon..7=Sun); "composite FK" means a multi-column foreign key used to guarantee two rows belong together.

## Application tables (51)

### Identity

| Table | Purpose | Key constraints |
|---|---|---|
| `users` | Single login identity for every person. Holds credentials hash, role, account status, personal contact details, profile picture reference, verification and login timestamps. | PK user_id; UNIQUE email (case-insensitive), UNIQUE (user_id, role_id) for profile integrity; FK role, status, status_changed_by (self). |
| `admin_profiles` | Admin-specific profile (1:1 with an ADMIN user). | PK = user_id; UNIQUE administrator_number; composite FK (user_id, role_id=1 constant) -> users. |
| `faculty_profiles` | Faculty profile: number, department, designation, qualification, cabin, visiting-hours note, professional experience, biography, and directory listing flag. | PK = user_id; UNIQUE faculty_number; composite FK to users with role 2; FK department, cabin. |
| `student_profiles` | Student profile: number, department, program, current semester number, current section, admission year. | PK = user_id; UNIQUE student_number; role-3 composite FK; (program, department) and (section, program) composite FKs keep program/section consistent. |
| `user_tokens` | Hashed one-time tokens for email verification and password reset. | UNIQUE token_hash; FK user (CASCADE), token_types; expires_at / used_at. |
| `file_assets` | Metadata for every uploaded file (bytes live on disk/object store). | UNIQUE storage_key; uploader FK SET NULL. |
| `student_profile_pictures` | One validated JPEG/PNG profile image per student, stored in MySQL. | PK user_id; FK to users with CASCADE; backend enforces a 5 MB upload limit. |
| `faculty_profile_pictures` | One validated JPEG/PNG profile image per faculty member, stored in MySQL. | PK user_id; FK to faculty_profiles with CASCADE; backend enforces a 5 MB upload limit. |

### Organisation and calendar

| Table | Purpose | Key constraints |
|---|---|---|
| `departments` | Academic departments. | UNIQUE code and name; head_faculty_id FK added at end of V1 (circular with faculty_profiles). |
| `programs` | Degree programs offered by a department. | UNIQUE code, UNIQUE (department, name), UNIQUE (program_id, department_id) used by student_profiles; CHECK duration 1-20. |
| `academic_years` | Academic years such as 2026-2027. | UNIQUE label; generated current_marker + UNIQUE => at most one current year; CHECK end > start. |
| `semesters` | Terms (ODD/EVEN/SUMMER) inside an academic year. | UNIQUE (year, term); at most one current semester; CHECK dates. |
| `classrooms` | Physical rooms. | UNIQUE (building, room_number); CHECK capacity > 0. |
| `faculty_cabins` | Cabin locations (building / floor / room); shareable by several faculty. | UNIQUE (building, floor, room_number). |
| `class_sections` | A section of a program in a semester (e.g. B.Tech CSE, semester 3, section A). | UNIQUE (program, semester, semester_no, name); extra UNIQUEs support composite FKs; advisor and default room optional. |

### Curriculum and enrollment

| Table | Purpose | Key constraints |
|---|---|---|
| `subjects` | Subject catalog (the 'courses' a department owns). | UNIQUE code; FK department, subject_type; CHECK credits >= 0. |
| `program_subjects` | Many-to-many: which subjects belong to which program, and in which semester number. | PK (program, subject). |
| `course_offerings` | A subject taught to one section in one semester by one faculty member. | UNIQUE (subject, semester, section); composite FK (section, semester) -> class_sections; several UNIQUE keys feed composite FKs elsewhere. |
| `course_enrollments` | A student's enrollment in an offering; the anchor that attendance, submissions and marks must match. | UNIQUE (offering, student); FK offering, student, enrollment_status. |

### Timetable, visiting hours, availability, meetings

| Table | Purpose | Key constraints |
|---|---|---|
| `timetable_periods` | Named daily periods with start/end time (defined by the institution). | UNIQUE period_number and start_time; CHECK end > start. |
| `timetable_entries` | Weekly schedule: offering + weekday + period + classroom. | Composite FK -> course_offerings keeps semester/section/faculty consistent; UNIQUE per (semester, weekday, period) for section, faculty and classroom = no clashes. |
| `faculty_visiting_hours` | Recurring weekly drop-in hours at the cabin. | UNIQUE (faculty, weekday, start); CHECK weekday 1-7, end > start. |
| `faculty_availability_slots` | Concrete dated, bookable meeting slots. | UNIQUE (faculty, date, start); UNIQUE (slot, faculty) for composite FK. |
| `meeting_requests` | A student's request for a slot, with purpose and status. | UNIQUE (slot, student); composite FK (slot, faculty) -> slots; UNIQUE (meeting, slot). |
| `meeting_bookings` | Double-booking guard: exists only while a meeting holds a slot. | PK slot_id => one holder per slot; UNIQUE meeting_id; composite FK (meeting, slot) -> meeting_requests. |

### Attendance

| Table | Purpose | Key constraints |
|---|---|---|
| `attendance_sessions` | One taught class meeting for an offering on a date/time. | UNIQUE (offering, date, start_time); optional link to timetable entry; is_locked flag. |
| `attendance_records` | One student's status in one session. | UNIQUE (session, student); composite FKs: (session, offering) -> sessions and (offering, student) -> enrollments => only enrolled students. |
| `attendance_correction_requests` | Student request to change a recorded status, with review trail. | Composite FK (record, student) -> records (cannot target another student's record); CHECK original <> requested. |

### Assignments

| Table | Purpose | Key constraints |
|---|---|---|
| `assignments` | Assignment published for an offering. | UNIQUE (assignment, offering); CHECK max_marks > 0; status DRAFT/PUBLISHED/CLOSED. |
| `assignment_attachments` | Files attached by faculty to an assignment. | PK (assignment, file). |
| `assignment_submissions` | A student's submission, late flag, marks and feedback. | UNIQUE (assignment, student); composite FKs to assignments (offering match) and enrollments (student is enrolled). |
| `submission_files` | Files in a submission. | PK (submission, file). |

### Examinations

| Table | Purpose | Key constraints |
|---|---|---|
| `exams` | An exam event in a semester (mid-term, final...). results_published_at controls student visibility. | UNIQUE (semester, name); CHECK end >= start. |
| `exam_papers` | The paper for one offering inside an exam (date, room, max/passing marks). | UNIQUE (exam, offering); composite FKs force exam and offering to share the same semester. |
| `exam_marks` | A student's mark for a paper. | UNIQUE (paper, student); composite FKs to papers and enrollments; CHECK absent => no marks. |

### Messaging and notifications

| Table | Purpose | Key constraints |
|---|---|---|
| `conversations` | A direct or group conversation. | direct_pair_key UNIQUE => one direct chat per pair; CHECK group/direct consistency. |
| `conversation_participants` | Members of a conversation (any number). | PK (conversation, user); left_at instead of deleting. |
| `messages` | Messages in a conversation. | Composite FK (conversation, sender) -> participants => sender must be a participant. |
| `message_attachments` | Files on messages. | PK (message, file). |
| `notifications` | Per-user notifications with type, read status and optional deep-link reference. | Index (recipient, status, created_at); FK recipient CASCADE. |

### Announcements, materials

| Table | Purpose | Key constraints |
|---|---|---|
| `announcements` | Announcements with priority, status, schedule and expiry. | CHECK expires_at > publish_at. |
| `announcement_target_roles` | Role targeting (none = all roles). | PK (announcement, role). |
| `announcement_target_departments` | Department targeting (none = all departments). | PK (announcement, department). |
| `announcement_attachments` | Files on announcements. | PK (announcement, file). |
| `study_materials` | Study resources for a subject, optionally for one offering; a file or an external URL. | CHECK file or URL present; composite FK (offering, subject) prevents mismatches. |

### Clubs, events, opportunities, audit

| Table | Purpose | Key constraints |
|---|---|---|
| `clubs` | Student clubs with optional department and faculty coordinator. | UNIQUE name. |
| `club_memberships` | Many-to-many users <-> clubs with a club role. | PK (club, user). |
| `events` | Events (optionally owned by a club/department). | CHECK end > start; index (status, start_at). |
| `event_registrations` | Many-to-many users <-> events with registration status. | PK (event, user). |
| `opportunities` | Internship / job / research postings. | FK type, poster, optional department; CHECK stipend >= 0. |
| `internship_applications` | A student's application to an opportunity (covers every opportunity type). | UNIQUE (opportunity, student); resume FK to file_assets. |
| `audit_logs` | Append-only history of actions including admin actions; stores actor snapshots and old/new JSON. | actor FK SET NULL (rows survive user removal); indexes by actor, entity, action, time. |

## Lookup tables (25)

All share one shape: `<name>_id` (TINYINT, auto-increment), `code` (UNIQUE), `name`, `description`, `sort_order`, `is_active`, timestamps. Values are inserted by `V2__reference_data.sql` with fixed ids (id=code shown below). Other tables reference them by foreign key, so a typo'd status cannot be stored.

| Table | Seeded values |
|---|---|
| `roles` | 1=ADMIN, 2=FACULTY, 3=STUDENT |
| `account_statuses` | 1=PENDING, 2=ACTIVE, 3=REJECTED, 4=SUSPENDED, 5=DEACTIVATED |
| `attendance_statuses` | 1=PRESENT, 2=ABSENT, 3=LATE, 4=EXCUSED |
| `correction_request_statuses` | 1=PENDING, 2=APPROVED, 3=REJECTED, 4=CANCELLED |
| `meeting_statuses` | 1=PENDING, 2=APPROVED, 3=REJECTED, 4=CANCELLED, 5=COMPLETED |
| `assignment_statuses` | 1=DRAFT, 2=PUBLISHED, 3=CLOSED |
| `submission_statuses` | 1=SUBMITTED, 2=LATE, 3=EVALUATED |
| `notification_statuses` | 1=UNREAD, 2=READ |
| `announcement_statuses` | 1=DRAFT, 2=PUBLISHED, 3=ARCHIVED |
| `internship_application_statuses` | 1=APPLIED, 2=UNDER_REVIEW, 3=SHORTLISTED, 4=SELECTED, 5=REJECTED, 6=WITHDRAWN |
| `event_statuses` | 1=UPCOMING, 2=ONGOING, 3=COMPLETED, 4=CANCELLED |
| `enrollment_statuses` | 1=ENROLLED, 2=DROPPED, 3=WITHDRAWN, 4=COMPLETED |
| `exam_types` | 1=QUIZ, 2=INTERNAL, 3=MIDTERM, 4=PRACTICAL, 5=FINAL, 6=SUPPLEMENTARY |
| `subject_types` | 1=THEORY, 2=LAB, 3=THEORY_LAB, 4=ELECTIVE, 5=PROJECT, 6=SEMINAR |
| `program_levels` | 1=DIPLOMA, 2=UNDERGRADUATE, 3=POSTGRADUATE, 4=DOCTORAL |
| `term_types` | 1=ODD, 2=EVEN, 3=SUMMER |
| `room_types` | 1=LECTURE_HALL, 2=TUTORIAL_ROOM, 3=LAB, 4=SEMINAR_HALL, 5=AUDITORIUM, 6=OTHER |
| `notification_types` | 1=ANNOUNCEMENT, 2=ASSIGNMENT, 3=SUBMISSION, 4=EXAM, 5=ATTENDANCE, 6=MEETING, 7=MESSAGE, 8=EVENT, 9=INTERNSHIP, 10=ACCOUNT, 11=SYSTEM |
| `priority_levels` | 1=LOW, 2=NORMAL, 3=HIGH, 4=URGENT |
| `resource_types` | 1=DOCUMENT, 2=PRESENTATION, 3=NOTES, 4=QUESTION_PAPER, 5=VIDEO, 6=LINK, 7=OTHER |
| `opportunity_types` | 1=INTERNSHIP, 2=JOB, 3=RESEARCH, 4=FELLOWSHIP, 5=TRAINING |
| `club_member_roles` | 1=MEMBER, 2=COORDINATOR, 3=SECRETARY, 4=VICE_PRESIDENT, 5=PRESIDENT |
| `event_categories` | 1=ACADEMIC, 2=WORKSHOP, 3=SEMINAR, 4=TECHNICAL, 5=CULTURAL, 6=SPORTS, 7=SOCIAL, 8=OTHER |
| `event_registration_statuses` | 1=REGISTERED, 2=WAITLISTED, 3=CANCELLED, 4=ATTENDED, 5=NO_SHOW |
| `token_types` | 1=EMAIL_VERIFICATION, 2=PASSWORD_RESET |


## View

| View | Purpose |
|---|---|
| `v_faculty_directory` | Faculty directory: only ACTIVE users with `is_listed_in_directory = 1`; joins user, department and cabin. |
