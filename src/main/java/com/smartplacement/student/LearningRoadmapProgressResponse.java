package com.smartplacement.student;

public record LearningRoadmapProgressResponse(
        String skillName,
        LearningProgressStatus progressStatus
) {
}
