CREATE TABLE `student_learning_progress` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `student_id` BIGINT NOT NULL,
    `skill_name` VARCHAR(80) NOT NULL,
    `normalized_skill_name` VARCHAR(80) NOT NULL,
    `progress_status` VARCHAR(20) NOT NULL,
    `created_at` DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    `updated_at` DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6)
        ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (`id`),
    CONSTRAINT `uk_student_learning_progress_student_skill`
        UNIQUE (`student_id`, `normalized_skill_name`),
    CONSTRAINT `fk_student_learning_progress_student`
        FOREIGN KEY (`student_id`)
        REFERENCES `students` (`id`),
    CONSTRAINT `ck_student_learning_progress_status`
        CHECK (`progress_status` IN ('NOT_STARTED', 'IN_PROGRESS', 'COMPLETED'))
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_0900_ai_ci;
