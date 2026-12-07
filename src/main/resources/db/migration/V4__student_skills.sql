CREATE TABLE `skills` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `name` VARCHAR(80) NOT NULL,
    PRIMARY KEY (`id`),
    CONSTRAINT `uk_skills_name` UNIQUE (`name`)
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `student_skills` (
    `student_id` BIGINT NOT NULL,
    `skill_id` BIGINT NOT NULL,
    PRIMARY KEY (`student_id`, `skill_id`),
    KEY `idx_student_skills_skill_id` (`skill_id`),
    CONSTRAINT `fk_student_skills_student`
        FOREIGN KEY (`student_id`)
        REFERENCES `students` (`id`),
    CONSTRAINT `fk_student_skills_skill`
        FOREIGN KEY (`skill_id`)
        REFERENCES `skills` (`id`)
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_0900_ai_ci;
