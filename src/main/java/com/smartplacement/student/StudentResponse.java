package com.smartplacement.student;

import java.math.BigDecimal;

public record StudentResponse(
        Long id,
        String fullName,
        String email,
        String phone,
        String branch,
        Integer graduationYear,
        BigDecimal cgpa,
        String targetRole
) {
    public StudentResponse(
            Long id,
            String fullName,
            String email,
            String phone,
            String branch,
            Integer graduationYear,
            BigDecimal cgpa) {
        this(id, fullName, email, phone, branch, graduationYear, cgpa, null);
    }
}
