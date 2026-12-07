package com.smartplacement.job;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record JobResponse(
        Long id,
        String title,
        Long companyId,
        String description,
        String location,
        JobType jobType,
        BigDecimal minimumCgpa,
        String requiredSkills,
        BigDecimal salaryMin,
        BigDecimal salaryMax,
        LocalDate applicationDeadline,
        JobStatus status,
        LocalDateTime createdAt
) {
}
