package com.bankcore.identity.dto;

import com.bankcore.identity.domain.Role;

public record AuthResponse(
        String accessToken,
        String refreshToken,
        String tokenType,
        long expiresInSeconds,
        Long userId,
        String email,
        Role role
) {
}
