package com.smartplacement.student;

public record AnalyticsHistoryCoverage(
        boolean legacyApplicationStatusTransitionsAvailable,
        boolean legacyLearningProgressTransitionsAvailable,
        String details
) {
}
