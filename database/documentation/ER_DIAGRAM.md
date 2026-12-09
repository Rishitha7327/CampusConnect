# ER_DIAGRAM

Mermaid diagrams (render in GitHub, VS Code with a Mermaid extension, or mermaid.live). The 25 lookup tables are omitted from the diagrams to keep them readable; every `*_status_id`, `*_type_id`, `priority_level_id`, etc. column is a foreign key to its lookup table (see TABLE_REFERENCE.md).

## 1. Identity, organisation and curriculum

```mermaid
erDiagram
  roles ||--o{ users : "role_id"
  users ||--o| admin_profiles : "1:1 (role 1)"
  users ||--o| faculty_profiles : "1:1 (role 2)"
  faculty_profiles ||--o| faculty_profile_pictures : "1:1"
  users ||--o| student_profiles : "1:1 (role 3)"
  users ||--o| student_profile_pictures : "1:1"
  users ||--o{ user_tokens : "verify / reset"
  users ||--o{ file_assets : "uploads"
  departments ||--o{ programs : has
  departments ||--o{ faculty_profiles : employs
  departments ||--o{ student_profiles : enrolls
  departments ||--o{ subjects : owns
  departments |o--o| faculty_profiles : "head_faculty_id"
  faculty_cabins ||--o{ faculty_profiles : "cabin_id"
  programs ||--o{ student_profiles : "program_id"
  programs ||--o{ class_sections : has
  programs ||--o{ program_subjects : curriculum
  subjects ||--o{ program_subjects : in
  academic_years ||--o{ semesters : has
  semesters ||--o{ class_sections : in
  class_sections |o--o{ student_profiles : "current section"
  faculty_profiles |o--o{ class_sections : advises
  classrooms |o--o{ class_sections : "default room"
  subjects ||--o{ course_offerings : taught_as
  semesters ||--o{ course_offerings : in
  class_sections ||--o{ course_offerings : for
  faculty_profiles ||--o{ course_offerings : teaches
  course_offerings ||--o{ course_enrollments : has
  student_profiles ||--o{ course_enrollments : takes
```

## 2. Timetable, attendance and meetings

```mermaid
erDiagram
  course_offerings ||--o{ timetable_entries : scheduled
  timetable_periods ||--o{ timetable_entries : period
  classrooms ||--o{ timetable_entries : room
  course_offerings ||--o{ attendance_sessions : held
  timetable_entries |o--o{ attendance_sessions : "from entry"
  faculty_profiles ||--o{ attendance_sessions : marks
  attendance_sessions ||--o{ attendance_records : contains
  course_enrollments ||--o{ attendance_records : "offering+student"
  attendance_records ||--o{ attendance_correction_requests : "record+student"
  faculty_profiles ||--o{ faculty_visiting_hours : "weekly hours"
  faculty_profiles ||--o{ faculty_availability_slots : offers
  faculty_availability_slots ||--o{ meeting_requests : requested
  student_profiles ||--o{ meeting_requests : makes
  faculty_availability_slots ||--o| meeting_bookings : "held by (PK slot_id)"
  meeting_requests ||--o| meeting_bookings : "approved as"
```

## 3. Assignments and examinations

```mermaid
erDiagram
  course_offerings ||--o{ assignments : has
  faculty_profiles ||--o{ assignments : creates
  assignments ||--o{ assignment_attachments : has
  file_assets ||--o{ assignment_attachments : file
  assignments ||--o{ assignment_submissions : receives
  course_enrollments ||--o{ assignment_submissions : "offering+student"
  assignment_submissions ||--o{ submission_files : has
  file_assets ||--o{ submission_files : file
  semesters ||--o{ exams : has
  exams ||--o{ exam_papers : "exam+semester"
  course_offerings ||--o{ exam_papers : "offering+semester"
  exam_papers ||--o{ exam_marks : "paper+offering"
  course_enrollments ||--o{ exam_marks : "offering+student"
  classrooms |o--o{ exam_papers : venue
```

## 4. Communication, content, community

```mermaid
erDiagram
  conversations ||--o{ conversation_participants : has
  users ||--o{ conversation_participants : joins
  conversation_participants ||--o{ messages : "conversation+sender"
  messages ||--o{ message_attachments : has
  users ||--o{ notifications : receives
  users ||--o{ announcements : authors
  announcements ||--o{ announcement_target_roles : "targets"
  roles ||--o{ announcement_target_roles : role
  announcements ||--o{ announcement_target_departments : "targets"
  departments ||--o{ announcement_target_departments : dept
  announcements ||--o{ announcement_attachments : has
  subjects ||--o{ study_materials : "about"
  course_offerings |o--o{ study_materials : "optional offering"
  file_assets |o--o{ study_materials : file
  clubs ||--o{ club_memberships : has
  users ||--o{ club_memberships : joins
  clubs |o--o{ events : hosts
  users ||--o{ events : organizes
  events ||--o{ event_registrations : has
  users ||--o{ event_registrations : registers
  users ||--o{ opportunities : posts
  opportunities ||--o{ internship_applications : receives
  student_profiles ||--o{ internship_applications : submits
  file_assets |o--o{ internship_applications : resume
  users |o--o{ audit_logs : "actor (SET NULL)"
```

## Cardinality notes

- User -> profile is 1:1 and exclusive per role (a composite FK to `users(user_id, role_id)` rejects a faculty profile on a student user).
- Student <-> offering is many-to-many through `course_enrollments`; attendance, submissions and marks all reference that pair.
- Users <-> conversations, clubs and events are many-to-many through join tables.
- Announcements <-> roles and departments are many-to-many (no rows = unrestricted).
