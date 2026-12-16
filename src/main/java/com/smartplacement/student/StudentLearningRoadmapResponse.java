package com.smartplacement.student;

import java.math.BigDecimal;
import java.util.List;

/**
 * @param totalRecommendedSkills       Number of requirements for the selected career role.
 * @param totalEstimatedDurationDays   Sequential estimate for requirements not already completed.
 * @param roadmap                      Requirements in the recommended learning sequence.
 */
public record StudentLearningRoadmapResponse(
        String studentName,
        int totalRecommendedSkills,
        int totalEstimatedDurationDays,
        List<LearningRoadmapItem> roadmap,
        int completedSkills,
        int inProgressSkills,
        int notStartedSkills,
        BigDecimal progressPercentage,
        String targetRole,
        List<String> availableTargetRoles
) {
    public StudentLearningRoadmapResponse {
        roadmap = List.copyOf(roadmap);
        availableTargetRoles = List.copyOf(availableTargetRoles);
    }

    public StudentLearningRoadmapResponse(
            String studentName,
            int totalRecommendedSkills,
            int totalEstimatedDurationDays,
            List<LearningRoadmapItem> roadmap,
            int completedSkills,
            int inProgressSkills,
            int notStartedSkills,
            BigDecimal progressPercentage) {
        this(studentName, totalRecommendedSkills, totalEstimatedDurationDays, roadmap,
                completedSkills, inProgressSkills, notStartedSkills, progressPercentage, null, List.of());
    }
}
