package com.smartplacement.student;

import java.math.BigDecimal;
import java.util.List;

/**
 * @param totalEstimatedDurationDays Sum of skill estimates assuming sequential learning; parallel learning may take
 *                                   less calendar time.
 */
public record StudentLearningRoadmapResponse(
        String studentName,
        int totalRecommendedSkills,
        int totalEstimatedDurationDays,
        List<LearningRoadmapItem> roadmap,
        int completedSkills,
        int inProgressSkills,
        int notStartedSkills,
        BigDecimal progressPercentage
) {
    public StudentLearningRoadmapResponse {
        roadmap = List.copyOf(roadmap);
    }
}
