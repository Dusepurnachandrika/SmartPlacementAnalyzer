package com.smartplacement.student;

import com.smartplacement.jobapplication.ApplicationStatus;
import java.time.LocalDateTime;
import java.util.List;

public record StudentApplicationHistoryEntry(
        Long applicationId,
        Long jobId,
        String jobTitle,
        Long companyId,
        String companyName,
        ApplicationStatus currentStatus,
        LocalDateTime appliedAt,
        LocalDateTime updatedAt,
        List<ApplicationStatusTransitionResponse> statusHistory
) {
    public StudentApplicationHistoryEntry {
        statusHistory = List.copyOf(statusHistory);
    }
}
