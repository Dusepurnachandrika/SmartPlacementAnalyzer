package com.smartplacement.student;

import java.math.BigDecimal;

public record LearningProgressStatistics(
        int totalRecommendedSkills,
        int completedSkills,
        int inProgressSkills,
        int notStartedSkills,
        BigDecimal completionPercentage
) {
}
