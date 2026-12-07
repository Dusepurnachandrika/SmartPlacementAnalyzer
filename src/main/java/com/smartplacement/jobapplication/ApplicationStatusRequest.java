package com.smartplacement.jobapplication;

import jakarta.validation.constraints.NotNull;

public record ApplicationStatusRequest(
        @NotNull
        ApplicationStatus status
) {
}
