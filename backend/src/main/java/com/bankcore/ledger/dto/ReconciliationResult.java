package com.bankcore.ledger.dto;

import java.math.BigDecimal;

public record ReconciliationResult(
        Long accountId,
        BigDecimal accountBalance,
        BigDecimal ledgerCredits,
        BigDecimal ledgerDebits,
        BigDecimal ledgerNetBalance,
        boolean balanced
) {
}
