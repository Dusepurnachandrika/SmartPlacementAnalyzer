package com.smartplacement.company;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CompanyRequest(
        @NotBlank
        @Size(max = 150)
        String companyName,

        @NotBlank
        @Size(max = 100)
        String industry,

        @Size(max = 255)
        @Pattern(regexp = "https?://[^\\s]+", message = "must be an absolute HTTP or HTTPS URL")
        String website,

        @Size(max = 150)
        String location,

        @Size(max = 2000)
        String description,

        CompanyCategory companyCategory
) {
    public CompanyRequest(
            String companyName,
            String industry,
            String website,
            String location,
            String description) {
        this(companyName, industry, website, location, description, CompanyCategory.UNKNOWN);
    }
}
