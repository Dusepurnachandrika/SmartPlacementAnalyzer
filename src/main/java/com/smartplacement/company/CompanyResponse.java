package com.smartplacement.company;

import java.time.Instant;

public record CompanyResponse(
        Long id,
        String companyName,
        String industry,
        String website,
        String location,
        String description,
        CompanyCategory companyCategory,
        Instant createdAt
) {
}
