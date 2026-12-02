package com.bankcore.admin.dto;

import java.math.BigDecimal;
import java.util.Map;

public record AdminDashboardResponse(
        long totalAccounts,
        BigDecimal totalSimulatedBalance,
        long totalTransfers,
        BigDecimal totalCompletedVolume,
        Map<String, Long> transferStatusCounts,
        long openRiskFlags
) {
}
