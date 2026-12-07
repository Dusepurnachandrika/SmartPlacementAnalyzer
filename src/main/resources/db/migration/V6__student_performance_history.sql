CREATE TABLE `application_status_history` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `application_id` BIGINT NOT NULL,
    `from_status` VARCHAR(20) NULL,
    `to_status` VARCHAR(20) NOT NULL,
    `changed_at` DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    `actor_user_id` BIGINT NULL,
    PRIMARY KEY (`id`),
    CONSTRAINT `fk_application_status_history_application`
        FOREIGN KEY (`application_id`)
        REFERENCES `applications` (`id`),
    CONSTRAINT `fk_application_status_history_actor`
        FOREIGN KEY (`actor_user_id`)
        REFERENCES `users` (`id`),
    CONSTRAINT `ck_application_status_history_from_status`
        CHECK (`from_status` IS NULL
            OR `from_status` IN ('PENDING', 'SHORTLISTED', 'REJECTED', 'WITHDRAWN')),
    CONSTRAINT `ck_application_status_history_to_status`
        CHECK (`to_status` IN ('PENDING', 'SHORTLISTED', 'REJECTED', 'WITHDRAWN')),
    KEY `idx_application_status_history_application_changed_at`
        (`application_id`, `changed_at`, `id`),
    KEY `idx_application_status_history_actor_user_id` (`actor_user_id`)
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `student_learning_progress_history` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `student_id` BIGINT NOT NULL,
    `skill_name` VARCHAR(80) NOT NULL,
    `normalized_skill_name` VARCHAR(80) NOT NULL,
    `from_status` VARCHAR(20) NULL,
    `to_status` VARCHAR(20) NOT NULL,
    `changed_at` DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    `actor_user_id` BIGINT NULL,
    PRIMARY KEY (`id`),
    CONSTRAINT `fk_student_learning_progress_history_student`
        FOREIGN KEY (`student_id`)
        REFERENCES `students` (`id`),
    CONSTRAINT `fk_student_learning_progress_history_actor`
        FOREIGN KEY (`actor_user_id`)
        REFERENCES `users` (`id`),
    CONSTRAINT `ck_student_learning_progress_history_from_status`
        CHECK (`from_status` IS NULL
            OR `from_status` IN ('NOT_STARTED', 'IN_PROGRESS', 'COMPLETED')),
    CONSTRAINT `ck_student_learning_progress_history_to_status`
        CHECK (`to_status` IN ('NOT_STARTED', 'IN_PROGRESS', 'COMPLETED')),
    KEY `idx_student_learning_progress_history_student_changed_at`
        (`student_id`, `changed_at`, `id`),
    KEY `idx_student_learning_progress_history_student_skill_changed_at`
        (`student_id`, `normalized_skill_name`, `changed_at`, `id`),
    KEY `idx_student_learning_progress_history_actor_user_id` (`actor_user_id`)
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_0900_ai_ci;
