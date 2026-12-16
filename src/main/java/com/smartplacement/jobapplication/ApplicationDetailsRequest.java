package com.smartplacement.jobapplication;

import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public record ApplicationDetailsRequest(
        @Size(max = 5000)
        String notes,
        LocalDate followUpDate
) {
}
