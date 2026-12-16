package com.smartplacement.student;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record StudentProfileUpdateRequest(

        @Size(max = 100)
        @Pattern(regexp = ".*\\S.*")
        String fullName,

        @Size(max = 15)
        String phone,

        @Size(max = 50)
        String branch,

        @Min(2020)
        @Max(2040)
        Integer graduationYear,

        @DecimalMin("0.00")
        @DecimalMax("10.00")
        @Digits(integer = 2, fraction = 2)
        BigDecimal cgpa,

        @Pattern(regexp = "Java Backend Developer|Full Stack Developer|Python Developer|"
                + "Frontend Developer|Data Analyst|Software Engineer")
        String targetRole
) {
    public StudentProfileUpdateRequest(
            String fullName,
            String phone,
            String branch,
            Integer graduationYear,
            BigDecimal cgpa) {
        this(fullName, phone, branch, graduationYear, cgpa, null);
    }
}
