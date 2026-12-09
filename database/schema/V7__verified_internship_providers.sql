-- Additive migration for verified external internship providers and application mode tracking.
ALTER TABLE opportunities
    ADD COLUMN source_name VARCHAR(80) NOT NULL DEFAULT 'CAMPUS_ADMIN' AFTER apply_url,
    ADD COLUMN external_id VARCHAR(255) NULL AFTER source_name,
    ADD COLUMN source_url VARCHAR(1024) NULL AFTER external_id,
    ADD COLUMN company_logo_url VARCHAR(1024) NULL AFTER source_url,
    ADD COLUMN work_mode VARCHAR(20) NULL AFTER is_remote,
    ADD COLUMN stipend_text VARCHAR(160) NULL AFTER currency,
    ADD COLUMN is_paid TINYINT(1) NULL AFTER stipend_text,
    ADD COLUMN published_at DATETIME NULL AFTER apply_url,
    ADD COLUMN last_verified_at DATETIME NULL AFTER published_at,
    ADD COLUMN is_verified TINYINT(1) NOT NULL DEFAULT 1 AFTER last_verified_at,
    ADD COLUMN admin_confirmed TINYINT(1) NOT NULL DEFAULT 1 AFTER is_verified,
    ADD UNIQUE KEY uq_opportunities_source_external (source_name, external_id),
    ADD KEY idx_opportunities_source_verified (source_name, is_verified, is_active);

ALTER TABLE internship_applications
    ADD COLUMN application_mode VARCHAR(20) NOT NULL DEFAULT 'INTERNAL' AFTER cover_letter,
    ADD COLUMN external_confirmed_at DATETIME NULL AFTER application_mode;
