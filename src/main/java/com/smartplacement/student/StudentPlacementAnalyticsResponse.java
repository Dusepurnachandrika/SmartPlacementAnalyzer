package com.smartplacement.student;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Application counts and trends use applications submitted within the inclusive date range.
 * Status counts reflect each application's current status at query time. Learning statistics are
 * based on the current roadmap and are not restricted by the application date range.
 */
public record StudentPlacementAnalyticsResponse(
        String studentName,
        LocalDate from,
        LocalDate to,
        boolean dateBoundariesInclusive,
        String dateFilterSemantics,
        AnalyticsInterval interval,
        long totalApplications,
        long pendingApplications,
        long shortlistedApplications,
        long rejectedApplications,
        long withdrawnApplications,
        long shortlistingRateDenominator,
        BigDecimal shortlistingRate,
        List<ApplicationSubmissionTrend> submissionTrends,
        LearningProgressStatistics learningProgress,
        AnalyticsHistoryCoverage historyCoverage
) {
    public StudentPlacementAnalyticsResponse {
        submissionTrends = List.copyOf(submissionTrends);
    }
}
