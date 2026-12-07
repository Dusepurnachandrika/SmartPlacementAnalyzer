package com.smartplacement.student;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record LearningRoadmapProgressRequest(
        @NotBlank
        @Size(max = 80)
        String skillName,

        @NotNull
        LearningProgressStatus status
) {
}
