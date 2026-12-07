package com.smartplacement.student;

import java.time.LocalDateTime;

public record StudentLearningProgressHistoryEntry(
        String skillName,
        LearningProgressStatus previousStatus,
        LearningProgressStatus newStatus,
        LocalDateTime changedAt,
        Long actorUserId
) {
}
