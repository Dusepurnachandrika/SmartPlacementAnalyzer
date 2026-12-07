ALTER TABLE `students`
    ADD COLUMN `user_id` BIGINT NULL,
    ADD CONSTRAINT `uk_students_user_id` UNIQUE (`user_id`),
    ADD CONSTRAINT `fk_students_user`
        FOREIGN KEY (`user_id`)
        REFERENCES `users` (`id`)
        ON DELETE RESTRICT;
