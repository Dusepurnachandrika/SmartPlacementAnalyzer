UPDATE coding_submissions
SET stdout = NULL,
    stderr = NULL,
    compile_output = NULL
WHERE stdout IS NOT NULL
   OR stderr IS NOT NULL
   OR compile_output IS NOT NULL;
