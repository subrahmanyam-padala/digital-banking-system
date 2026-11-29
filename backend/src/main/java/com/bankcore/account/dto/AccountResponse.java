package com.bankcore.account.dto;

import com.bankcore.account.domain.AccountStatus;
import com.bankcore.account.domain.AccountType;

import java.math.BigDecimal;
import java.time.Instant;

public record AccountResponse(
        Long id,
        String maskedAccountNumber,
        AccountType accountType,
        String currency,
        BigDecimal balance,
        AccountStatus status,
        Instant createdAt,
        Instant updatedAt
) {
}
