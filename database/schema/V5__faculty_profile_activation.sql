-- Add profile activation without changing existing faculty profile data.
ALTER TABLE faculty_profiles
  ADD COLUMN is_active TINYINT(1) NOT NULL DEFAULT 1 AFTER is_listed_in_directory,
  ADD CONSTRAINT chk_faculty_profiles_is_active CHECK (is_active IN (0, 1));
