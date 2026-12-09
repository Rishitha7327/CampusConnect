-- ============================================================================
-- CampusConnect 2.0 - database creation (run MANUALLY, once; NOT a Flyway migration)
-- Creates ONLY campusconnect_v2_dev. Contains no DROP / TRUNCATE / ALTER / USE of any
-- other database, and uses IF NOT EXISTS so it can never overwrite an existing one.
-- ============================================================================

-- 1) INSPECT the connection first (read-only). Confirm host, port, version and user.
SELECT @@hostname AS host, @@port AS port, @@version AS mysql_version,
       CURRENT_USER() AS connected_as, DATABASE() AS currently_selected_db;

-- 2) See what already exists with a similar name (read-only).
SHOW DATABASES LIKE 'campusconnect%';

-- 3) Create the target database (no-op if it already exists).
CREATE DATABASE IF NOT EXISTS campusconnect_v2_dev
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_0900_ai_ci;

-- 4) Confirm.
SELECT schema_name, default_character_set_name, default_collation_name
FROM information_schema.schemata
WHERE schema_name = 'campusconnect_v2_dev';
