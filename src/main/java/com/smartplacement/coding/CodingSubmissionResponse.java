package com.smartplacement.coding;

import java.time.LocalDateTime;

public record CodingSubmissionResponse(
        Long id,
        String problemSlug,
        String language,
        CodingSubmissionVerdict verdict,
        int passedTestCases,
        int totalTestCases,
        LocalDateTime submittedAt
) {
}
