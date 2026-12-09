-- ============================================================================
-- CampusConnect 2.0 - V2: Reference data (idempotent)
-- Safe to re-run: every insert uses ON DUPLICATE KEY UPDATE on the primary key,
-- so re-applying updates labels in place and never duplicates rows.
-- Ids are FIXED on purpose (role ids 1/2/3 are also used by the profile tables'
-- generated role_id columns in V1). Do not renumber. Add new values at the end.
-- No users, passwords or accounts are created here.
-- ============================================================================

-- roles
INSERT INTO roles (role_id, code, name, description, sort_order) VALUES
  (1, 'ADMIN', 'Administrator', 'Full administrative access', 10),
  (2, 'FACULTY', 'Faculty', 'Teaching staff', 20),
  (3, 'STUDENT', 'Student', 'Enrolled student', 30)
AS new_row
ON DUPLICATE KEY UPDATE
  code = new_row.code, name = new_row.name, description = new_row.description,
  sort_order = new_row.sort_order;

-- account_statuses
INSERT INTO account_statuses (account_status_id, code, name, description, sort_order) VALUES
  (1, 'PENDING', 'Pending', 'Registered, awaiting admin approval', 10),
  (2, 'ACTIVE', 'Active', 'Approved and allowed to sign in', 20),
  (3, 'REJECTED', 'Rejected', 'Registration rejected by an admin', 30),
  (4, 'SUSPENDED', 'Suspended', 'Temporarily blocked by an admin', 40),
  (5, 'DEACTIVATED', 'Deactivated', 'Permanently closed (graduated, left institution)', 50)
AS new_row
ON DUPLICATE KEY UPDATE
  code = new_row.code, name = new_row.name, description = new_row.description,
  sort_order = new_row.sort_order;

-- attendance_statuses
INSERT INTO attendance_statuses (attendance_status_id, code, name, description, sort_order) VALUES
  (1, 'PRESENT', 'Present', NULL, 10),
  (2, 'ABSENT', 'Absent', NULL, 20),
  (3, 'LATE', 'Late', NULL, 30),
  (4, 'EXCUSED', 'Excused', 'Absent with approved excuse', 40)
AS new_row
ON DUPLICATE KEY UPDATE
  code = new_row.code, name = new_row.name, description = new_row.description,
  sort_order = new_row.sort_order;

-- correction_request_statuses
INSERT INTO correction_request_statuses (correction_request_status_id, code, name, description, sort_order) VALUES
  (1, 'PENDING', 'Pending', NULL, 10),
  (2, 'APPROVED', 'Approved', NULL, 20),
  (3, 'REJECTED', 'Rejected', NULL, 30),
  (4, 'CANCELLED', 'Cancelled', 'Withdrawn by the student', 40)
AS new_row
ON DUPLICATE KEY UPDATE
  code = new_row.code, name = new_row.name, description = new_row.description,
  sort_order = new_row.sort_order;

-- meeting_statuses
INSERT INTO meeting_statuses (meeting_status_id, code, name, description, sort_order) VALUES
  (1, 'PENDING', 'Pending', NULL, 10),
  (2, 'APPROVED', 'Approved', NULL, 20),
  (3, 'REJECTED', 'Rejected', NULL, 30),
  (4, 'CANCELLED', 'Cancelled', NULL, 40),
  (5, 'COMPLETED', 'Completed', NULL, 50)
AS new_row
ON DUPLICATE KEY UPDATE
  code = new_row.code, name = new_row.name, description = new_row.description,
  sort_order = new_row.sort_order;

-- assignment_statuses
INSERT INTO assignment_statuses (assignment_status_id, code, name, description, sort_order) VALUES
  (1, 'DRAFT', 'Draft', 'Not visible to students', 10),
  (2, 'PUBLISHED', 'Published', 'Visible and open for submission', 20),
  (3, 'CLOSED', 'Closed', 'No further submissions', 30)
AS new_row
ON DUPLICATE KEY UPDATE
  code = new_row.code, name = new_row.name, description = new_row.description,
  sort_order = new_row.sort_order;

