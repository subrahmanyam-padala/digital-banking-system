package com.bankcore.transfer.dto;

import com.bankcore.transfer.domain.TransferStatus;

import java.math.BigDecimal;
import java.time.Instant;

public record TransferReceiptResponse(
        String transferReference,
        String maskedSourceAccount,
        String maskedDestinationAccount,
        String beneficiaryNickname,
        BigDecimal amount,
        String currency,
        String description,
        TransferStatus status,
        Instant createdAt
) {
}
