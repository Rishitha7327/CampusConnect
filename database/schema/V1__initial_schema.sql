-- ============================================================================
-- CampusConnect 2.0 - V1: Initial schema (Flyway-compatible, MySQL 8, InnoDB, utf8mb4)
-- Target database: campusconnect_v2_dev (selected by the connection / Flyway URL,
-- so this file contains no CREATE DATABASE, USE, DROP or destructive statements).
-- Conventions: ids are UNSIGNED; ISO weekdays 1=Mon..7=Sun; timestamps stored in UTC.
-- ============================================================================

-- ============================================================================
-- SECTION 1: REFERENCE (LOOKUP) TABLES
-- Same shape for all: surrogate id, unique code, display name, ordering, active flag.
-- Rows are inserted by V2__reference_data.sql with fixed ids.
-- ============================================================================

CREATE TABLE roles (
  role_id TINYINT UNSIGNED NOT NULL AUTO_INCREMENT,
  code VARCHAR(40) NOT NULL,
  name VARCHAR(100) NOT NULL,
  description VARCHAR(255) NULL,
  sort_order SMALLINT UNSIGNED NOT NULL DEFAULT 0,
  is_active TINYINT(1) NOT NULL DEFAULT 1,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (role_id),
  UNIQUE KEY uq_roles_code (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE account_statuses (
  account_status_id TINYINT UNSIGNED NOT NULL AUTO_INCREMENT,
  code VARCHAR(40) NOT NULL,
  name VARCHAR(100) NOT NULL,
  description VARCHAR(255) NULL,
  sort_order SMALLINT UNSIGNED NOT NULL DEFAULT 0,
  is_active TINYINT(1) NOT NULL DEFAULT 1,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (account_status_id),
  UNIQUE KEY uq_account_statuses_code (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE attendance_statuses (
  attendance_status_id TINYINT UNSIGNED NOT NULL AUTO_INCREMENT,
  code VARCHAR(40) NOT NULL,
  name VARCHAR(100) NOT NULL,
  description VARCHAR(255) NULL,
  sort_order SMALLINT UNSIGNED NOT NULL DEFAULT 0,
  is_active TINYINT(1) NOT NULL DEFAULT 1,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (attendance_status_id),
  UNIQUE KEY uq_attendance_statuses_code (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE correction_request_statuses (
  correction_request_status_id TINYINT UNSIGNED NOT NULL AUTO_INCREMENT,
  code VARCHAR(40) NOT NULL,
  name VARCHAR(100) NOT NULL,
  description VARCHAR(255) NULL,
  sort_order SMALLINT UNSIGNED NOT NULL DEFAULT 0,
  is_active TINYINT(1) NOT NULL DEFAULT 1,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (correction_request_status_id),
  UNIQUE KEY uq_correction_request_statuses_code (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE meeting_statuses (
  meeting_status_id TINYINT UNSIGNED NOT NULL AUTO_INCREMENT,
  code VARCHAR(40) NOT NULL,
  name VARCHAR(100) NOT NULL,
  description VARCHAR(255) NULL,
  sort_order SMALLINT UNSIGNED NOT NULL DEFAULT 0,
  is_active TINYINT(1) NOT NULL DEFAULT 1,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (meeting_status_id),
  UNIQUE KEY uq_meeting_statuses_code (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE assignment_statuses (
  assignment_status_id TINYINT UNSIGNED NOT NULL AUTO_INCREMENT,
  code VARCHAR(40) NOT NULL,
  name VARCHAR(100) NOT NULL,
  description VARCHAR(255) NULL,
  sort_order SMALLINT UNSIGNED NOT NULL DEFAULT 0,
  is_active TINYINT(1) NOT NULL DEFAULT 1,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (assignment_status_id),
  UNIQUE KEY uq_assignment_statuses_code (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE submission_statuses (
  submission_status_id TINYINT UNSIGNED NOT NULL AUTO_INCREMENT,
  code VARCHAR(40) NOT NULL,
  name VARCHAR(100) NOT NULL,
  description VARCHAR(255) NULL,
  sort_order SMALLINT UNSIGNED NOT NULL DEFAULT 0,
  is_active TINYINT(1) NOT NULL DEFAULT 1,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (submission_status_id),
  UNIQUE KEY uq_submission_statuses_code (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE notification_statuses (
  notification_status_id TINYINT UNSIGNED NOT NULL AUTO_INCREMENT,
  code VARCHAR(40) NOT NULL,
  name VARCHAR(100) NOT NULL,
  description VARCHAR(255) NULL,
  sort_order SMALLINT UNSIGNED NOT NULL DEFAULT 0,
  is_active TINYINT(1) NOT NULL DEFAULT 1,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (notification_status_id),
  UNIQUE KEY uq_notification_statuses_code (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE announcement_statuses (
  announcement_status_id TINYINT UNSIGNED NOT NULL AUTO_INCREMENT,
  code VARCHAR(40) NOT NULL,
  name VARCHAR(100) NOT NULL,
  description VARCHAR(255) NULL,
  sort_order SMALLINT UNSIGNED NOT NULL DEFAULT 0,
  is_active TINYINT(1) NOT NULL DEFAULT 1,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (announcement_status_id),
  UNIQUE KEY uq_announcement_statuses_code (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE internship_application_statuses (
  internship_application_status_id TINYINT UNSIGNED NOT NULL AUTO_INCREMENT,
  code VARCHAR(40) NOT NULL,
  name VARCHAR(100) NOT NULL,
  description VARCHAR(255) NULL,
  sort_order SMALLINT UNSIGNED NOT NULL DEFAULT 0,
  is_active TINYINT(1) NOT NULL DEFAULT 1,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (internship_application_status_id),
  UNIQUE KEY uq_internship_application_statuses_code (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE event_statuses (
  event_status_id TINYINT UNSIGNED NOT NULL AUTO_INCREMENT,
  code VARCHAR(40) NOT NULL,
  name VARCHAR(100) NOT NULL,
  description VARCHAR(255) NULL,
  sort_order SMALLINT UNSIGNED NOT NULL DEFAULT 0,
  is_active TINYINT(1) NOT NULL DEFAULT 1,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (event_status_id),
  UNIQUE KEY uq_event_statuses_code (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE enrollment_statuses (
  enrollment_status_id TINYINT UNSIGNED NOT NULL AUTO_INCREMENT,
  code VARCHAR(40) NOT NULL,
  name VARCHAR(100) NOT NULL,
  description VARCHAR(255) NULL,
  sort_order SMALLINT UNSIGNED NOT NULL DEFAULT 0,
  is_active TINYINT(1) NOT NULL DEFAULT 1,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (enrollment_status_id),
  UNIQUE KEY uq_enrollment_statuses_code (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE exam_types (
  exam_type_id TINYINT UNSIGNED NOT NULL AUTO_INCREMENT,
  code VARCHAR(40) NOT NULL,
  name VARCHAR(100) NOT NULL,
  description VARCHAR(255) NULL,
  sort_order SMALLINT UNSIGNED NOT NULL DEFAULT 0,
  is_active TINYINT(1) NOT NULL DEFAULT 1,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (exam_type_id),
  UNIQUE KEY uq_exam_types_code (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE subject_types (
  subject_type_id TINYINT UNSIGNED NOT NULL AUTO_INCREMENT,
  code VARCHAR(40) NOT NULL,
  name VARCHAR(100) NOT NULL,
  description VARCHAR(255) NULL,
  sort_order SMALLINT UNSIGNED NOT NULL DEFAULT 0,
  is_active TINYINT(1) NOT NULL DEFAULT 1,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (subject_type_id),
  UNIQUE KEY uq_subject_types_code (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE program_levels (
  program_level_id TINYINT UNSIGNED NOT NULL AUTO_INCREMENT,
  code VARCHAR(40) NOT NULL,
  name VARCHAR(100) NOT NULL,
  description VARCHAR(255) NULL,
  sort_order SMALLINT UNSIGNED NOT NULL DEFAULT 0,
  is_active TINYINT(1) NOT NULL DEFAULT 1,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (program_level_id),
  UNIQUE KEY uq_program_levels_code (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE term_types (
  term_type_id TINYINT UNSIGNED NOT NULL AUTO_INCREMENT,
  code VARCHAR(40) NOT NULL,
  name VARCHAR(100) NOT NULL,
  description VARCHAR(255) NULL,
  sort_order SMALLINT UNSIGNED NOT NULL DEFAULT 0,
  is_active TINYINT(1) NOT NULL DEFAULT 1,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (term_type_id),
  UNIQUE KEY uq_term_types_code (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE room_types (
  room_type_id TINYINT UNSIGNED NOT NULL AUTO_INCREMENT,
  code VARCHAR(40) NOT NULL,
  name VARCHAR(100) NOT NULL,
  description VARCHAR(255) NULL,
  sort_order SMALLINT UNSIGNED NOT NULL DEFAULT 0,
  is_active TINYINT(1) NOT NULL DEFAULT 1,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (room_type_id),
  UNIQUE KEY uq_room_types_code (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE notification_types (
  notification_type_id TINYINT UNSIGNED NOT NULL AUTO_INCREMENT,
  code VARCHAR(40) NOT NULL,
  name VARCHAR(100) NOT NULL,
  description VARCHAR(255) NULL,
  sort_order SMALLINT UNSIGNED NOT NULL DEFAULT 0,
  is_active TINYINT(1) NOT NULL DEFAULT 1,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (notification_type_id),
  UNIQUE KEY uq_notification_types_code (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE priority_levels (
  priority_level_id TINYINT UNSIGNED NOT NULL AUTO_INCREMENT,
  code VARCHAR(40) NOT NULL,
  name VARCHAR(100) NOT NULL,
  description VARCHAR(255) NULL,
  sort_order SMALLINT UNSIGNED NOT NULL DEFAULT 0,
  is_active TINYINT(1) NOT NULL DEFAULT 1,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (priority_level_id),
  UNIQUE KEY uq_priority_levels_code (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE resource_types (
  resource_type_id TINYINT UNSIGNED NOT NULL AUTO_INCREMENT,
  code VARCHAR(40) NOT NULL,
  name VARCHAR(100) NOT NULL,
  description VARCHAR(255) NULL,
  sort_order SMALLINT UNSIGNED NOT NULL DEFAULT 0,
  is_active TINYINT(1) NOT NULL DEFAULT 1,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (resource_type_id),
  UNIQUE KEY uq_resource_types_code (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE opportunity_types (
  opportunity_type_id TINYINT UNSIGNED NOT NULL AUTO_INCREMENT,
  code VARCHAR(40) NOT NULL,
  name VARCHAR(100) NOT NULL,
  description VARCHAR(255) NULL,
  sort_order SMALLINT UNSIGNED NOT NULL DEFAULT 0,
  is_active TINYINT(1) NOT NULL DEFAULT 1,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (opportunity_type_id),
  UNIQUE KEY uq_opportunity_types_code (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE club_member_roles (
  club_member_role_id TINYINT UNSIGNED NOT NULL AUTO_INCREMENT,
  code VARCHAR(40) NOT NULL,
  name VARCHAR(100) NOT NULL,
  description VARCHAR(255) NULL,
  sort_order SMALLINT UNSIGNED NOT NULL DEFAULT 0,
  is_active TINYINT(1) NOT NULL DEFAULT 1,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (club_member_role_id),
  UNIQUE KEY uq_club_member_roles_code (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE event_categories (
  event_category_id TINYINT UNSIGNED NOT NULL AUTO_INCREMENT,
  code VARCHAR(40) NOT NULL,
  name VARCHAR(100) NOT NULL,
  description VARCHAR(255) NULL,
  sort_order SMALLINT UNSIGNED NOT NULL DEFAULT 0,
  is_active TINYINT(1) NOT NULL DEFAULT 1,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (event_category_id),
  UNIQUE KEY uq_event_categories_code (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE event_registration_statuses (
  event_registration_status_id TINYINT UNSIGNED NOT NULL AUTO_INCREMENT,
  code VARCHAR(40) NOT NULL,
  name VARCHAR(100) NOT NULL,
  description VARCHAR(255) NULL,
  sort_order SMALLINT UNSIGNED NOT NULL DEFAULT 0,
  is_active TINYINT(1) NOT NULL DEFAULT 1,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (event_registration_status_id),
  UNIQUE KEY uq_event_registration_statuses_code (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE token_types (
  token_type_id TINYINT UNSIGNED NOT NULL AUTO_INCREMENT,
  code VARCHAR(40) NOT NULL,
  name VARCHAR(100) NOT NULL,
  description VARCHAR(255) NULL,
  sort_order SMALLINT UNSIGNED NOT NULL DEFAULT 0,
  is_active TINYINT(1) NOT NULL DEFAULT 1,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (token_type_id),
  UNIQUE KEY uq_token_types_code (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;


-- ============================================================================
-- SECTION 2: IDENTITY - USERS, FILES, TOKENS
-- ============================================================================

CREATE TABLE users (
  user_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  name VARCHAR(150) NOT NULL,
  email VARCHAR(255) NOT NULL,
  password_hash VARCHAR(255) NOT NULL COMMENT 'bcrypt/argon2 hash only - never plaintext',
  phone VARCHAR(20) NULL,
  role_id TINYINT UNSIGNED NOT NULL,
  account_status_id TINYINT UNSIGNED NOT NULL DEFAULT 1 COMMENT '1 = PENDING',
  profile_picture VARCHAR(512) NULL,
  email_verified_at DATETIME NULL,
  last_login_at DATETIME NULL,
  status_reason VARCHAR(500) NULL,
  status_changed_at DATETIME NULL,
  status_changed_by BIGINT UNSIGNED NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (user_id),
  UNIQUE KEY uq_users_email (email),
  UNIQUE KEY uq_users_user_role (user_id, role_id),
  KEY ix_users_role_status (role_id, account_status_id),
  KEY ix_users_status (account_status_id, created_at),
  KEY ix_users_name (name),
  KEY ix_users_status_changed_by (status_changed_by),
  CONSTRAINT fk_users_role FOREIGN KEY (role_id) REFERENCES roles (role_id) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT fk_users_account_status FOREIGN KEY (account_status_id) REFERENCES account_statuses (account_status_id) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT fk_users_status_changed_by FOREIGN KEY (status_changed_by) REFERENCES users (user_id) ON DELETE SET NULL ON UPDATE CASCADE,
  CONSTRAINT chk_users_name CHECK (CHAR_LENGTH(TRIM(name)) > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE file_assets (
  file_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  uploaded_by_user_id BIGINT UNSIGNED NULL,
  original_filename VARCHAR(255) NOT NULL,
  storage_key VARCHAR(255) NOT NULL COMMENT 'Path/key in the object store or disk',
  mime_type VARCHAR(127) NOT NULL,
  size_bytes BIGINT UNSIGNED NOT NULL,
  sha256 CHAR(64) NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (file_id),
  UNIQUE KEY uq_file_assets_storage_key (storage_key),
  KEY ix_file_assets_uploader (uploaded_by_user_id, created_at),
  KEY ix_file_assets_sha256 (sha256),
  CONSTRAINT fk_file_assets_uploader FOREIGN KEY (uploaded_by_user_id) REFERENCES users (user_id) ON DELETE SET NULL ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE user_tokens (
  token_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  user_id BIGINT UNSIGNED NOT NULL,
  token_type_id TINYINT UNSIGNED NOT NULL,
  token_hash CHAR(64) NOT NULL COMMENT 'SHA-256 of the emailed token; the raw token is never stored',
  expires_at DATETIME NOT NULL,
  used_at DATETIME NULL,
  requested_ip VARCHAR(45) NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (token_id),
  UNIQUE KEY uq_user_tokens_hash (token_hash),
  KEY ix_user_tokens_user_type (user_id, token_type_id, used_at),
  KEY ix_user_tokens_expires (expires_at),
  CONSTRAINT fk_user_tokens_user FOREIGN KEY (user_id) REFERENCES users (user_id) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT fk_user_tokens_type FOREIGN KEY (token_type_id) REFERENCES token_types (token_type_id) ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- ============================================================================
-- SECTION 3: ORGANISATION - DEPARTMENTS, PROGRAMS, CALENDAR, ROOMS
-- ============================================================================

CREATE TABLE departments (
  department_id INT UNSIGNED NOT NULL AUTO_INCREMENT,
  code VARCHAR(20) NOT NULL,
  name VARCHAR(150) NOT NULL,
  description VARCHAR(500) NULL,
  head_faculty_id BIGINT UNSIGNED NULL COMMENT 'FK added at end of script (circular with faculty_profiles)',
  is_active TINYINT(1) NOT NULL DEFAULT 1,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (department_id),
  UNIQUE KEY uq_departments_code (code),
  UNIQUE KEY uq_departments_name (name),
  KEY ix_departments_head (head_faculty_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE programs (
  program_id INT UNSIGNED NOT NULL AUTO_INCREMENT,
  department_id INT UNSIGNED NOT NULL,
  program_level_id TINYINT UNSIGNED NOT NULL,
  code VARCHAR(20) NOT NULL,
  name VARCHAR(150) NOT NULL,
  duration_semesters TINYINT UNSIGNED NOT NULL,
  is_active TINYINT(1) NOT NULL DEFAULT 1,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (program_id),
  UNIQUE KEY uq_programs_code (code),
  UNIQUE KEY uq_programs_dept_name (department_id, name),
  UNIQUE KEY uq_programs_id_dept (program_id, department_id),
  KEY ix_programs_level (program_level_id),
  CONSTRAINT fk_programs_department FOREIGN KEY (department_id) REFERENCES departments (department_id) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT fk_programs_level FOREIGN KEY (program_level_id) REFERENCES program_levels (program_level_id) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT chk_programs_duration CHECK (duration_semesters BETWEEN 1 AND 20)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE academic_years (
  academic_year_id INT UNSIGNED NOT NULL AUTO_INCREMENT,
  label VARCHAR(20) NOT NULL COMMENT 'e.g. 2026-2027',
  start_date DATE NOT NULL,
  end_date DATE NOT NULL,
  is_current TINYINT(1) NOT NULL DEFAULT 0,
  current_marker TINYINT GENERATED ALWAYS AS (IF(is_current = 1, 1, NULL)) STORED COMMENT 'UNIQUE => at most one current year',
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (academic_year_id),
  UNIQUE KEY uq_academic_years_label (label),
  UNIQUE KEY uq_academic_years_current (current_marker),
  CONSTRAINT chk_academic_years_dates CHECK (end_date > start_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE semesters (
  semester_id INT UNSIGNED NOT NULL AUTO_INCREMENT,
  academic_year_id INT UNSIGNED NOT NULL,
  term_type_id TINYINT UNSIGNED NOT NULL,
  name VARCHAR(100) NOT NULL,
  start_date DATE NOT NULL,
  end_date DATE NOT NULL,
  is_current TINYINT(1) NOT NULL DEFAULT 0,
  current_marker TINYINT GENERATED ALWAYS AS (IF(is_current = 1, 1, NULL)) STORED COMMENT 'UNIQUE => at most one current semester',
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (semester_id),
  UNIQUE KEY uq_semesters_year_term (academic_year_id, term_type_id),
  UNIQUE KEY uq_semesters_current (current_marker),
  KEY ix_semesters_term (term_type_id),
  KEY ix_semesters_dates (start_date, end_date),
  CONSTRAINT fk_semesters_year FOREIGN KEY (academic_year_id) REFERENCES academic_years (academic_year_id) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT fk_semesters_term FOREIGN KEY (term_type_id) REFERENCES term_types (term_type_id) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT chk_semesters_dates CHECK (end_date > start_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE classrooms (
  classroom_id INT UNSIGNED NOT NULL AUTO_INCREMENT,
  building VARCHAR(100) NOT NULL,
  room_number VARCHAR(30) NOT NULL,
  name VARCHAR(100) NULL,
  room_type_id TINYINT UNSIGNED NOT NULL,
  capacity SMALLINT UNSIGNED NOT NULL,
  is_active TINYINT(1) NOT NULL DEFAULT 1,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (classroom_id),
  UNIQUE KEY uq_classrooms_building_room (building, room_number),
  KEY ix_classrooms_type (room_type_id),
  CONSTRAINT fk_classrooms_type FOREIGN KEY (room_type_id) REFERENCES room_types (room_type_id) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT chk_classrooms_capacity CHECK (capacity > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE faculty_cabins (
  cabin_id INT UNSIGNED NOT NULL AUTO_INCREMENT,
  building VARCHAR(100) NOT NULL,
  floor VARCHAR(10) NOT NULL DEFAULT '',
  room_number VARCHAR(30) NOT NULL,
  description VARCHAR(255) NULL COMMENT 'Directions / landmarks',
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (cabin_id),
  UNIQUE KEY uq_faculty_cabins_location (building, floor, room_number)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- ============================================================================
-- SECTION 4: ROLE PROFILES (1:1 with users, primary key = user_id)
-- role_id is a STORED generated constant (1/2/3) and is part of a composite FK to
-- users(user_id, role_id), so a profile can only attach to a user with the right role.
-- ============================================================================

CREATE TABLE admin_profiles (
  user_id BIGINT UNSIGNED NOT NULL,
  role_id TINYINT UNSIGNED GENERATED ALWAYS AS (1) STORED NOT NULL COMMENT 'constant = ADMIN',
  administrator_number VARCHAR(30) NOT NULL,
  designation VARCHAR(100) NOT NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (user_id),
  UNIQUE KEY uq_admin_profiles_number (administrator_number),
  CONSTRAINT fk_admin_profiles_user FOREIGN KEY (user_id, role_id) REFERENCES users (user_id, role_id) ON DELETE CASCADE ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE faculty_profiles (
  user_id BIGINT UNSIGNED NOT NULL,
  role_id TINYINT UNSIGNED GENERATED ALWAYS AS (2) STORED NOT NULL COMMENT 'constant = FACULTY',
  faculty_number VARCHAR(30) NOT NULL,
  department_id INT UNSIGNED NOT NULL,
  designation VARCHAR(100) NOT NULL,
  qualification VARCHAR(255) NULL,
  cabin_id INT UNSIGNED NULL,
  visiting_hours_note VARCHAR(255) NULL COMMENT 'Free-text summary; structured hours live in faculty_visiting_hours',
  research_interests VARCHAR(500) NULL,
  bio TEXT NULL,
  joined_on DATE NULL,
  is_listed_in_directory TINYINT(1) NOT NULL DEFAULT 1,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (user_id),
  UNIQUE KEY uq_faculty_profiles_number (faculty_number),
  KEY ix_faculty_profiles_dept_listed (department_id, is_listed_in_directory),
  KEY ix_faculty_profiles_cabin (cabin_id),
  CONSTRAINT fk_faculty_profiles_user FOREIGN KEY (user_id, role_id) REFERENCES users (user_id, role_id) ON DELETE CASCADE ON UPDATE RESTRICT,
  CONSTRAINT fk_faculty_profiles_department FOREIGN KEY (department_id) REFERENCES departments (department_id) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT fk_faculty_profiles_cabin FOREIGN KEY (cabin_id) REFERENCES faculty_cabins (cabin_id) ON DELETE SET NULL ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE class_sections (
  section_id INT UNSIGNED NOT NULL AUTO_INCREMENT,
  program_id INT UNSIGNED NOT NULL,
  semester_id INT UNSIGNED NOT NULL,
  semester_no TINYINT UNSIGNED NOT NULL COMMENT 'Program semester number (1..N) this section is in during semester_id',
  name VARCHAR(20) NOT NULL COMMENT 'e.g. A, B',
  capacity SMALLINT UNSIGNED NULL,
  advisor_faculty_id BIGINT UNSIGNED NULL,
  default_classroom_id INT UNSIGNED NULL,
  is_active TINYINT(1) NOT NULL DEFAULT 1,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (section_id),
  UNIQUE KEY uq_class_sections_identity (program_id, semester_id, semester_no, name),
  UNIQUE KEY uq_class_sections_id_program (section_id, program_id),
  UNIQUE KEY uq_class_sections_id_semester (section_id, semester_id),
  KEY ix_class_sections_semester (semester_id),
  KEY ix_class_sections_advisor (advisor_faculty_id),
  KEY ix_class_sections_classroom (default_classroom_id),
  CONSTRAINT fk_class_sections_program FOREIGN KEY (program_id) REFERENCES programs (program_id) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT fk_class_sections_semester FOREIGN KEY (semester_id) REFERENCES semesters (semester_id) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT fk_class_sections_advisor FOREIGN KEY (advisor_faculty_id) REFERENCES faculty_profiles (user_id) ON DELETE SET NULL ON UPDATE CASCADE,
  CONSTRAINT fk_class_sections_classroom FOREIGN KEY (default_classroom_id) REFERENCES classrooms (classroom_id) ON DELETE SET NULL ON UPDATE CASCADE,
  CONSTRAINT chk_class_sections_semno CHECK (semester_no BETWEEN 1 AND 20)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE student_profiles (
  user_id BIGINT UNSIGNED NOT NULL,
  role_id TINYINT UNSIGNED GENERATED ALWAYS AS (3) STORED NOT NULL COMMENT 'constant = STUDENT',
  student_number VARCHAR(30) NOT NULL,
  department_id INT UNSIGNED NOT NULL,
  program_id INT UNSIGNED NOT NULL,
  current_semester_no TINYINT UNSIGNED NOT NULL DEFAULT 1,
  section_id INT UNSIGNED NULL COMMENT 'Current section',
  admission_year YEAR NOT NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (user_id),
  UNIQUE KEY uq_student_profiles_number (student_number),
  KEY ix_student_profiles_dept (department_id),
  KEY ix_student_profiles_program_sem (program_id, current_semester_no),
  KEY ix_student_profiles_section (section_id, program_id),
  KEY ix_student_profiles_admission (admission_year),
  CONSTRAINT fk_student_profiles_user FOREIGN KEY (user_id, role_id) REFERENCES users (user_id, role_id) ON DELETE CASCADE ON UPDATE RESTRICT,
  CONSTRAINT fk_student_profiles_program FOREIGN KEY (program_id, department_id) REFERENCES programs (program_id, department_id) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT fk_student_profiles_section FOREIGN KEY (section_id, program_id) REFERENCES class_sections (section_id, program_id) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT chk_student_profiles_semno CHECK (current_semester_no BETWEEN 1 AND 20)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- ============================================================================
-- SECTION 5: CURRICULUM, OFFERINGS, ENROLLMENT
-- ============================================================================

CREATE TABLE subjects (
  subject_id INT UNSIGNED NOT NULL AUTO_INCREMENT,
  department_id INT UNSIGNED NOT NULL,
  subject_type_id TINYINT UNSIGNED NOT NULL,
  code VARCHAR(30) NOT NULL,
  name VARCHAR(200) NOT NULL,
  credits DECIMAL(4,1) NOT NULL DEFAULT 0,
  description TEXT NULL,
  is_active TINYINT(1) NOT NULL DEFAULT 1,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (subject_id),
  UNIQUE KEY uq_subjects_code (code),
  KEY ix_subjects_department (department_id),
  KEY ix_subjects_type (subject_type_id),
  KEY ix_subjects_name (name),
  CONSTRAINT fk_subjects_department FOREIGN KEY (department_id) REFERENCES departments (department_id) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT fk_subjects_type FOREIGN KEY (subject_type_id) REFERENCES subject_types (subject_type_id) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT chk_subjects_credits CHECK (credits >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE program_subjects (
  program_id INT UNSIGNED NOT NULL,
  subject_id INT UNSIGNED NOT NULL,
  semester_no TINYINT UNSIGNED NOT NULL,
  is_mandatory TINYINT(1) NOT NULL DEFAULT 1,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (program_id, subject_id),
  KEY ix_program_subjects_semester (program_id, semester_no),
  KEY ix_program_subjects_subject (subject_id),
  CONSTRAINT fk_program_subjects_program FOREIGN KEY (program_id) REFERENCES programs (program_id) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT fk_program_subjects_subject FOREIGN KEY (subject_id) REFERENCES subjects (subject_id) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT chk_program_subjects_semno CHECK (semester_no BETWEEN 1 AND 20)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE course_offerings (
  offering_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  subject_id INT UNSIGNED NOT NULL,
  semester_id INT UNSIGNED NOT NULL,
  section_id INT UNSIGNED NOT NULL,
  faculty_id BIGINT UNSIGNED NOT NULL,
  max_students SMALLINT UNSIGNED NULL,
  is_active TINYINT(1) NOT NULL DEFAULT 1,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (offering_id),
  UNIQUE KEY uq_course_offerings_identity (subject_id, semester_id, section_id),
  UNIQUE KEY uq_course_offerings_id_semester (offering_id, semester_id),
  UNIQUE KEY uq_course_offerings_id_subject (offering_id, subject_id),
  UNIQUE KEY uq_course_offerings_timetable (offering_id, semester_id, section_id, faculty_id),
  KEY ix_course_offerings_faculty (faculty_id, semester_id),
  KEY ix_course_offerings_section (section_id, semester_id),
  KEY ix_course_offerings_semester (semester_id),
  CONSTRAINT fk_course_offerings_subject FOREIGN KEY (subject_id) REFERENCES subjects (subject_id) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT fk_course_offerings_section FOREIGN KEY (section_id, semester_id) REFERENCES class_sections (section_id, semester_id) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT fk_course_offerings_faculty FOREIGN KEY (faculty_id) REFERENCES faculty_profiles (user_id) ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE course_enrollments (
  enrollment_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  offering_id BIGINT UNSIGNED NOT NULL,
  student_id BIGINT UNSIGNED NOT NULL,
  enrollment_status_id TINYINT UNSIGNED NOT NULL DEFAULT 1 COMMENT '1 = ENROLLED',
  enrolled_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (enrollment_id),
  UNIQUE KEY uq_course_enrollments_offering_student (offering_id, student_id),
  KEY ix_course_enrollments_student (student_id, enrollment_status_id),
  KEY ix_course_enrollments_status (enrollment_status_id),
  CONSTRAINT fk_course_enrollments_offering FOREIGN KEY (offering_id) REFERENCES course_offerings (offering_id) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT fk_course_enrollments_student FOREIGN KEY (student_id) REFERENCES student_profiles (user_id) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT fk_course_enrollments_status FOREIGN KEY (enrollment_status_id) REFERENCES enrollment_statuses (enrollment_status_id) ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- ============================================================================
-- SECTION 6: TIMETABLE
-- weekday columns use ISO numbering: 1 = Monday ... 7 = Sunday
-- ============================================================================

CREATE TABLE timetable_periods (
  period_id TINYINT UNSIGNED NOT NULL AUTO_INCREMENT,
  period_number TINYINT UNSIGNED NOT NULL,
  label VARCHAR(50) NOT NULL,
  start_time TIME NOT NULL,
  end_time TIME NOT NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (period_id),
  UNIQUE KEY uq_timetable_periods_number (period_number),
  UNIQUE KEY uq_timetable_periods_start (start_time),
  CONSTRAINT chk_timetable_periods_time CHECK (end_time > start_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE timetable_entries (
  entry_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  offering_id BIGINT UNSIGNED NOT NULL,
  semester_id INT UNSIGNED NOT NULL,
  section_id INT UNSIGNED NOT NULL,
  faculty_id BIGINT UNSIGNED NOT NULL,
  weekday TINYINT UNSIGNED NOT NULL,
  period_id TINYINT UNSIGNED NOT NULL,
  classroom_id INT UNSIGNED NOT NULL,
  notes VARCHAR(255) NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (entry_id),
  UNIQUE KEY uq_timetable_section_slot (semester_id, weekday, period_id, section_id),
  UNIQUE KEY uq_timetable_faculty_slot (semester_id, weekday, period_id, faculty_id),
  UNIQUE KEY uq_timetable_room_slot (semester_id, weekday, period_id, classroom_id),
  KEY ix_timetable_offering (offering_id),
  KEY ix_timetable_period (period_id),
  KEY ix_timetable_classroom (classroom_id),
  CONSTRAINT fk_timetable_offering FOREIGN KEY (offering_id, semester_id, section_id, faculty_id) REFERENCES course_offerings (offering_id, semester_id, section_id, faculty_id) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT fk_timetable_period FOREIGN KEY (period_id) REFERENCES timetable_periods (period_id) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT fk_timetable_classroom FOREIGN KEY (classroom_id) REFERENCES classrooms (classroom_id) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT chk_timetable_weekday CHECK (weekday BETWEEN 1 AND 7)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- ============================================================================
-- SECTION 7: FACULTY VISITING HOURS, AVAILABILITY, MEETINGS
-- ============================================================================

CREATE TABLE faculty_visiting_hours (
  visiting_hour_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  faculty_id BIGINT UNSIGNED NOT NULL,
  weekday TINYINT UNSIGNED NOT NULL,
  start_time TIME NOT NULL,
  end_time TIME NOT NULL,
  notes VARCHAR(255) NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (visiting_hour_id),
  UNIQUE KEY uq_faculty_visiting_hours (faculty_id, weekday, start_time),
  CONSTRAINT fk_faculty_visiting_hours_faculty FOREIGN KEY (faculty_id) REFERENCES faculty_profiles (user_id) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT chk_faculty_visiting_hours_day CHECK (weekday BETWEEN 1 AND 7),
  CONSTRAINT chk_faculty_visiting_hours_time CHECK (end_time > start_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE faculty_availability_slots (
  slot_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  faculty_id BIGINT UNSIGNED NOT NULL,
  slot_date DATE NOT NULL,
  start_time TIME NOT NULL,
  end_time TIME NOT NULL,
  location_note VARCHAR(255) NULL,
  is_active TINYINT(1) NOT NULL DEFAULT 1,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (slot_id),
  UNIQUE KEY uq_availability_faculty_start (faculty_id, slot_date, start_time),
  UNIQUE KEY uq_availability_slot_faculty (slot_id, faculty_id),
  KEY ix_availability_date (slot_date, is_active),
  CONSTRAINT fk_availability_faculty FOREIGN KEY (faculty_id) REFERENCES faculty_profiles (user_id) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT chk_availability_time CHECK (end_time > start_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE meeting_requests (
  meeting_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  slot_id BIGINT UNSIGNED NOT NULL,
  faculty_id BIGINT UNSIGNED NOT NULL,
  student_id BIGINT UNSIGNED NOT NULL,
  meeting_status_id TINYINT UNSIGNED NOT NULL DEFAULT 1 COMMENT '1 = PENDING',
  purpose VARCHAR(255) NOT NULL,
  details TEXT NULL,
  requested_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  responded_at DATETIME NULL,
  response_note VARCHAR(500) NULL,
  cancelled_by_user_id BIGINT UNSIGNED NULL,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (meeting_id),
  UNIQUE KEY uq_meeting_requests_slot_student (slot_id, student_id),
  UNIQUE KEY uq_meeting_requests_id_slot (meeting_id, slot_id),
  KEY ix_meeting_requests_faculty (faculty_id, meeting_status_id),
  KEY ix_meeting_requests_student (student_id, meeting_status_id),
  KEY ix_meeting_requests_status (meeting_status_id),
  KEY ix_meeting_requests_slot_faculty (slot_id, faculty_id),
  KEY ix_meeting_requests_cancelled_by (cancelled_by_user_id),
  CONSTRAINT fk_meeting_requests_slot FOREIGN KEY (slot_id, faculty_id) REFERENCES faculty_availability_slots (slot_id, faculty_id) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT fk_meeting_requests_student FOREIGN KEY (student_id) REFERENCES student_profiles (user_id) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT fk_meeting_requests_status FOREIGN KEY (meeting_status_id) REFERENCES meeting_statuses (meeting_status_id) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT fk_meeting_requests_cancelled_by FOREIGN KEY (cancelled_by_user_id) REFERENCES users (user_id) ON DELETE SET NULL ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- Double-booking guard: a row exists only while a meeting holds a slot. slot_id is the
-- PRIMARY KEY, so a slot can never be held by two meetings. Insert on approval,
-- delete on reject/cancel (keep on completion).
CREATE TABLE meeting_bookings (
  slot_id BIGINT UNSIGNED NOT NULL,
  meeting_id BIGINT UNSIGNED NOT NULL,
  booked_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (slot_id),
  UNIQUE KEY uq_meeting_bookings_meeting (meeting_id),
  CONSTRAINT fk_meeting_bookings_meeting FOREIGN KEY (meeting_id, slot_id) REFERENCES meeting_requests (meeting_id, slot_id) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- ============================================================================
-- SECTION 8: ATTENDANCE
-- ============================================================================

CREATE TABLE attendance_sessions (
  session_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  offering_id BIGINT UNSIGNED NOT NULL,
  timetable_entry_id BIGINT UNSIGNED NULL,
  session_date DATE NOT NULL,
  start_time TIME NOT NULL,
  end_time TIME NOT NULL,
  topic VARCHAR(255) NULL,
  marked_by_faculty_id BIGINT UNSIGNED NOT NULL,
  is_locked TINYINT(1) NOT NULL DEFAULT 0,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (session_id),
  UNIQUE KEY uq_attendance_sessions_slot (offering_id, session_date, start_time),
  UNIQUE KEY uq_attendance_sessions_id_offering (session_id, offering_id),
  KEY ix_attendance_sessions_date (session_date),
  KEY ix_attendance_sessions_entry (timetable_entry_id),
  KEY ix_attendance_sessions_faculty (marked_by_faculty_id, session_date),
  CONSTRAINT fk_attendance_sessions_offering FOREIGN KEY (offering_id) REFERENCES course_offerings (offering_id) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT fk_attendance_sessions_entry FOREIGN KEY (timetable_entry_id) REFERENCES timetable_entries (entry_id) ON DELETE SET NULL ON UPDATE CASCADE,
  CONSTRAINT fk_attendance_sessions_faculty FOREIGN KEY (marked_by_faculty_id) REFERENCES faculty_profiles (user_id) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT chk_attendance_sessions_time CHECK (end_time > start_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE attendance_records (
  record_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  session_id BIGINT UNSIGNED NOT NULL,
  offering_id BIGINT UNSIGNED NOT NULL,
  student_id BIGINT UNSIGNED NOT NULL,
  attendance_status_id TINYINT UNSIGNED NOT NULL,
  remarks VARCHAR(255) NULL,
  marked_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (record_id),
  UNIQUE KEY uq_attendance_records_session_student (session_id, student_id),
  UNIQUE KEY uq_attendance_records_id_student (record_id, student_id),
  KEY ix_attendance_records_student_status (student_id, attendance_status_id),
  KEY ix_attendance_records_offering_student (offering_id, student_id),
  KEY ix_attendance_records_status (attendance_status_id),
  CONSTRAINT fk_attendance_records_session FOREIGN KEY (session_id, offering_id) REFERENCES attendance_sessions (session_id, offering_id) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT fk_attendance_records_enrollment FOREIGN KEY (offering_id, student_id) REFERENCES course_enrollments (offering_id, student_id) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT fk_attendance_records_status FOREIGN KEY (attendance_status_id) REFERENCES attendance_statuses (attendance_status_id) ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE attendance_correction_requests (
  correction_request_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  record_id BIGINT UNSIGNED NOT NULL,
  student_id BIGINT UNSIGNED NOT NULL,
  original_status_id TINYINT UNSIGNED NOT NULL COMMENT 'Snapshot of the status when requested',
  requested_status_id TINYINT UNSIGNED NOT NULL,
  reason VARCHAR(1000) NOT NULL,
  correction_request_status_id TINYINT UNSIGNED NOT NULL DEFAULT 1 COMMENT '1 = PENDING',
  reviewed_by_faculty_id BIGINT UNSIGNED NULL,
  reviewed_at DATETIME NULL,
  review_note VARCHAR(500) NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (correction_request_id),
  KEY ix_attendance_corrections_record (record_id),
  KEY ix_attendance_corrections_student (student_id, correction_request_status_id),
  KEY ix_attendance_corrections_queue (correction_request_status_id, created_at),
  KEY ix_attendance_corrections_reviewer (reviewed_by_faculty_id),
  KEY ix_attendance_corrections_original (original_status_id),
  KEY ix_attendance_corrections_requested (requested_status_id),
  CONSTRAINT fk_attendance_corrections_record FOREIGN KEY (record_id, student_id) REFERENCES attendance_records (record_id, student_id) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT fk_attendance_corrections_original FOREIGN KEY (original_status_id) REFERENCES attendance_statuses (attendance_status_id) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT fk_attendance_corrections_requested FOREIGN KEY (requested_status_id) REFERENCES attendance_statuses (attendance_status_id) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT fk_attendance_corrections_status FOREIGN KEY (correction_request_status_id) REFERENCES correction_request_statuses (correction_request_status_id) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT fk_attendance_corrections_reviewer FOREIGN KEY (reviewed_by_faculty_id) REFERENCES faculty_profiles (user_id) ON DELETE SET NULL ON UPDATE CASCADE,
  CONSTRAINT chk_attendance_corrections_diff CHECK (original_status_id <> requested_status_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- ============================================================================
-- SECTION 9: ASSIGNMENTS AND SUBMISSIONS
-- ============================================================================

CREATE TABLE assignments (
  assignment_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  offering_id BIGINT UNSIGNED NOT NULL,
  created_by_faculty_id BIGINT UNSIGNED NOT NULL,
  title VARCHAR(200) NOT NULL,
  description TEXT NULL,
  max_marks DECIMAL(6,2) NOT NULL,
  due_at DATETIME NOT NULL,
  allow_late_submission TINYINT(1) NOT NULL DEFAULT 0,
  assignment_status_id TINYINT UNSIGNED NOT NULL DEFAULT 1 COMMENT '1 = DRAFT',
  published_at DATETIME NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (assignment_id),
  UNIQUE KEY uq_assignments_id_offering (assignment_id, offering_id),
  KEY ix_assignments_offering_status_due (offering_id, assignment_status_id, due_at),
  KEY ix_assignments_due (due_at),
  KEY ix_assignments_creator (created_by_faculty_id),
  KEY ix_assignments_status (assignment_status_id),
  CONSTRAINT fk_assignments_offering FOREIGN KEY (offering_id) REFERENCES course_offerings (offering_id) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT fk_assignments_creator FOREIGN KEY (created_by_faculty_id) REFERENCES faculty_profiles (user_id) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT fk_assignments_status FOREIGN KEY (assignment_status_id) REFERENCES assignment_statuses (assignment_status_id) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT chk_assignments_marks CHECK (max_marks > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE assignment_attachments (
  assignment_id BIGINT UNSIGNED NOT NULL,
  file_id BIGINT UNSIGNED NOT NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (assignment_id, file_id),
  KEY ix_assignment_attachments_file (file_id),
  CONSTRAINT fk_assignment_attachments_assignment FOREIGN KEY (assignment_id) REFERENCES assignments (assignment_id) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT fk_assignment_attachments_file FOREIGN KEY (file_id) REFERENCES file_assets (file_id) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE assignment_submissions (
  submission_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  assignment_id BIGINT UNSIGNED NOT NULL,
  offering_id BIGINT UNSIGNED NOT NULL,
  student_id BIGINT UNSIGNED NOT NULL,
  submission_status_id TINYINT UNSIGNED NOT NULL DEFAULT 1 COMMENT '1 = SUBMITTED',
  response_text TEXT NULL,
  submitted_at DATETIME NOT NULL,
  is_late TINYINT(1) NOT NULL DEFAULT 0,
  marks_obtained DECIMAL(6,2) NULL,
  feedback TEXT NULL,
  evaluated_by_faculty_id BIGINT UNSIGNED NULL,
  evaluated_at DATETIME NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (submission_id),
  UNIQUE KEY uq_submissions_assignment_student (assignment_id, student_id),
  KEY ix_submissions_student_status (student_id, submission_status_id),
  KEY ix_submissions_offering_student (offering_id, student_id),
  KEY ix_submissions_status (submission_status_id),
  KEY ix_submissions_evaluator (evaluated_by_faculty_id),
  CONSTRAINT fk_submissions_assignment FOREIGN KEY (assignment_id, offering_id) REFERENCES assignments (assignment_id, offering_id) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT fk_submissions_enrollment FOREIGN KEY (offering_id, student_id) REFERENCES course_enrollments (offering_id, student_id) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT fk_submissions_status FOREIGN KEY (submission_status_id) REFERENCES submission_statuses (submission_status_id) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT fk_submissions_evaluator FOREIGN KEY (evaluated_by_faculty_id) REFERENCES faculty_profiles (user_id) ON DELETE SET NULL ON UPDATE CASCADE,
  CONSTRAINT chk_submissions_marks CHECK (marks_obtained IS NULL OR marks_obtained >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE submission_files (
  submission_id BIGINT UNSIGNED NOT NULL,
  file_id BIGINT UNSIGNED NOT NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (submission_id, file_id),
  KEY ix_submission_files_file (file_id),
  CONSTRAINT fk_submission_files_submission FOREIGN KEY (submission_id) REFERENCES assignment_submissions (submission_id) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT fk_submission_files_file FOREIGN KEY (file_id) REFERENCES file_assets (file_id) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- ============================================================================
-- SECTION 10: EXAMINATIONS AND MARKS
-- ============================================================================

CREATE TABLE exams (
  exam_id INT UNSIGNED NOT NULL AUTO_INCREMENT,
  semester_id INT UNSIGNED NOT NULL,
  exam_type_id TINYINT UNSIGNED NOT NULL,
  name VARCHAR(150) NOT NULL,
  start_date DATE NOT NULL,
  end_date DATE NOT NULL,
  results_published_at DATETIME NULL COMMENT 'NULL = marks not yet visible to students',
  created_by_user_id BIGINT UNSIGNED NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (exam_id),
  UNIQUE KEY uq_exams_semester_name (semester_id, name),
  UNIQUE KEY uq_exams_id_semester (exam_id, semester_id),
  KEY ix_exams_type (exam_type_id),
  KEY ix_exams_dates (start_date, end_date),
  KEY ix_exams_creator (created_by_user_id),
  CONSTRAINT fk_exams_semester FOREIGN KEY (semester_id) REFERENCES semesters (semester_id) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT fk_exams_type FOREIGN KEY (exam_type_id) REFERENCES exam_types (exam_type_id) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT fk_exams_creator FOREIGN KEY (created_by_user_id) REFERENCES users (user_id) ON DELETE SET NULL ON UPDATE CASCADE,
  CONSTRAINT chk_exams_dates CHECK (end_date >= start_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE exam_papers (
  exam_paper_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  exam_id INT UNSIGNED NOT NULL,
  semester_id INT UNSIGNED NOT NULL,
  offering_id BIGINT UNSIGNED NOT NULL,
  exam_date DATE NOT NULL,
  start_time TIME NULL,
  end_time TIME NULL,
  classroom_id INT UNSIGNED NULL,
  max_marks DECIMAL(6,2) NOT NULL,
  passing_marks DECIMAL(6,2) NOT NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (exam_paper_id),
  UNIQUE KEY uq_exam_papers_exam_offering (exam_id, offering_id),
  UNIQUE KEY uq_exam_papers_id_offering (exam_paper_id, offering_id),
  KEY ix_exam_papers_date (exam_date),
  KEY ix_exam_papers_offering (offering_id, semester_id),
  KEY ix_exam_papers_classroom (classroom_id),
  CONSTRAINT fk_exam_papers_exam FOREIGN KEY (exam_id, semester_id) REFERENCES exams (exam_id, semester_id) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT fk_exam_papers_offering FOREIGN KEY (offering_id, semester_id) REFERENCES course_offerings (offering_id, semester_id) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT fk_exam_papers_classroom FOREIGN KEY (classroom_id) REFERENCES classrooms (classroom_id) ON DELETE SET NULL ON UPDATE CASCADE,
  CONSTRAINT chk_exam_papers_marks CHECK (max_marks > 0 AND passing_marks >= 0 AND passing_marks <= max_marks),
  CONSTRAINT chk_exam_papers_time CHECK (start_time IS NULL OR end_time IS NULL OR end_time > start_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE exam_marks (
  mark_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  exam_paper_id BIGINT UNSIGNED NOT NULL,
  offering_id BIGINT UNSIGNED NOT NULL,
  student_id BIGINT UNSIGNED NOT NULL,
  marks_obtained DECIMAL(6,2) NULL,
  is_absent TINYINT(1) NOT NULL DEFAULT 0,
  grade_letter VARCHAR(3) NULL,
  remarks VARCHAR(255) NULL,
  entered_by_faculty_id BIGINT UNSIGNED NULL,
  entered_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (mark_id),
  UNIQUE KEY uq_exam_marks_paper_student (exam_paper_id, student_id),
  KEY ix_exam_marks_student (student_id),
  KEY ix_exam_marks_offering_student (offering_id, student_id),
  KEY ix_exam_marks_entered_by (entered_by_faculty_id),
  CONSTRAINT fk_exam_marks_paper FOREIGN KEY (exam_paper_id, offering_id) REFERENCES exam_papers (exam_paper_id, offering_id) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT fk_exam_marks_enrollment FOREIGN KEY (offering_id, student_id) REFERENCES course_enrollments (offering_id, student_id) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT fk_exam_marks_entered_by FOREIGN KEY (entered_by_faculty_id) REFERENCES faculty_profiles (user_id) ON DELETE SET NULL ON UPDATE CASCADE,
  CONSTRAINT chk_exam_marks_value CHECK ((marks_obtained IS NULL OR marks_obtained >= 0) AND (is_absent = 0 OR marks_obtained IS NULL))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- ============================================================================
-- SECTION 11: MESSAGING (multi-participant conversations)
-- ============================================================================

CREATE TABLE conversations (
  conversation_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  is_group TINYINT(1) NOT NULL DEFAULT 0,
  title VARCHAR(150) NULL,
  direct_pair_key VARCHAR(41) NULL COMMENT 'Direct chats only: "<lowerUserId>:<higherUserId>"; UNIQUE => one direct chat per pair',
  created_by_user_id BIGINT UNSIGNED NULL,
  last_message_at DATETIME NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (conversation_id),
  UNIQUE KEY uq_conversations_direct_pair (direct_pair_key),
  KEY ix_conversations_last_message (last_message_at),
  KEY ix_conversations_creator (created_by_user_id),
  CONSTRAINT fk_conversations_creator FOREIGN KEY (created_by_user_id) REFERENCES users (user_id) ON DELETE SET NULL ON UPDATE CASCADE,
  CONSTRAINT chk_conversations_kind CHECK ((is_group = 1 AND direct_pair_key IS NULL) OR (is_group = 0 AND direct_pair_key IS NOT NULL))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE conversation_participants (
  conversation_id BIGINT UNSIGNED NOT NULL,
  user_id BIGINT UNSIGNED NOT NULL,
  is_admin TINYINT(1) NOT NULL DEFAULT 0,
  is_muted TINYINT(1) NOT NULL DEFAULT 0,
  joined_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  left_at DATETIME NULL COMMENT 'Set instead of deleting the row so message history stays valid',
  last_read_at DATETIME NULL,
  PRIMARY KEY (conversation_id, user_id),
  KEY ix_conversation_participants_user (user_id, left_at),
  CONSTRAINT fk_conversation_participants_conversation FOREIGN KEY (conversation_id) REFERENCES conversations (conversation_id) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT fk_conversation_participants_user FOREIGN KEY (user_id) REFERENCES users (user_id) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE messages (
  message_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  conversation_id BIGINT UNSIGNED NOT NULL,
  sender_user_id BIGINT UNSIGNED NOT NULL,
  body TEXT NOT NULL,
  sent_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  edited_at DATETIME NULL,
  deleted_at DATETIME NULL,
  PRIMARY KEY (message_id),
  KEY ix_messages_conversation_sent (conversation_id, sent_at),
  KEY ix_messages_sender (sender_user_id, sent_at),
  CONSTRAINT fk_messages_sender_participant FOREIGN KEY (conversation_id, sender_user_id) REFERENCES conversation_participants (conversation_id, user_id) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE message_attachments (
  message_id BIGINT UNSIGNED NOT NULL,
  file_id BIGINT UNSIGNED NOT NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (message_id, file_id),
  KEY ix_message_attachments_file (file_id),
  CONSTRAINT fk_message_attachments_message FOREIGN KEY (message_id) REFERENCES messages (message_id) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT fk_message_attachments_file FOREIGN KEY (file_id) REFERENCES file_assets (file_id) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- ============================================================================
-- SECTION 12: NOTIFICATIONS AND ANNOUNCEMENTS
-- ============================================================================

CREATE TABLE notifications (
  notification_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  recipient_user_id BIGINT UNSIGNED NOT NULL,
  notification_type_id TINYINT UNSIGNED NOT NULL,
  notification_status_id TINYINT UNSIGNED NOT NULL DEFAULT 1 COMMENT '1 = UNREAD',
  title VARCHAR(200) NOT NULL,
  body VARCHAR(1000) NULL,
  action_url VARCHAR(512) NULL,
  entity_type VARCHAR(50) NULL COMMENT 'Soft reference (e.g. ASSIGNMENT) for deep links',
  entity_id BIGINT UNSIGNED NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  read_at DATETIME NULL,
  PRIMARY KEY (notification_id),
  KEY ix_notifications_recipient_status_created (recipient_user_id, notification_status_id, created_at),
  KEY ix_notifications_type (notification_type_id),
  KEY ix_notifications_status (notification_status_id),
  CONSTRAINT fk_notifications_recipient FOREIGN KEY (recipient_user_id) REFERENCES users (user_id) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT fk_notifications_type FOREIGN KEY (notification_type_id) REFERENCES notification_types (notification_type_id) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT fk_notifications_status FOREIGN KEY (notification_status_id) REFERENCES notification_statuses (notification_status_id) ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE announcements (
  announcement_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  author_user_id BIGINT UNSIGNED NOT NULL,
  title VARCHAR(200) NOT NULL,
  body TEXT NOT NULL,
  priority_level_id TINYINT UNSIGNED NOT NULL DEFAULT 2 COMMENT '2 = NORMAL',
  announcement_status_id TINYINT UNSIGNED NOT NULL DEFAULT 1 COMMENT '1 = DRAFT',
  is_pinned TINYINT(1) NOT NULL DEFAULT 0,
  publish_at DATETIME NULL,
  published_at DATETIME NULL,
  expires_at DATETIME NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (announcement_id),
  KEY ix_announcements_status_publish (announcement_status_id, publish_at),
  KEY ix_announcements_author (author_user_id),
  KEY ix_announcements_priority (priority_level_id),
  KEY ix_announcements_expires (expires_at),
  CONSTRAINT fk_announcements_author FOREIGN KEY (author_user_id) REFERENCES users (user_id) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT fk_announcements_priority FOREIGN KEY (priority_level_id) REFERENCES priority_levels (priority_level_id) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT fk_announcements_status FOREIGN KEY (announcement_status_id) REFERENCES announcement_statuses (announcement_status_id) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT chk_announcements_expiry CHECK (expires_at IS NULL OR publish_at IS NULL OR expires_at > publish_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- Targeting rule: no rows in a target table = "no restriction on that dimension".
-- Visible to a user when (no role rows OR user's role listed) AND (no dept rows OR user's dept listed).
CREATE TABLE announcement_target_roles (
  announcement_id BIGINT UNSIGNED NOT NULL,
  role_id TINYINT UNSIGNED NOT NULL,
  PRIMARY KEY (announcement_id, role_id),
  KEY ix_announcement_target_roles_role (role_id),
  CONSTRAINT fk_announcement_target_roles_announcement FOREIGN KEY (announcement_id) REFERENCES announcements (announcement_id) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT fk_announcement_target_roles_role FOREIGN KEY (role_id) REFERENCES roles (role_id) ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE announcement_target_departments (
  announcement_id BIGINT UNSIGNED NOT NULL,
  department_id INT UNSIGNED NOT NULL,
  PRIMARY KEY (announcement_id, department_id),
  KEY ix_announcement_target_departments_dept (department_id),
  CONSTRAINT fk_announcement_target_departments_announcement FOREIGN KEY (announcement_id) REFERENCES announcements (announcement_id) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT fk_announcement_target_departments_dept FOREIGN KEY (department_id) REFERENCES departments (department_id) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE announcement_attachments (
  announcement_id BIGINT UNSIGNED NOT NULL,
  file_id BIGINT UNSIGNED NOT NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (announcement_id, file_id),
  KEY ix_announcement_attachments_file (file_id),
  CONSTRAINT fk_announcement_attachments_announcement FOREIGN KEY (announcement_id) REFERENCES announcements (announcement_id) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT fk_announcement_attachments_file FOREIGN KEY (file_id) REFERENCES file_assets (file_id) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- ============================================================================
-- SECTION 13: STUDY MATERIALS
-- ============================================================================

CREATE TABLE study_materials (
  material_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  subject_id INT UNSIGNED NOT NULL,
  offering_id BIGINT UNSIGNED NULL COMMENT 'NULL = available for the subject in general',
  uploaded_by_user_id BIGINT UNSIGNED NOT NULL,
  resource_type_id TINYINT UNSIGNED NOT NULL,
  title VARCHAR(200) NOT NULL,
  description VARCHAR(1000) NULL,
  file_id BIGINT UNSIGNED NULL,
  external_url VARCHAR(1024) NULL,
  is_published TINYINT(1) NOT NULL DEFAULT 1,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (material_id),
  KEY ix_study_materials_subject (subject_id, is_published),
  KEY ix_study_materials_offering (offering_id, subject_id),
  KEY ix_study_materials_uploader (uploaded_by_user_id),
  KEY ix_study_materials_type (resource_type_id),
  KEY ix_study_materials_file (file_id),
  CONSTRAINT fk_study_materials_subject FOREIGN KEY (subject_id) REFERENCES subjects (subject_id) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT fk_study_materials_offering FOREIGN KEY (offering_id, subject_id) REFERENCES course_offerings (offering_id, subject_id) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT fk_study_materials_uploader FOREIGN KEY (uploaded_by_user_id) REFERENCES users (user_id) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT fk_study_materials_type FOREIGN KEY (resource_type_id) REFERENCES resource_types (resource_type_id) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT fk_study_materials_file FOREIGN KEY (file_id) REFERENCES file_assets (file_id) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT chk_study_materials_source CHECK (file_id IS NOT NULL OR external_url IS NOT NULL)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- ============================================================================
-- SECTION 14: CLUBS AND EVENTS
-- ============================================================================

CREATE TABLE clubs (
  club_id INT UNSIGNED NOT NULL AUTO_INCREMENT,
  name VARCHAR(150) NOT NULL,
  description TEXT NULL,
  department_id INT UNSIGNED NULL,
  faculty_coordinator_id BIGINT UNSIGNED NULL,
  logo VARCHAR(512) NULL,
  contact_email VARCHAR(255) NULL,
  is_active TINYINT(1) NOT NULL DEFAULT 1,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (club_id),
  UNIQUE KEY uq_clubs_name (name),
  KEY ix_clubs_department (department_id),
  KEY ix_clubs_coordinator (faculty_coordinator_id),
  CONSTRAINT fk_clubs_department FOREIGN KEY (department_id) REFERENCES departments (department_id) ON DELETE SET NULL ON UPDATE CASCADE,
  CONSTRAINT fk_clubs_coordinator FOREIGN KEY (faculty_coordinator_id) REFERENCES faculty_profiles (user_id) ON DELETE SET NULL ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE club_memberships (
  club_id INT UNSIGNED NOT NULL,
  user_id BIGINT UNSIGNED NOT NULL,
  club_member_role_id TINYINT UNSIGNED NOT NULL DEFAULT 1 COMMENT '1 = MEMBER',
  joined_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  left_at DATETIME NULL,
  PRIMARY KEY (club_id, user_id),
  KEY ix_club_memberships_user (user_id),
  KEY ix_club_memberships_role (club_member_role_id),
  CONSTRAINT fk_club_memberships_club FOREIGN KEY (club_id) REFERENCES clubs (club_id) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT fk_club_memberships_user FOREIGN KEY (user_id) REFERENCES users (user_id) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT fk_club_memberships_role FOREIGN KEY (club_member_role_id) REFERENCES club_member_roles (club_member_role_id) ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE events (
  event_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  club_id INT UNSIGNED NULL,
  department_id INT UNSIGNED NULL,
  organizer_user_id BIGINT UNSIGNED NOT NULL,
  event_category_id TINYINT UNSIGNED NOT NULL,
  title VARCHAR(200) NOT NULL,
  description TEXT NULL,
  venue VARCHAR(255) NULL,
  start_at DATETIME NOT NULL,
  end_at DATETIME NOT NULL,
  registration_deadline DATETIME NULL,
  max_participants INT UNSIGNED NULL,
  event_status_id TINYINT UNSIGNED NOT NULL DEFAULT 1 COMMENT '1 = UPCOMING',
  banner_image VARCHAR(512) NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (event_id),
  KEY ix_events_status_start (event_status_id, start_at),
  KEY ix_events_start (start_at),
  KEY ix_events_club (club_id),
  KEY ix_events_department (department_id),
  KEY ix_events_organizer (organizer_user_id),
  KEY ix_events_category (event_category_id),
  CONSTRAINT fk_events_club FOREIGN KEY (club_id) REFERENCES clubs (club_id) ON DELETE SET NULL ON UPDATE CASCADE,
  CONSTRAINT fk_events_department FOREIGN KEY (department_id) REFERENCES departments (department_id) ON DELETE SET NULL ON UPDATE CASCADE,
  CONSTRAINT fk_events_organizer FOREIGN KEY (organizer_user_id) REFERENCES users (user_id) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT fk_events_category FOREIGN KEY (event_category_id) REFERENCES event_categories (event_category_id) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT fk_events_status FOREIGN KEY (event_status_id) REFERENCES event_statuses (event_status_id) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT chk_events_dates CHECK (end_at > start_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE event_registrations (
  event_id BIGINT UNSIGNED NOT NULL,
  user_id BIGINT UNSIGNED NOT NULL,
  event_registration_status_id TINYINT UNSIGNED NOT NULL DEFAULT 1 COMMENT '1 = REGISTERED',
  registered_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (event_id, user_id),
  KEY ix_event_registrations_user (user_id),
  KEY ix_event_registrations_status (event_registration_status_id),
  CONSTRAINT fk_event_registrations_event FOREIGN KEY (event_id) REFERENCES events (event_id) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT fk_event_registrations_user FOREIGN KEY (user_id) REFERENCES users (user_id) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT fk_event_registrations_status FOREIGN KEY (event_registration_status_id) REFERENCES event_registration_statuses (event_registration_status_id) ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- ============================================================================
-- SECTION 15: INTERNSHIPS AND OPPORTUNITIES
-- ============================================================================

CREATE TABLE opportunities (
  opportunity_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  posted_by_user_id BIGINT UNSIGNED NOT NULL,
  opportunity_type_id TINYINT UNSIGNED NOT NULL,
  department_id INT UNSIGNED NULL COMMENT 'NULL = open to all departments',
  title VARCHAR(200) NOT NULL,
  company_name VARCHAR(200) NOT NULL,
  description TEXT NULL,
  eligibility_criteria TEXT NULL,
  location VARCHAR(200) NULL,
  is_remote TINYINT(1) NOT NULL DEFAULT 0,
  stipend_amount DECIMAL(12,2) NULL,
  currency CHAR(3) NOT NULL DEFAULT 'INR',
  duration_months TINYINT UNSIGNED NULL,
  apply_url VARCHAR(1024) NULL,
  application_deadline DATETIME NULL,
  is_active TINYINT(1) NOT NULL DEFAULT 1,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (opportunity_id),
  KEY ix_opportunities_active_deadline (is_active, application_deadline),
  KEY ix_opportunities_type (opportunity_type_id),
  KEY ix_opportunities_department (department_id),
  KEY ix_opportunities_poster (posted_by_user_id),
  KEY ix_opportunities_company (company_name),
  CONSTRAINT fk_opportunities_poster FOREIGN KEY (posted_by_user_id) REFERENCES users (user_id) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT fk_opportunities_type FOREIGN KEY (opportunity_type_id) REFERENCES opportunity_types (opportunity_type_id) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT fk_opportunities_department FOREIGN KEY (department_id) REFERENCES departments (department_id) ON DELETE SET NULL ON UPDATE CASCADE,
  CONSTRAINT chk_opportunities_stipend CHECK (stipend_amount IS NULL OR stipend_amount >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE internship_applications (
  application_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  opportunity_id BIGINT UNSIGNED NOT NULL,
  student_id BIGINT UNSIGNED NOT NULL,
  internship_application_status_id TINYINT UNSIGNED NOT NULL DEFAULT 1 COMMENT '1 = APPLIED',
  resume_file_id BIGINT UNSIGNED NULL,
  cover_letter TEXT NULL,
  applied_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  reviewed_by_user_id BIGINT UNSIGNED NULL,
  reviewed_at DATETIME NULL,
  remarks VARCHAR(500) NULL,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (application_id),
  UNIQUE KEY uq_internship_applications_opportunity_student (opportunity_id, student_id),
  KEY ix_internship_applications_student (student_id, internship_application_status_id),
  KEY ix_internship_applications_status (internship_application_status_id),
  KEY ix_internship_applications_resume (resume_file_id),
  KEY ix_internship_applications_reviewer (reviewed_by_user_id),
  CONSTRAINT fk_internship_applications_opportunity FOREIGN KEY (opportunity_id) REFERENCES opportunities (opportunity_id) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT fk_internship_applications_student FOREIGN KEY (student_id) REFERENCES student_profiles (user_id) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT fk_internship_applications_status FOREIGN KEY (internship_application_status_id) REFERENCES internship_application_statuses (internship_application_status_id) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT fk_internship_applications_resume FOREIGN KEY (resume_file_id) REFERENCES file_assets (file_id) ON DELETE SET NULL ON UPDATE CASCADE,
  CONSTRAINT fk_internship_applications_reviewer FOREIGN KEY (reviewed_by_user_id) REFERENCES users (user_id) ON DELETE SET NULL ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- ============================================================================
-- SECTION 16: AUDIT LOG (append-only by convention; also covers admin actions)
-- Actor identity is snapshotted so history survives user changes. actor_user_id is
-- SET NULL (never CASCADE) so log rows are never deleted with a user.
-- ============================================================================

CREATE TABLE audit_logs (
  audit_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  actor_user_id BIGINT UNSIGNED NULL COMMENT 'NULL for system/anonymous actions or after the user is removed',
  actor_email VARCHAR(255) NULL COMMENT 'Snapshot at time of action',
  actor_role_code VARCHAR(40) NULL COMMENT 'Snapshot at time of action',
  is_admin_action TINYINT(1) NOT NULL DEFAULT 0,
  action VARCHAR(100) NOT NULL COMMENT 'e.g. USER_APPROVED, LOGIN_FAILED, MARKS_UPDATED',
  entity_type VARCHAR(100) NULL,
  entity_id VARCHAR(64) NULL,
  description VARCHAR(500) NULL,
  old_values JSON NULL,
  new_values JSON NULL,
  ip_address VARCHAR(45) NULL,
  user_agent VARCHAR(512) NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (audit_id),
  KEY ix_audit_logs_actor (actor_user_id, created_at),
  KEY ix_audit_logs_entity (entity_type, entity_id),
  KEY ix_audit_logs_action (action, created_at),
  KEY ix_audit_logs_admin (is_admin_action, created_at),
  KEY ix_audit_logs_created (created_at),
  CONSTRAINT fk_audit_logs_actor FOREIGN KEY (actor_user_id) REFERENCES users (user_id) ON DELETE SET NULL ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- ============================================================================
-- SECTION 17: DEFERRED FOREIGN KEY AND VIEW
-- ============================================================================

ALTER TABLE departments
  ADD CONSTRAINT fk_departments_head FOREIGN KEY (head_faculty_id) REFERENCES faculty_profiles (user_id) ON DELETE SET NULL ON UPDATE CASCADE;

CREATE VIEW v_faculty_directory AS
SELECT
  u.user_id        AS faculty_user_id,
  u.name           AS faculty_name,
  u.email          AS email,
  u.phone          AS phone,
  u.profile_picture AS profile_picture,
  fp.faculty_number,
  fp.designation,
  fp.qualification,
  fp.research_interests,
  d.department_id,
  d.name           AS department_name,
  fc.building      AS cabin_building,
  fc.floor         AS cabin_floor,
  fc.room_number   AS cabin_room,
  fp.visiting_hours_note
FROM faculty_profiles fp
JOIN users u            ON u.user_id = fp.user_id
JOIN account_statuses s ON s.account_status_id = u.account_status_id AND s.code = 'ACTIVE'
JOIN departments d      ON d.department_id = fp.department_id
LEFT JOIN faculty_cabins fc ON fc.cabin_id = fp.cabin_id
WHERE fp.is_listed_in_directory = 1;
