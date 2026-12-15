CREATE TABLE `coding_problem_test_cases` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `problem_id` BIGINT NOT NULL,
    `test_order` INT NOT NULL,
    `stdin` TEXT NOT NULL,
    `expected_output` TEXT NOT NULL,
    `is_hidden` BOOLEAN NOT NULL DEFAULT TRUE,
    PRIMARY KEY (`id`),
    CONSTRAINT `uk_coding_problem_test_cases_order`
        UNIQUE (`problem_id`, `test_order`),
    CONSTRAINT `ck_coding_problem_test_cases_order`
        CHECK (`test_order` > 0),
    CONSTRAINT `fk_coding_problem_test_cases_problem`
        FOREIGN KEY (`problem_id`) REFERENCES `coding_problems` (`id`)
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `coding_submissions` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `student_id` BIGINT NOT NULL,
    `problem_id` BIGINT NOT NULL,
    `language` VARCHAR(12) NOT NULL,
    `source_code` TEXT NOT NULL,
    `verdict` VARCHAR(24) NOT NULL,
    `passed_test_cases` INT NOT NULL,
    `total_test_cases` INT NOT NULL,
    `stdout` TEXT NULL,
    `stderr` TEXT NULL,
    `compile_output` TEXT NULL,
    `submitted_at` DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (`id`),
    CONSTRAINT `fk_coding_submissions_student`
        FOREIGN KEY (`student_id`) REFERENCES `students` (`id`),
    CONSTRAINT `fk_coding_submissions_problem`
        FOREIGN KEY (`problem_id`) REFERENCES `coding_problems` (`id`),
    CONSTRAINT `ck_coding_submissions_language`
        CHECK (`language` IN ('JAVA', 'PYTHON', 'C', 'CPP', 'JAVASCRIPT')),
    CONSTRAINT `ck_coding_submissions_verdict`
        CHECK (`verdict` IN ('ACCEPTED', 'WRONG_ANSWER', 'RUNTIME_ERROR', 'COMPILATION_ERROR', 'EXECUTION_ERROR')),
    KEY `idx_coding_submissions_student_problem_time`
        (`student_id`, `problem_id`, `submitted_at`, `id`),
    KEY `idx_coding_submissions_problem_time`
        (`problem_id`, `submitted_at`, `id`)
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_0900_ai_ci;

INSERT INTO `coding_problem_test_cases`
    (`problem_id`, `test_order`, `stdin`, `expected_output`, `is_hidden`) VALUES
    (1, 1, '2\n2 7\n9\n', '[0, 1]', TRUE),
    (1, 2, '4\n3 2 4\n6\n', '[1, 2]', TRUE),
    (2, 1, '4\n1 2 3 4\n1\n', '[4, 1, 2, 3]', TRUE),
    (3, 1, '4\n1 2 3 4\n2\n1 2\n2 4\n', '[5, 9]', TRUE),
    (4, 1, 'hello\n', 'olleh', TRUE),
    (5, 1, 'A man, a plan, a canal: Panama!\n', 'true', TRUE),
    (6, 1, '5\n-3 1 1 1 9\n1\n', '1', TRUE),
    (7, 1, '5\n12 15 2 5 8\n5\n', '3', TRUE),
    (8, 1, '3 3\n1 4 9\n2 4 7\n', '[1, 2, 4, 4, 7, 9]', TRUE),
    (9, 1, '4\n5 a\n2 b\n5 c\n1 d\n', '[(1, d), (2, b), (5, a), (5, c)]', TRUE),
    (10, 1, '6\n8 3 8 3 8 3\n', '3', TRUE),
    (11, 1, '3\n6 1 9\n', '[9, 1, 6]', TRUE),
    (12, 1, '4 1\n', 'true', TRUE),
    (13, 1, '{[()]()}\n', 'true', TRUE),
    (14, 1, '5\n1 7\n1 2\n2\n3\n2\n', '[7, 2]', TRUE),
    (15, 1, '5\n8 3 10 null 5\n', '2', TRUE),
    (16, 1, '5\n8 3 10 null 5\n', '[[8], [3, 10], [5]]', TRUE),
    (17, 1, '3 3\n1 1 0\n0 1 0\n1 0 1\n', '3', TRUE),
    (18, 1, '5 4\n0 1\n1 3\n0 2\n2 3\n0 3\n', '2', TRUE),
    (19, 1, '2\n4 6\n', '[[], [4], [6], [4, 6]]', TRUE),
    (20, 1, '3 3\n1 1 1\n1 0 1\n1 1 1\n', '2', TRUE),
    (21, 1, '14\n', 'true', TRUE),
    (22, 1, '4\n1 3\n2 4\n3 5\n6 7\n', '3', TRUE),
    (23, 1, '4\n', '5', TRUE),
    (24, 1, '3\n1 3 4\n6\n', '2', TRUE),
    (25, 1, '7\n7 2 5 3 6 4 9\n', '4', TRUE);
