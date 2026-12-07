package com.smartplacement.company;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record CompanyOwnerRequest(
        @NotNull
        @Positive
        Long userId
) {
}
