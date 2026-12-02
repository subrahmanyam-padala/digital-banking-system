package com.bankcore.admin.controller;

import com.bankcore.admin.dto.AdminDashboardResponse;
import com.bankcore.admin.dto.RiskFlagResponse;
import com.bankcore.admin.service.RiskService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminDashboardController {

    private final RiskService riskService;

    public AdminDashboardController(RiskService riskService) {
        this.riskService = riskService;
    }

    @GetMapping("/dashboard")
    public ResponseEntity<AdminDashboardResponse> getDashboard(Authentication authentication) {
        return ResponseEntity.ok(riskService.getDashboardMetrics(authentication.getName()));
    }

    @GetMapping("/risk-flags")
    public ResponseEntity<List<RiskFlagResponse>> listRiskFlags(Authentication authentication) {
        return ResponseEntity.ok(riskService.listRiskFlags(authentication.getName()));
    }

    @PatchMapping("/risk-flags/{riskFlagId}/review")
    public ResponseEntity<RiskFlagResponse> markRiskFlagReviewed(
            Authentication authentication,
            @PathVariable Long riskFlagId) {
        return ResponseEntity.ok(riskService.markReviewed(authentication.getName(), riskFlagId));
    }
}
