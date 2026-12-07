package com.smartplacement.student;

import java.math.BigDecimal;
import java.util.List;

public record DashboardJobMatch(
        Long jobId,
        String jobTitle,
        String companyName,
        BigDecimal matchPercentage,
        List<String> matchedSkills,
        List<String> missingSkills
) {
}
