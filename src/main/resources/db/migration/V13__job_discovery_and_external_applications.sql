ALTER TABLE `companies`
    ADD COLUMN `company_category` ENUM('PRODUCT_BASED', 'SERVICE_BASED', 'UNKNOWN')
        NOT NULL DEFAULT 'UNKNOWN';

ALTER TABLE `jobs`
    ADD COLUMN `opportunity_type` ENUM('JOB', 'INTERNSHIP') NOT NULL DEFAULT 'JOB',
    ADD COLUMN `work_mode` ENUM('REMOTE', 'HYBRID', 'ONSITE') NULL,
    ADD COLUMN `experience_requirement` ENUM('ANY', 'FRESHER', 'EXPERIENCED')
        NOT NULL DEFAULT 'ANY',
    ADD COLUMN `internship_duration` VARCHAR(100) NULL,
    ADD COLUMN `stipend_amount` DECIMAL(12, 2) NULL,
    ADD COLUMN `stipend_currency` VARCHAR(3) NULL,
    ADD COLUMN `eligibility` TEXT NULL;

UPDATE `jobs`
SET `opportunity_type` = 'INTERNSHIP'
WHERE `job_type` = 'INTERNSHIP';

ALTER TABLE `applications`
    MODIFY COLUMN `job_id` BIGINT NULL,
    ADD COLUMN `source` ENUM(
        'INTERNAL', 'NAUKRI', 'LINKEDIN', 'INDEED', 'FOUNDIT', 'GLASSDOOR',
        'INTERNSHALA', 'WELLFOUND', 'CUTSHORT', 'TIMESJOBS', 'SHINE', 'OTHER'
    ) NOT NULL DEFAULT 'INTERNAL',
    ADD COLUMN `external_company_name` VARCHAR(150) NULL,
    ADD COLUMN `external_job_title` VARCHAR(200) NULL,
    ADD COLUMN `application_url` VARCHAR(2048) NULL,
    ADD COLUMN `external_url_hash` CHAR(64) NULL,
    ADD COLUMN `notes` TEXT NULL,
    ADD COLUMN `follow_up_date` DATE NULL,
    ADD CONSTRAINT `uk_applications_student_external_url`
        UNIQUE (`student_id`, `external_url_hash`);