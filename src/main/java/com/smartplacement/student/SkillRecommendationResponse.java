package com.smartplacement.student;

import java.util.List;

public record SkillRecommendationResponse(
        int totalOpenJobsAnalyzed,
        int totalRecommendations,
        List<SkillRecommendation> recommendations
) {
}
