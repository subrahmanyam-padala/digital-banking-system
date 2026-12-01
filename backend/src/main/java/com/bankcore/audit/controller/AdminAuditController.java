package com.bankcore.audit.controller;

import com.bankcore.audit.domain.AuditLog;
import com.bankcore.audit.domain.AuditOutcome;
import com.bankcore.audit.service.AuditService;
import com.bankcore.ledger.dto.ReconciliationResult;
import com.bankcore.ledger.service.LedgerService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminAuditController {

    private final AuditService auditService;
    private final LedgerService ledgerService;

    public AdminAuditController(AuditService auditService, LedgerService ledgerService) {
        this.auditService = auditService;
        this.ledgerService = ledgerService;
    }

    @GetMapping("/audit-logs")
    public ResponseEntity<List<AuditLog>> getAuditLogs(Authentication authentication) {
        auditService.record(
                authentication.getName(),
                "VIEW_AUDIT_LOGS",
                "AuditLog",
                null,
                AuditOutcome.SUCCESS
        );
        return ResponseEntity.ok(auditService.getRecentLogs());
    }

    @GetMapping("/reconcile/{accountId}")
    public ResponseEntity<ReconciliationResult> reconcileAccount(
            Authentication authentication,
            @PathVariable Long accountId) {
        ReconciliationResult result = ledgerService.reconcileAccountBalance(accountId);
        auditService.record(
                authentication.getName(),
                "RECONCILE_ACCOUNT",
                "Account",
                String.valueOf(accountId),
                AuditOutcome.SUCCESS
        );
        return ResponseEntity.ok(result);
    }
}
