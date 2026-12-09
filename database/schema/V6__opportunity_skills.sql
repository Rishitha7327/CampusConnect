CREATE TABLE opportunity_skills (
  opportunity_id BIGINT UNSIGNED NOT NULL,
  skill_name VARCHAR(80) NOT NULL,
  PRIMARY KEY (opportunity_id, skill_name),
  CONSTRAINT fk_opportunity_skills_opportunity
    FOREIGN KEY (opportunity_id) REFERENCES opportunities (opportunity_id)
    ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
