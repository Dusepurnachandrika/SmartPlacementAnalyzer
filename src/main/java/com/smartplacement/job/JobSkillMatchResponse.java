package com.smartplacement.job;

import java.math.BigDecimal;
import java.util.List;

public record JobSkillMatchResponse(
        Long jobId,
        String jobTitle,
        int totalRequiredSkills,
        List<String> matchedSkills,
        List<String> missingSkills,
        int matchedCount,
        int missingCount,
        BigDecimal matchPercentage
) {
}
