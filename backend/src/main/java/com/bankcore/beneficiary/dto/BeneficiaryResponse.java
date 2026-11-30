package com.bankcore.beneficiary.dto;

import com.bankcore.beneficiary.domain.BeneficiaryStatus;

import java.time.Instant;

public record BeneficiaryResponse(
        Long id,
        String nickname,
        String maskedDestinationAccountNumber,
        String currency,
        BeneficiaryStatus status,
        Instant createdAt,
        Instant updatedAt
) {
}