-- submission_statuses
INSERT INTO submission_statuses (submission_status_id, code, name, description, sort_order) VALUES
  (1, 'SUBMITTED', 'Submitted', NULL, 10),
  (2, 'LATE', 'Late', 'Submitted after the due date', 20),
  (3, 'EVALUATED', 'Evaluated', 'Marks and feedback recorded', 30)
AS new_row
ON DUPLICATE KEY UPDATE
  code = new_row.code, name = new_row.name, description = new_row.description,
  sort_order = new_row.sort_order;

-- notification_statuses
INSERT INTO notification_statuses (notification_status_id, code, name, description, sort_order) VALUES
  (1, 'UNREAD', 'Unread', NULL, 10),
  (2, 'READ', 'Read', NULL, 20)
AS new_row
ON DUPLICATE KEY UPDATE
  code = new_row.code, name = new_row.name, description = new_row.description,
  sort_order = new_row.sort_order;

-- announcement_statuses
INSERT INTO announcement_statuses (announcement_status_id, code, name, description, sort_order) VALUES
  (1, 'DRAFT', 'Draft', NULL, 10),
  (2, 'PUBLISHED', 'Published', NULL, 20),
  (3, 'ARCHIVED', 'Archived', NULL, 30)
AS new_row
ON DUPLICATE KEY UPDATE
  code = new_row.code, name = new_row.name, description = new_row.description,
  sort_order = new_row.sort_order;

-- internship_application_statuses
INSERT INTO internship_application_statuses (internship_application_status_id, code, name, description, sort_order) VALUES
  (1, 'APPLIED', 'Applied', NULL, 10),
  (2, 'UNDER_REVIEW', 'Under review', NULL, 20),
  (3, 'SHORTLISTED', 'Shortlisted', NULL, 30),
  (4, 'SELECTED', 'Selected', NULL, 40),
  (5, 'REJECTED', 'Rejected', NULL, 50),
  (6, 'WITHDRAWN', 'Withdrawn', 'Withdrawn by the student', 60)
AS new_row
ON DUPLICATE KEY UPDATE
  code = new_row.code, name = new_row.name, description = new_row.description,
  sort_order = new_row.sort_order;

-- event_statuses
INSERT INTO event_statuses (event_status_id, code, name, description, sort_order) VALUES
  (1, 'UPCOMING', 'Upcoming', NULL, 10),
  (2, 'ONGOING', 'Ongoing', NULL, 20),
  (3, 'COMPLETED', 'Completed', NULL, 30),
  (4, 'CANCELLED', 'Cancelled', NULL, 40)
AS new_row
ON DUPLICATE KEY UPDATE
  code = new_row.code, name = new_row.name, description = new_row.description,
  sort_order = new_row.sort_order;

-- enrollment_statuses
INSERT INTO enrollment_statuses (enrollment_status_id, code, name, description, sort_order) VALUES
  (1, 'ENROLLED', 'Enrolled', NULL, 10),
  (2, 'DROPPED', 'Dropped', 'Dropped within the add/drop window', 20),
  (3, 'WITHDRAWN', 'Withdrawn', 'Withdrawn after the add/drop window', 30),
  (4, 'COMPLETED', 'Completed', NULL, 40)
AS new_row
ON DUPLICATE KEY UPDATE
  code = new_row.code, name = new_row.name, description = new_row.description,
  sort_order = new_row.sort_order;

-- exam_types
INSERT INTO exam_types (exam_type_id, code, name, description, sort_order) VALUES
  (1, 'QUIZ', 'Quiz', NULL, 10),
  (2, 'INTERNAL', 'Internal assessment', NULL, 20),
  (3, 'MIDTERM', 'Mid-term', NULL, 30),
  (4, 'PRACTICAL', 'Practical', NULL, 40),
  (5, 'FINAL', 'Final / end-semester', NULL, 50),
  (6, 'SUPPLEMENTARY', 'Supplementary', NULL, 60)
