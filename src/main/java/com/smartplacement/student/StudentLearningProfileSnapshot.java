package com.smartplacement.student;

import java.util.List;

public record StudentLearningProfileSnapshot(
        Long studentId,
        String studentName,
        String targetRole,
        List<String> skills
) {
    public StudentLearningProfileSnapshot {
        skills = List.copyOf(skills);
    }
}
