package com.smartplacement.jobapplication;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public record ExternalApplicationRequest(
        @NotBlank
        @Size(max = 150)
        String companyName,

        @NotBlank
        @Size(max = 200)
        String jobTitle,

        @NotNull
        ApplicationSource source,

        @NotBlank
        @Size(max = 2048)
        @Pattern(regexp = "https://[^\\s]+", message = "must be an absolute HTTPS application URL")
        String applicationUrl,

        LocalDate appliedDate,

        @Size(max = 5000)
        String notes,

        LocalDate followUpDate
) {
}
