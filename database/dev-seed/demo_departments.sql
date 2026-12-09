-- DEMO ONLY. This is not a migration or production seed.
-- Run manually only against campusconnect_v2_dev when the departments table
-- contains no real department records. The labels below are placeholders, not
-- claims about the university.
--
-- Example from the project root in Windows PowerShell:
--   cmd /c "mysql --database=campusconnect_v2_dev < database\dev-seed\demo_departments.sql"
--
-- The procedure checks the selected database and refuses to mix sample rows
-- with any non-demo department records. INSERT IGNORE makes reruns safe.

DELIMITER $$

CREATE PROCEDURE seed_campusconnect_demo_departments()
BEGIN
    IF COALESCE(DATABASE(), '') <> 'campusconnect_v2_dev' THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'Demo departments may only be seeded into campusconnect_v2_dev.';
    END IF;

    IF EXISTS (
        SELECT 1
        FROM departments
        WHERE code NOT LIKE 'DEMO-%'
           OR name NOT LIKE 'DEMO ONLY - %'
    ) THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'Refusing to mix demo departments with non-demo department records.';
    END IF;

    INSERT IGNORE INTO departments (code, name, description, is_active) VALUES
        ('DEMO-A', 'DEMO ONLY - Department A', 'Placeholder sample data; replace before a real demonstration.', 1),
        ('DEMO-B', 'DEMO ONLY - Department B', 'Placeholder sample data; replace before a real demonstration.', 1),
        ('DEMO-C', 'DEMO ONLY - Department C', 'Placeholder sample data; replace before a real demonstration.', 1);
END$$

DELIMITER ;

CALL seed_campusconnect_demo_departments();
DROP PROCEDURE seed_campusconnect_demo_departments;
