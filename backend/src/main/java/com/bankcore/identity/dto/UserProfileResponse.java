package com.bankcore.identity.dto;

import com.bankcore.identity.domain.Role;

public record UserProfileResponse(
        Long id,
        String fullName,
        String email,
        String phone,
        Role role
) {
}
