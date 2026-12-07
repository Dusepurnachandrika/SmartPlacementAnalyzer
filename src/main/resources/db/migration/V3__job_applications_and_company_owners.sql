ALTER TABLE `companies`
    ADD COLUMN `user_id` BIGINT NULL,
    ADD CONSTRAINT `uk_companies_user_id` UNIQUE (`user_id`),
    ADD CONSTRAINT `fk_companies_user`
        FOREIGN KEY (`user_id`)
        REFERENCES `users` (`id`);

CREATE TABLE `applications` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `applied_at` DATETIME(6) NOT NULL,
    `updated_at` DATETIME(6) NOT NULL,
    `status` VARCHAR(20) NOT NULL,
    `student_id` BIGINT NOT NULL,
    `job_id` BIGINT NOT NULL,
    PRIMARY KEY (`id`),
    CONSTRAINT `uk_applications_student_job` UNIQUE (`student_id`, `job_id`),
    KEY `idx_applications_job_id` (`job_id`),
    CONSTRAINT `fk_applications_student`
        FOREIGN KEY (`student_id`)
        REFERENCES `students` (`id`),
    CONSTRAINT `fk_applications_job`
        FOREIGN KEY (`job_id`)
        REFERENCES `jobs` (`id`)
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_0900_ai_ci;
