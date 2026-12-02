package com.bankcore.admin.dto;

import com.bankcore.admin.domain.RiskFlagStatus;

import java.time.Instant;

public record RiskFlagResponse(
        Long id,
        String transferReference,
        Long customerId,
        String ruleName,
        String reason,
        RiskFlagStatus status,
        String reviewedBy,
        Instant reviewedAt,
        Instant createdAt
) {
}
