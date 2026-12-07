package com.smartplacement.student;

import java.math.BigDecimal;

public record StudentResponse(
        Long id,
        String fullName,
        String email,
        String phone,
        String branch,
        Integer graduationYear,
        BigDecimal cgpa
) {
}
