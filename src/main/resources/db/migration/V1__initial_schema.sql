CREATE TABLE `users` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `email` VARCHAR(254) NOT NULL,
    `full_name` VARCHAR(100) NOT NULL,
    `password_hash` VARCHAR(255) NOT NULL,
    `role` ENUM('ADMIN', 'COMPANY', 'STUDENT') NOT NULL,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_users_email` (`email`)
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `students` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `branch` VARCHAR(50) NULL,
    `cgpa` DECIMAL(4,2) NULL,
    `email` VARCHAR(150) NOT NULL,
    `full_name` VARCHAR(100) NOT NULL,
    `graduation_year` INT NULL,
    `phone` VARCHAR(15) NULL,
    PRIMARY KEY (`id`),
    UNIQUE KEY `UKe2rndfrsx22acpq2ty1caeuyw` (`email`)
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `companies` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `company_name` VARCHAR(150) NOT NULL,
    `created_at` DATETIME(6) NOT NULL,
    `description` VARCHAR(2000) NULL,
    `industry` VARCHAR(100) NOT NULL,
    `location` VARCHAR(150) NULL,
    `website` VARCHAR(255) NULL,
    PRIMARY KEY (`id`)
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `jobs` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `application_deadline` DATE NOT NULL,
    `created_at` DATETIME(6) NOT NULL,
    `description` TEXT NOT NULL,
    `job_type` ENUM('FULL_TIME', 'INTERNSHIP', 'PART_TIME') NOT NULL,
    `location` VARCHAR(150) NOT NULL,
    `minimum_cgpa` DECIMAL(4,2) NULL,
    `required_skills` TEXT NULL,
    `salary_max` DECIMAL(12,2) NULL,
    `salary_min` DECIMAL(12,2) NULL,
    `status` ENUM('CLOSED', 'OPEN') NOT NULL,
    `title` VARCHAR(200) NOT NULL,
    `company_id` BIGINT NOT NULL,
    PRIMARY KEY (`id`),
    KEY `fk_jobs_company` (`company_id`),
    CONSTRAINT `fk_jobs_company`
        FOREIGN KEY (`company_id`)
        REFERENCES `companies` (`id`)
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_0900_ai_ci;
