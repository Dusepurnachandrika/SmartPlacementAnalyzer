package com.smartplacement.coding;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CodingSubmissionRequest(
        @NotBlank
        @Pattern(regexp = "JAVA|PYTHON|C|CPP|JAVASCRIPT",
                message = "must be a supported language identifier")
        String language,

        @NotBlank
        @Size(max = 65_536)
        String sourceCode
) {
}
