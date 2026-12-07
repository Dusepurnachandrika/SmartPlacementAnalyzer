package com.smartplacement.student;

import com.smartplacement.jobapplication.ApplicationStatus;
import java.time.LocalDateTime;

public record ApplicationStatusTransitionResponse(
        ApplicationStatus fromStatus,
        ApplicationStatus toStatus,
        LocalDateTime changedAt
) {
}
