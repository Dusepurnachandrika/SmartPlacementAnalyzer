package com.smartplacement.auth;

import com.smartplacement.user.UserRole;

public record LoginResponse(
        String accessToken,
        String tokenType,
        long expiresIn,
        Long userId,
        String fullName,
        String email,
        UserRole role
) {
}
