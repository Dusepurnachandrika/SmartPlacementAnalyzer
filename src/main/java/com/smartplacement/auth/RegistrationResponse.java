package com.smartplacement.auth;

import com.smartplacement.user.UserRole;

public record RegistrationResponse(Long id, String fullName, String email, UserRole role) {
}
