UPDATE coding_problem_test_cases
SET stdin = CONCAT('3', CHAR(10), '3 2 4', CHAR(10), '6', CHAR(10))
WHERE problem_id = 1
  AND test_order = 2
  AND stdin = CONCAT('4', CHAR(10), '3 2 4', CHAR(10), '6', CHAR(10));
