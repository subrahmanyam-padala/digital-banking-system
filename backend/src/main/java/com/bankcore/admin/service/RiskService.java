package com.bankcore.admin.service;

import com.bankcore.account.repository.AccountRepository;
import com.bankcore.admin.domain.RiskFlag;
import com.bankcore.admin.domain.RiskFlagStatus;
import com.bankcore.admin.dto.AdminDashboardResponse;
import com.bankcore.admin.dto.RiskFlagResponse;
import com.bankcore.admin.repository.RiskFlagRepository;
import com.bankcore.audit.domain.AuditOutcome;
import com.bankcore.audit.service.AuditService;
import com.bankcore.common.exception.ResourceNotFoundException;
import com.bankcore.transfer.domain.Transfer;
import com.bankcore.transfer.domain.TransferStatus;
import com.bankcore.transfer.repository.TransferRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class RiskService {

    private static final BigDecimal HIGH_VALUE_THRESHOLD = new BigDecimal("5000.00");
    private static final long FREQUENT_TRANSFER_THRESHOLD = 5;

    private final RiskFlagRepository riskFlagRepository;
    private final AccountRepository accountRepository;
    private final TransferRepository transferRepository;
    private final AuditService auditService;

    public RiskService(
            RiskFlagRepository riskFlagRepository,
            AccountRepository accountRepository,
            TransferRepository transferRepository,
            AuditService auditService) {
        this.riskFlagRepository = riskFlagRepository;
        this.accountRepository = accountRepository;
        this.transferRepository = transferRepository;
        this.auditService = auditService;
    }

    /**
     * Evaluates transparent demo risk rules for educational review.
     * Never blocks or alters completed transfers.
     */
    @Transactional
    public void evaluateTransfer(Transfer transfer) {
        if (transfer.getAmount().compareTo(HIGH_VALUE_THRESHOLD) >= 0) {
            riskFlagRepository.save(new RiskFlag(
                    transfer.getTransferReference(),
                    transfer.getCustomer(),
                    "HIGH_VALUE_TRANSFER",
                    "Transfer amount >= 5000.00 " + transfer.getCurrency()
            ));
        }

        Instant tenMinutesAgo = Instant.now().minus(10, ChronoUnit.MINUTES);
        long recentCount = transferRepository.countByCustomerIdAndCreatedAtAfter(
                transfer.getCustomer().getId(), tenMinutesAgo);
        if (recentCount >= FREQUENT_TRANSFER_THRESHOLD) {
            riskFlagRepository.save(new RiskFlag(
                    transfer.getTransferReference(),
                    transfer.getCustomer(),
                    "FREQUENT_TRANSFERS",
                    "Customer initiated 5 or more transfers within 10 minutes"
            ));
        }
    }

    @Transactional(readOnly = true)
    public AdminDashboardResponse getDashboardMetrics(String adminEmail) {
        Map<String, Long> statusCounts = new LinkedHashMap<>();
        for (TransferStatus status : TransferStatus.values()) {
            statusCounts.put(status.name(), transferRepository.countByStatus(status));
        }

        AdminDashboardResponse response = new AdminDashboardResponse(
                accountRepository.count(),
                accountRepository.sumAllBalances(),
                transferRepository.count(),
                transferRepository.sumTotalAmountByStatus(TransferStatus.COMPLETED),
                statusCounts,
                riskFlagRepository.countByStatus(RiskFlagStatus.OPEN)
        );

        auditService.record(adminEmail, "VIEW_ADMIN_DASHBOARD", "Dashboard", null, AuditOutcome.SUCCESS);
        return response;
    }

    @Transactional(readOnly = true)
    public List<RiskFlagResponse> listRiskFlags(String adminEmail) {
        auditService.record(adminEmail, "LIST_RISK_FLAGS", "RiskFlag", null, AuditOutcome.SUCCESS);
        return riskFlagRepository.findAllByOrderByCreatedAtDesc()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public RiskFlagResponse markReviewed(String adminEmail, Long riskFlagId) {
        RiskFlag flag = riskFlagRepository.findById(riskFlagId)
                .orElseThrow(() -> new ResourceNotFoundException("Risk flag not found"));

        flag.markReviewed(adminEmail);
        RiskFlag saved = riskFlagRepository.save(flag);

        auditService.record(
                adminEmail,
                "REVIEW_RISK_FLAG",
                "RiskFlag",
                String.valueOf(saved.getId()),
                AuditOutcome.SUCCESS
        );
        return toResponse(saved);
    }

    private RiskFlagResponse toResponse(RiskFlag flag) {
        return new RiskFlagResponse(
                flag.getId(),
                flag.getTransferReference(),
                flag.getCustomer().getId(),
                flag.getRuleName(),
                flag.getReason(),
                flag.getStatus(),
                flag.getReviewedBy(),
                flag.getReviewedAt(),
                flag.getCreatedAt()
        );
    }
}
