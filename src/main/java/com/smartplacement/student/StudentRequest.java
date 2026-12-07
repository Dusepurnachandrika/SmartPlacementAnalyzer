
package com.smartplacement.student;

import java.math.BigDecimal;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record StudentRequest(

        @NotBlank
        @Size(max = 100)
        String fullName,

        @NotBlank
        @Email
        @Size(max = 150)
        String email,

        @Size(max = 15)
        String phone,

        @Size(max = 50)
        String branch,

        @Min(2020)
        @Max(2040)
        Integer graduationYear,

        @Min(0)
        @Max(10)
        BigDecimal cgpa
) {}