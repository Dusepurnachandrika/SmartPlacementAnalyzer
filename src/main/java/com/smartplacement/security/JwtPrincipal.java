package com.smartplacement.security;

import com.smartplacement.user.UserRole;

public record JwtPrincipal(Long userId, String email, UserRole role) {
}
