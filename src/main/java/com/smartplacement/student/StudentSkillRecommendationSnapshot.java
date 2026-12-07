package com.smartplacement.student;

public record StudentSkillRecommendationSnapshot(
        Long studentId,
        String studentName,
        SkillRecommendationResponse recommendations
) {
}