AS new_row
ON DUPLICATE KEY UPDATE
  code = new_row.code, name = new_row.name, description = new_row.description,
  sort_order = new_row.sort_order;

-- subject_types
INSERT INTO subject_types (subject_type_id, code, name, description, sort_order) VALUES
  (1, 'THEORY', 'Theory', NULL, 10),
  (2, 'LAB', 'Laboratory', NULL, 20),
  (3, 'THEORY_LAB', 'Theory + Lab', NULL, 30),
  (4, 'ELECTIVE', 'Elective', NULL, 40),
  (5, 'PROJECT', 'Project', NULL, 50),
  (6, 'SEMINAR', 'Seminar', NULL, 60)
AS new_row
ON DUPLICATE KEY UPDATE
  code = new_row.code, name = new_row.name, description = new_row.description,
  sort_order = new_row.sort_order;

-- program_levels
INSERT INTO program_levels (program_level_id, code, name, description, sort_order) VALUES
  (1, 'DIPLOMA', 'Diploma', NULL, 10),
  (2, 'UNDERGRADUATE', 'Undergraduate', NULL, 20),
  (3, 'POSTGRADUATE', 'Postgraduate', NULL, 30),
  (4, 'DOCTORAL', 'Doctoral', NULL, 40)
AS new_row
ON DUPLICATE KEY UPDATE
  code = new_row.code, name = new_row.name, description = new_row.description,
  sort_order = new_row.sort_order;

-- term_types
INSERT INTO term_types (term_type_id, code, name, description, sort_order) VALUES
  (1, 'ODD', 'Odd semester', NULL, 10),
  (2, 'EVEN', 'Even semester', NULL, 20),
  (3, 'SUMMER', 'Summer term', NULL, 30)
AS new_row
ON DUPLICATE KEY UPDATE
  code = new_row.code, name = new_row.name, description = new_row.description,
  sort_order = new_row.sort_order;

-- room_types
INSERT INTO room_types (room_type_id, code, name, description, sort_order) VALUES
  (1, 'LECTURE_HALL', 'Lecture hall', NULL, 10),
  (2, 'TUTORIAL_ROOM', 'Tutorial room', NULL, 20),
  (3, 'LAB', 'Laboratory', NULL, 30),
  (4, 'SEMINAR_HALL', 'Seminar hall', NULL, 40),
  (5, 'AUDITORIUM', 'Auditorium', NULL, 50),
  (6, 'OTHER', 'Other', NULL, 60)
AS new_row
ON DUPLICATE KEY UPDATE
  code = new_row.code, name = new_row.name, description = new_row.description,
  sort_order = new_row.sort_order;

-- notification_types
INSERT INTO notification_types (notification_type_id, code, name, description, sort_order) VALUES
  (1, 'ANNOUNCEMENT', 'Announcement', NULL, 10),
  (2, 'ASSIGNMENT', 'Assignment', NULL, 20),
  (3, 'SUBMISSION', 'Submission', NULL, 30),
  (4, 'EXAM', 'Examination', NULL, 40),
  (5, 'ATTENDANCE', 'Attendance', NULL, 50),
  (6, 'MEETING', 'Meeting', NULL, 60),
  (7, 'MESSAGE', 'Message', NULL, 70),
  (8, 'EVENT', 'Event', NULL, 80),
  (9, 'INTERNSHIP', 'Internship / opportunity', NULL, 90),
  (10, 'ACCOUNT', 'Account', NULL, 100),
  (11, 'SYSTEM', 'System', NULL, 110)
AS new_row
ON DUPLICATE KEY UPDATE
  code = new_row.code, name = new_row.name, description = new_row.description,
  sort_order = new_row.sort_order;

-- priority_levels
INSERT INTO priority_levels (priority_level_id, code, name, description, sort_order) VALUES
  (1, 'LOW', 'Low', NULL, 10),
  (2, 'NORMAL', 'Normal', NULL, 20),
  (3, 'HIGH', 'High', NULL, 30),
  (4, 'URGENT', 'Urgent', NULL, 40)
