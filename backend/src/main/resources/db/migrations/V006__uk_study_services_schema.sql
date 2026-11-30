-- =============================================================================
-- Migration V006: Milestone 7 UK Study Services Schema
-- Forward-only, idempotent migration preserving existing M1-M6 tables and data.
-- =============================================================================

CREATE TABLE IF NOT EXISTS universities (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    name VARCHAR(180) NOT NULL,
    city VARCHAR(100) NOT NULL,
    region VARCHAR(100) NULL,
    country VARCHAR(60) NOT NULL DEFAULT 'UK',
    official_source_url VARCHAR(500) NOT NULL,
    overview TEXT NULL,
    entry_requirements_summary TEXT NULL,
    tuition_range_gbp VARCHAR(120) NULL,
    status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE',
    last_verified_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_universities_name (name),
    KEY idx_universities_status_city (status, city),
    KEY idx_universities_country_status (country, status),
    CONSTRAINT chk_universities_status CHECK (status IN ('ACTIVE', 'INACTIVE'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS courses (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    university_id BIGINT UNSIGNED NOT NULL,
    course_name VARCHAR(200) NOT NULL,
    degree_level VARCHAR(10) NOT NULL,
    subject_area VARCHAR(120) NOT NULL,
    duration VARCHAR(60) NOT NULL,
    intake_months VARCHAR(120) NOT NULL,
    tuition_fee_gbp DECIMAL(12, 2) NULL,
    ielts_requirement VARCHAR(80) NULL,
    academic_requirement TEXT NULL,
    official_source_url VARCHAR(500) NOT NULL,
    status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE',
    last_verified_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_courses_univ_status_degree (university_id, status, degree_level),
    KEY idx_courses_degree_subject_status (degree_level, subject_area, status),
    KEY idx_courses_status_name (status, course_name),
    CONSTRAINT fk_courses_university FOREIGN KEY (university_id) REFERENCES universities (id) ON DELETE CASCADE,
    CONSTRAINT chk_courses_degree_level CHECK (degree_level IN ('BSC', 'MSC')),
    CONSTRAINT chk_courses_tuition_fee CHECK (tuition_fee_gbp IS NULL OR tuition_fee_gbp >= 0),
    CONSTRAINT chk_courses_status CHECK (status IN ('ACTIVE', 'INACTIVE'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS scholarships (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    university_id BIGINT UNSIGNED NULL,
    title VARCHAR(200) NOT NULL,
    provider VARCHAR(160) NOT NULL,
    degree_level VARCHAR(10) NOT NULL DEFAULT 'BOTH',
    funding_type VARCHAR(120) NOT NULL,
    amount_summary VARCHAR(180) NOT NULL,
    eligibility_summary TEXT NULL,
    application_deadline DATE NULL,
    official_source_url VARCHAR(500) NOT NULL,
    status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE',
    last_verified_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_scholarships_status_degree_deadline (status, degree_level, application_deadline),
    KEY idx_scholarships_univ_status (university_id, status),
    CONSTRAINT fk_scholarships_university FOREIGN KEY (university_id) REFERENCES universities (id) ON DELETE SET NULL,
    CONSTRAINT chk_scholarships_degree_level CHECK (degree_level IN ('BSC', 'MSC', 'BOTH')),
    CONSTRAINT chk_scholarships_status CHECK (status IN ('ACTIVE', 'INACTIVE'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS visa_checklist_templates (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    item_key VARCHAR(64) NOT NULL,
    item_title VARCHAR(180) NOT NULL,
    category VARCHAR(64) NOT NULL,
    description TEXT NULL,
    official_guidance_url VARCHAR(500) NOT NULL,
    is_required TINYINT(1) NOT NULL DEFAULT 1,
    display_order INT NOT NULL DEFAULT 1,
    status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_visa_tpl_item_key (item_key),
    KEY idx_visa_tpl_status_order (status, display_order, id),
    CONSTRAINT chk_visa_tpl_status CHECK (status IN ('ACTIVE', 'INACTIVE'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS application_visa_checklists (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    application_id BIGINT UNSIGNED NOT NULL,
    template_id BIGINT UNSIGNED NULL,
    item_title VARCHAR(180) NOT NULL,
    category VARCHAR(64) NOT NULL,
    description TEXT NULL,
    official_guidance_url VARCHAR(500) NOT NULL,
    is_required TINYINT(1) NOT NULL DEFAULT 1,
    display_order INT NOT NULL DEFAULT 1,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    student_notes VARCHAR(1000) NULL,
    consultant_notes VARCHAR(1000) NULL,
    updated_by_user_id BIGINT UNSIGNED NULL,
    verified_by_user_id BIGINT UNSIGNED NULL,
    verified_at TIMESTAMP NULL DEFAULT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_app_visa_template (application_id, template_id),
    KEY idx_app_visa_app_order (application_id, display_order, id),
    KEY idx_app_visa_status (application_id, status),
    CONSTRAINT fk_app_visa_application FOREIGN KEY (application_id) REFERENCES applications (id) ON DELETE CASCADE,
    CONSTRAINT fk_app_visa_template FOREIGN KEY (template_id) REFERENCES visa_checklist_templates (id) ON DELETE SET NULL,
    CONSTRAINT fk_app_visa_updated_by FOREIGN KEY (updated_by_user_id) REFERENCES users (id) ON DELETE SET NULL,
    CONSTRAINT fk_app_visa_verified_by FOREIGN KEY (verified_by_user_id) REFERENCES users (id) ON DELETE SET NULL,
    CONSTRAINT chk_app_visa_status CHECK (status IN ('PENDING', 'IN_PROGRESS', 'SUBMITTED', 'VERIFIED', 'NOT_APPLICABLE'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS accommodation_guides (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    title VARCHAR(180) NOT NULL,
    city_or_region VARCHAR(100) NOT NULL,
    accommodation_type VARCHAR(32) NOT NULL,
    summary VARCHAR(500) NOT NULL,
    guidance_content TEXT NOT NULL,
    estimated_weekly_cost_gbp VARCHAR(100) NULL,
    official_source_url VARCHAR(500) NOT NULL,
    status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE',
    last_verified_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_accom_status_city_type (status, city_or_region, accommodation_type),
    CONSTRAINT chk_accom_type CHECK (accommodation_type IN ('UNIVERSITY_HALLS', 'PRIVATE_PBSA', 'SHARED_HOUSING', 'GENERAL_GUIDE')),
    CONSTRAINT chk_accom_status CHECK (status IN ('ACTIVE', 'INACTIVE'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS consultations (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    student_id BIGINT UNSIGNED NOT NULL,
    consultant_id BIGINT UNSIGNED NULL,
    application_id BIGINT UNSIGNED NULL,
    topic VARCHAR(200) NOT NULL,
    preferred_date DATE NOT NULL,
    preferred_time_slot VARCHAR(40) NOT NULL,
    mode VARCHAR(16) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'REQUESTED',
    student_notes VARCHAR(1000) NULL,
    consultant_notes VARCHAR(1000) NULL,
    meeting_link VARCHAR(500) NULL,
    location_details VARCHAR(240) NULL,
    updated_by_user_id BIGINT UNSIGNED NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_consultations_student_date (student_id, preferred_date, status),
    KEY idx_consultations_consultant_status (consultant_id, status, preferred_date),
    KEY idx_consultations_status_date (status, preferred_date),
    KEY idx_consultations_application (application_id),
    CONSTRAINT fk_consultations_student FOREIGN KEY (student_id) REFERENCES users (id) ON DELETE RESTRICT,
    CONSTRAINT fk_consultations_consultant FOREIGN KEY (consultant_id) REFERENCES users (id) ON DELETE SET NULL,
    CONSTRAINT fk_consultations_application FOREIGN KEY (application_id) REFERENCES applications (id) ON DELETE SET NULL,
    CONSTRAINT fk_consultations_updated_by FOREIGN KEY (updated_by_user_id) REFERENCES users (id) ON DELETE SET NULL,
    CONSTRAINT chk_consultations_mode CHECK (mode IN ('ONLINE', 'IN_PERSON')),
    CONSTRAINT chk_consultations_status CHECK (status IN ('REQUESTED', 'CONFIRMED', 'RESCHEDULED', 'COMPLETED', 'CANCELLED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT INTO visa_checklist_templates (
    item_key,
    item_title,
    category,
    description,
    official_guidance_url,
    is_required,
    display_order,
    status
) VALUES
    (
        'VALID_PASSPORT',
        'Valid Passport or Travel Document',
        'Identity & Passport',
        'Current passport with at least one blank page for visa/entry clearance where applicable. Must match the passport details recorded on your CAS.',
        'https://www.gov.uk/student-visa/documents-you-must-provide',
        1,
        1,
        'ACTIVE'
    ),
    (
        'CAS_STATEMENT',
        'Confirmation of Acceptance for Studies (CAS)',
        'CAS & Admission',
        'Official CAS reference number issued by your licensed UK Student Sponsor university after fulfilling offer conditions and paying any required deposit.',
        'https://www.gov.uk/student-visa/course',
        1,
        2,
        'ACTIVE'
    ),
    (
        'ACADEMIC_EVIDENCE',
        'Academic Qualifications & Transcripts Listed on CAS',
        'CAS & Admission',
        'Original degree certificates, mark sheets, or academic transcripts explicitly referenced as used to obtain your offer in the CAS statement.',
        'https://www.gov.uk/student-visa/documents-you-must-provide',
        1,
        3,
        'ACTIVE'
    ),
    (
        'ENGLISH_PROFICIENCY',
        'English Language Proficiency Evidence',
        'CAS & Admission',
        'Approved SELT (such as IELTS for UKVI) or sponsor-assessed English proficiency confirmation as stated on your CAS.',
        'https://www.gov.uk/student-visa/knowledge-of-english',
        1,
        4,
        'ACTIVE'
    ),
    (
        'FINANCIAL_MAINTENANCE',
        'Proof of Financial Evidence (28-Day Rule)',
        'Financial Evidence',
        'Bank statements or approved education loan/sponsor letters showing required tuition balance plus UKVI living costs held continuously for at least 28 consecutive days (dated within 31 days of application).',
        'https://www.gov.uk/student-visa/money',
        1,
        5,
        'ACTIVE'
    ),
    (
        'TB_TEST_CERTIFICATE',
        'Tuberculosis (TB) Test Certificate (Bangladesh)',
        'Health & TB Test',
        'Valid TB clearance certificate from a UKVI-approved clinic in Bangladesh (required for courses longer than 6 months).',
        'https://www.gov.uk/tb-test-visa/countries-where-you-need-a-tb-test-to-enter-the-uk',
        1,
        6,
        'ACTIVE'
    ),
    (
        'ATAS_CERTIFICATE',
        'ATAS Certificate (If Applicable)',
        'CAS & Admission',
        'Academic Technology Approval Scheme clearance certificate if your postgraduate or research subject requires ATAS under UK FCDO rules.',
        'https://www.gov.uk/guidance/academic-technology-approval-scheme',
        0,
        7,
        'ACTIVE'
    ),
    (
        'PARENTAL_FINANCIAL_CONSENT',
        'Parental Consent & Financial Relationship Proof (If Applicable)',
        'Identity & Passport',
        'Birth certificate and signed parental consent letter when relying on parents'' bank funds or applying under age 18.',
        'https://www.gov.uk/student-visa/documents-you-must-provide',
        0,
        8,
        'ACTIVE'
    ),
    (
        'IHS_AND_VISA_FEE',
        'Immigration Health Surcharge (IHS) & Visa Fee Readiness',
        'Visa Application & IHS',
        'Prepared international payment card/funds for the UKVI Student Visa fee and mandatory Immigration Health Surcharge (IHS) covering your full course duration.',
        'https://www.gov.uk/healthcare-immigration-application',
        1,
        9,
        'ACTIVE'
    ),
    (
        'UKVI_APPLICATION_BIOMETRICS',
        'Online UKVI Visa Form & Biometrics / Identity Verification',
        'Visa Application & IHS',
        'Completed GOV.UK online Student Visa application form and booked VFS Global biometrics / UK Immigration ID Check verification.',
        'https://www.gov.uk/student-visa/apply',
        1,
        10,
        'ACTIVE'
    )
ON DUPLICATE KEY UPDATE
    item_title = VALUES(item_title),
    category = VALUES(category),
    description = VALUES(description),
    official_guidance_url = VALUES(official_guidance_url),
    is_required = VALUES(is_required),
    display_order = VALUES(display_order);

INSERT INTO system_metadata (meta_key, meta_value)
VALUES ('platform.milestone', '7')
ON DUPLICATE KEY UPDATE
    meta_value = VALUES(meta_value);
