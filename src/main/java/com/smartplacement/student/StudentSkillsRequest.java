package com.smartplacement.student;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

public record StudentSkillsRequest(
        @NotNull(message = "skills must not be null")
        @Size(max = 50, message = "a student may have at most 50 skills")
        List<String> skills
) {
}
