package com.smartplacement.student;

import java.util.List;

public record SkillRecommendation(
        String skillName,
        int numberOfOpenJobsRequiringIt,
        SkillRecommendationPriority priority,
        List<SkillRecommendationExampleJob> exampleJobs
) {
}
