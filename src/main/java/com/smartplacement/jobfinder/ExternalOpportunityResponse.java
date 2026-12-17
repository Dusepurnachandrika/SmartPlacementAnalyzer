package com.smartplacement.jobfinder;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record ExternalOpportunityResponse(
        String providerId,
        String title,
        String company,
        String applicationLink,
        String source,
        String employmentType,
        List<String> seniority,
        BigDecimal minSalary,
        BigDecimal maxSalary,
        String currency,
        String salaryPeriod,
        Instant publishedAt,
        List<String> locationRestrictions) {
}
