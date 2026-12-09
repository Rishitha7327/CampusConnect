-- Additive Faculty Directory profile management changes.
ALTER TABLE faculty_profiles
  ADD COLUMN professional_experience TEXT NULL AFTER bio;

CREATE TABLE faculty_profile_pictures (
  user_id BIGINT UNSIGNED NOT NULL,
  media_type VARCHAR(32) NOT NULL,
  image_data MEDIUMBLOB NOT NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (user_id),
  CONSTRAINT fk_faculty_profile_pictures_profile
    FOREIGN KEY (user_id) REFERENCES faculty_profiles (user_id)
    ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT chk_faculty_profile_pictures_media_type
    CHECK (media_type IN ('image/jpeg', 'image/png'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
