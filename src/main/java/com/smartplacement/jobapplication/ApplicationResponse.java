package com.smartplacement.jobapplication;

import java.time.LocalDateTime;
import java.time.LocalDate;
import com.smartplacement.job.OpportunityType;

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
        LocalDateTime updatedAt,
        ApplicationSource source,
        String applicationUrl,
        LocalDate followUpDate,
        String notes,
        OpportunityType opportunityType
) {
}
