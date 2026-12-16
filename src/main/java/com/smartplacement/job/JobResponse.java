package com.smartplacement.job;

import com.smartplacement.company.CompanyCategory;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record JobResponse(
        Long id,
        String title,
        Long companyId,
        String companyName,
        String description,
        String location,
        JobType jobType,
        BigDecimal minimumCgpa,
        String requiredSkills,
        BigDecimal salaryMin,
        BigDecimal salaryMax,
        LocalDate applicationDeadline,
        JobStatus status,
        LocalDateTime createdAt,
        OpportunityType opportunityType,
        CompanyCategory companyCategory,
        WorkMode workMode,
        ExperienceRequirement experienceRequirement,
        String internshipDuration,
        BigDecimal stipendAmount,
        String stipendCurrency,
        String eligibility
) {
}