AS new_row
ON DUPLICATE KEY UPDATE
  code = new_row.code, name = new_row.name, description = new_row.description,
  sort_order = new_row.sort_order;

-- resource_types
INSERT INTO resource_types (resource_type_id, code, name, description, sort_order) VALUES
  (1, 'DOCUMENT', 'Document', NULL, 10),
  (2, 'PRESENTATION', 'Presentation', NULL, 20),
  (3, 'NOTES', 'Notes', NULL, 30),
  (4, 'QUESTION_PAPER', 'Question paper', NULL, 40),
  (5, 'VIDEO', 'Video', NULL, 50),
  (6, 'LINK', 'External link', NULL, 60),
  (7, 'OTHER', 'Other', NULL, 70)
AS new_row
ON DUPLICATE KEY UPDATE
  code = new_row.code, name = new_row.name, description = new_row.description,
  sort_order = new_row.sort_order;

-- opportunity_types
INSERT INTO opportunity_types (opportunity_type_id, code, name, description, sort_order) VALUES
  (1, 'INTERNSHIP', 'Internship', NULL, 10),
  (2, 'JOB', 'Job', NULL, 20),
  (3, 'RESEARCH', 'Research position', NULL, 30),
  (4, 'FELLOWSHIP', 'Fellowship', NULL, 40),
  (5, 'TRAINING', 'Training', NULL, 50)
AS new_row
ON DUPLICATE KEY UPDATE
  code = new_row.code, name = new_row.name, description = new_row.description,
  sort_order = new_row.sort_order;

-- club_member_roles
INSERT INTO club_member_roles (club_member_role_id, code, name, description, sort_order) VALUES
  (1, 'MEMBER', 'Member', NULL, 10),
  (2, 'COORDINATOR', 'Coordinator', NULL, 20),
  (3, 'SECRETARY', 'Secretary', NULL, 30),
  (4, 'VICE_PRESIDENT', 'Vice president', NULL, 40),
  (5, 'PRESIDENT', 'President', NULL, 50)
AS new_row
ON DUPLICATE KEY UPDATE
  code = new_row.code, name = new_row.name, description = new_row.description,
  sort_order = new_row.sort_order;

-- event_categories
INSERT INTO event_categories (event_category_id, code, name, description, sort_order) VALUES
  (1, 'ACADEMIC', 'Academic', NULL, 10),
  (2, 'WORKSHOP', 'Workshop', NULL, 20),
  (3, 'SEMINAR', 'Seminar', NULL, 30),
  (4, 'TECHNICAL', 'Technical', NULL, 40),
  (5, 'CULTURAL', 'Cultural', NULL, 50),
  (6, 'SPORTS', 'Sports', NULL, 60),
  (7, 'SOCIAL', 'Social', NULL, 70),
  (8, 'OTHER', 'Other', NULL, 80)
AS new_row
ON DUPLICATE KEY UPDATE
  code = new_row.code, name = new_row.name, description = new_row.description,
  sort_order = new_row.sort_order;

-- event_registration_statuses
INSERT INTO event_registration_statuses (event_registration_status_id, code, name, description, sort_order) VALUES
  (1, 'REGISTERED', 'Registered', NULL, 10),
  (2, 'WAITLISTED', 'Waitlisted', NULL, 20),
  (3, 'CANCELLED', 'Cancelled', NULL, 30),
  (4, 'ATTENDED', 'Attended', NULL, 40),
  (5, 'NO_SHOW', 'No show', NULL, 50)
AS new_row
ON DUPLICATE KEY UPDATE
  code = new_row.code, name = new_row.name, description = new_row.description,
  sort_order = new_row.sort_order;

-- token_types
INSERT INTO token_types (token_type_id, code, name, description, sort_order) VALUES
  (1, 'EMAIL_VERIFICATION', 'Email verification', NULL, 10),
  (2, 'PASSWORD_RESET', 'Password reset', NULL, 20)
AS new_row
ON DUPLICATE KEY UPDATE
  code = new_row.code, name = new_row.name, description = new_row.description,
  sort_order = new_row.sort_order;
