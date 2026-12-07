package com.smartplacement.job;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;

public record JobRequest(
        @NotBlank
        @Size(max = 200)
        String title,

        @Positive
        Long companyId,

        @NotBlank
        @Size(max = 10000)
        String description,

        @NotBlank
        @Size(max = 150)
        String location,

        @NotNull
        JobType jobType,

        @DecimalMin("0.00")
        @DecimalMax("10.00")
        @Digits(integer = 2, fraction = 2)
        BigDecimal minimumCgpa,

        @Size(max = 5000)
        String requiredSkills,

        @DecimalMin("0.00")
        @Digits(integer = 10, fraction = 2)
        BigDecimal salaryMin,

        @DecimalMin("0.00")
        @Digits(integer = 10, fraction = 2)
        BigDecimal salaryMax,

        @NotNull
        @FutureOrPresent
        LocalDate applicationDeadline,

        @NotNull
        JobStatus status
) {

    @AssertTrue(message = "salaryMax must be greater than or equal to salaryMin")
    public boolean isSalaryRangeValid() {
        return salaryMin == null || salaryMax == null || salaryMin.compareTo(salaryMax) <= 0;
    }
}
