package com.bankcore.account.dto;

import com.bankcore.account.domain.AccountType;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

import java.math.BigDecimal;

public record CreateAccountRequest(
        @NotNull(message = "Account type is required")
        AccountType accountType,

        @NotNull(message = "Currency is required")
        @Pattern(regexp = "^[A-Z]{3}$", message = "Currency must be a 3-letter uppercase ISO code (e.g. USD)")
        String currency,

        @DecimalMin(value = "0.00", message = "Opening balance cannot be negative")
        @DecimalMax(value = "100000.00", message = "Simulated opening balance cannot exceed 100000.00")
        BigDecimal openingBalance
) {
}
