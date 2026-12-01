package com.bankcore.statement.dto;

import com.bankcore.transfer.domain.TransferStatus;

import java.math.BigDecimal;
import java.time.Instant;

public record TransactionHistoryResponse(
        String transferReference,
        TransactionDirection direction,
        String maskedSourceAccount,
        String maskedDestinationAccount,
        BigDecimal amount,
        String currency,
        String description,
        TransferStatus status,
        Instant createdAt
) {
}
