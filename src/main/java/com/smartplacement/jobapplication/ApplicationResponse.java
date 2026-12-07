package com.smartplacement.jobapplication;

import java.time.LocalDateTime;

public record ApplicationResponse(
        Long applicationId,
        Long studentId,
        String studentName,
        Long jobId,
        String jobTitle,
        Long companyId,
        String companyName,
        ApplicationStatus status,
        LocalDateTime appliedAt,
        LocalDateTime updatedAt
) {
}
