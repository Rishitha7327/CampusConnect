-- ============================================================================
-- CampusConnect 2.0 - post-migration verification (READ-ONLY; only SELECTs)
-- Run against campusconnect_v2_dev after V1, V2, V3, V4 and V5 are applied.
--   mysql -u <user> -p campusconnect_v2_dev < verify_schema.sql
-- ============================================================================

-- 0) Safety: confirm we are looking at the right database.
SELECT DATABASE() AS connected_database,
       IF(DATABASE() = 'campusconnect_v2_dev', 'OK', 'WRONG DATABASE - STOP') AS check_result;

-- 1) Table count (expected 77 application tables; Flyway adds flyway_schema_history).
SELECT COUNT(*) AS application_tables,
       IF(COUNT(*) = 77, 'OK', 'UNEXPECTED') AS check_result
FROM information_schema.tables
WHERE table_schema = DATABASE() AND table_type = 'BASE TABLE'
  AND table_name <> 'flyway_schema_history';

-- V3 and V4 add validated profile-photo stores.
SELECT COUNT(*) AS profile_photo_tables,
       IF(COUNT(*) = 2, 'OK', 'UNEXPECTED') AS check_result
FROM information_schema.tables
WHERE table_schema = DATABASE()
  AND table_name IN ('student_profile_pictures', 'faculty_profile_pictures');

SELECT COUNT(*) AS student_personal_columns,
       IF(COUNT(*) = 2, 'OK', 'UNEXPECTED') AS check_result
FROM information_schema.columns
WHERE table_schema = DATABASE() AND table_name = 'users'
  AND column_name IN ('date_of_birth', 'address');

SELECT COUNT(*) AS faculty_professional_columns,
       IF(COUNT(*) = 2, 'OK', 'UNEXPECTED') AS check_result
FROM information_schema.columns
WHERE table_schema = DATABASE() AND table_name = 'faculty_profiles'
  AND column_name IN ('professional_experience', 'is_active');

-- 2) Storage engine and collation (expected: 0 rows = all InnoDB / utf8mb4_0900_ai_ci).
SELECT table_name, engine, table_collation
FROM information_schema.tables
WHERE table_schema = DATABASE() AND table_type = 'BASE TABLE'
  AND table_name <> 'flyway_schema_history'
  AND (engine <> 'InnoDB' OR table_collation <> 'utf8mb4_0900_ai_ci');

-- 3) Tables without a primary key (expected: 0 rows).
SELECT t.table_name AS table_without_primary_key
FROM information_schema.tables t
LEFT JOIN information_schema.table_constraints c
  ON c.table_schema = t.table_schema AND c.table_name = t.table_name AND c.constraint_type = 'PRIMARY KEY'
WHERE t.table_schema = DATABASE() AND t.table_type = 'BASE TABLE'
  AND t.table_name <> 'flyway_schema_history' AND c.constraint_name IS NULL;

-- 4) Constraint totals.
SELECT constraint_type, COUNT(*) AS total
FROM information_schema.table_constraints
WHERE table_schema = DATABASE() AND table_name <> 'flyway_schema_history'
GROUP BY constraint_type;

-- 5) Check constraints.
SELECT COUNT(*) AS check_constraints FROM information_schema.check_constraints WHERE constraint_schema = DATABASE();

-- 6) Foreign keys whose child columns have no supporting index (expected: 0 rows).
SELECT k.table_name, k.constraint_name
FROM information_schema.key_column_usage k
WHERE k.table_schema = DATABASE() AND k.referenced_table_name IS NOT NULL AND k.ordinal_position = 1
  AND NOT EXISTS (
    SELECT 1 FROM information_schema.statistics s
    WHERE s.table_schema = k.table_schema AND s.table_name = k.table_name
      AND s.column_name = k.column_name AND s.seq_in_index = 1);

-- 7) Secondary index count.
SELECT COUNT(DISTINCT table_name, index_name) AS non_primary_indexes
FROM information_schema.statistics
WHERE table_schema = DATABASE() AND index_name <> 'PRIMARY' AND table_name <> 'flyway_schema_history';

-- 8) Referential actions in use.
SELECT delete_rule, update_rule, COUNT(*) AS foreign_keys
FROM information_schema.referential_constraints
WHERE constraint_schema = DATABASE()
GROUP BY delete_rule, update_rule ORDER BY foreign_keys DESC;

-- 9) Reference data row counts (every lookup table must be non-empty).
SELECT 'roles' AS lookup_table, COUNT(*) AS row_count FROM roles
UNION ALL SELECT 'account_statuses', COUNT(*) FROM account_statuses
UNION ALL SELECT 'attendance_statuses', COUNT(*) FROM attendance_statuses
UNION ALL SELECT 'correction_request_statuses', COUNT(*) FROM correction_request_statuses
UNION ALL SELECT 'meeting_statuses', COUNT(*) FROM meeting_statuses
UNION ALL SELECT 'assignment_statuses', COUNT(*) FROM assignment_statuses
UNION ALL SELECT 'submission_statuses', COUNT(*) FROM submission_statuses
UNION ALL SELECT 'notification_statuses', COUNT(*) FROM notification_statuses
UNION ALL SELECT 'announcement_statuses', COUNT(*) FROM announcement_statuses
UNION ALL SELECT 'internship_application_statuses', COUNT(*) FROM internship_application_statuses
UNION ALL SELECT 'event_statuses', COUNT(*) FROM event_statuses
UNION ALL SELECT 'enrollment_statuses', COUNT(*) FROM enrollment_statuses
UNION ALL SELECT 'exam_types', COUNT(*) FROM exam_types
UNION ALL SELECT 'subject_types', COUNT(*) FROM subject_types
UNION ALL SELECT 'program_levels', COUNT(*) FROM program_levels
UNION ALL SELECT 'term_types', COUNT(*) FROM term_types
UNION ALL SELECT 'room_types', COUNT(*) FROM room_types
UNION ALL SELECT 'notification_types', COUNT(*) FROM notification_types
UNION ALL SELECT 'priority_levels', COUNT(*) FROM priority_levels
UNION ALL SELECT 'resource_types', COUNT(*) FROM resource_types
UNION ALL SELECT 'opportunity_types', COUNT(*) FROM opportunity_types
UNION ALL SELECT 'club_member_roles', COUNT(*) FROM club_member_roles
UNION ALL SELECT 'event_categories', COUNT(*) FROM event_categories
UNION ALL SELECT 'event_registration_statuses', COUNT(*) FROM event_registration_statuses
UNION ALL SELECT 'token_types', COUNT(*) FROM token_types;

-- 10) Role ids must be 1/2/3 (profile tables depend on them).
SELECT role_id, code,
       IF((role_id, code) IN ((1,'ADMIN'),(2,'FACULTY'),(3,'STUDENT')), 'OK', 'MISMATCH') AS check_result
FROM roles ORDER BY role_id;

-- 11) No accounts created (expected: all 0).
SELECT (SELECT COUNT(*) FROM users) AS users,
       (SELECT COUNT(*) FROM admin_profiles) AS admin_profiles,
       (SELECT COUNT(*) FROM faculty_profiles) AS faculty_profiles,
       (SELECT COUNT(*) FROM student_profiles) AS student_profiles;

-- 12) The directory view resolves (expected: 0 rows on a fresh database, no error).
SELECT COUNT(*) AS directory_rows FROM v_faculty_directory;
