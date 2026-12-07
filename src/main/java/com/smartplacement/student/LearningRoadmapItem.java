package com.smartplacement.student;

import java.util.List;

public record LearningRoadmapItem(
        String skillName,
        SkillRecommendationPriority priority,
        LearningLevel learningLevel,
        int estimatedDurationDays,
        String description,
        List<String> learningObjectives,
        List<LearningResource> learningResources,
        LearningProgressStatus progressStatus
) {
    public LearningRoadmapItem {
        learningObjectives = List.copyOf(learningObjectives);
        learningResources = List.copyOf(learningResources);
    }
}
