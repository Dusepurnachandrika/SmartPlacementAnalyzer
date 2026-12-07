package com.smartplacement.student;

import java.time.LocalDate;

public record ApplicationSubmissionTrend(
        LocalDate periodStart,
        long applicationCount
) {
}
