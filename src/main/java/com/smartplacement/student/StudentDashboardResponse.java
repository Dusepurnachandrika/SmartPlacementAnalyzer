package com.smartplacement.student;

import java.math.BigDecimal;
import java.util.List;

public record StudentDashboardResponse(
        String studentName,
        String branch,
        Integer graduationYear,
        BigDecimal cgpa,
        int totalSkills,
        int totalOpenJobs,
        int totalInternships,
        int totalFullTimeJobs,
        int totalApplications,
        int pendingApplications,
        int shortlistedApplications,
        int rejectedApplications,
        int withdrawnApplications,
        BigDecimal averageMatchPercentage,
        List<DashboardJobMatch> highMatchJobs,
        List<DashboardJobMatch> lowMatchJobs,
        List<MissingSkillSummary> missingSkills,
        PlacementReadiness placementReadiness
) {
}
