package com.bankcore.customer.dto;

import java.time.Instant;

public record CustomerProfileResponse(
        Long id,
        Long userId,
        String email,
        String fullName,
        String phone,
        String address,
        String city,
        String state,
        String postalCode,
        String country,
        Instant createdAt,
        Instant updatedAt
) {
}
