package com.bankcore.beneficiary.controller;

import com.bankcore.beneficiary.dto.BeneficiaryResponse;
import com.bankcore.beneficiary.dto.CreateBeneficiaryRequest;
import com.bankcore.beneficiary.dto.UpdateBeneficiaryRequest;
import com.bankcore.beneficiary.service.BeneficiaryService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/beneficiaries")
public class BeneficiaryController {

    private final BeneficiaryService beneficiaryService;

    public BeneficiaryController(BeneficiaryService beneficiaryService) {
        this.beneficiaryService = beneficiaryService;
    }

    @PostMapping
    public ResponseEntity<BeneficiaryResponse> addBeneficiary(
            Authentication authentication,
            @Valid @RequestBody CreateBeneficiaryRequest request) {
        BeneficiaryResponse created = beneficiaryService.addBeneficiary(authentication.getName(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping
    public ResponseEntity<List<BeneficiaryResponse>> getMyBeneficiaries(Authentication authentication) {
        return ResponseEntity.ok(beneficiaryService.getMyBeneficiaries(authentication.getName()));
    }

    @GetMapping("/{beneficiaryId}")
    public ResponseEntity<BeneficiaryResponse> getBeneficiaryById(
            Authentication authentication,
            @PathVariable Long beneficiaryId) {
        return ResponseEntity.ok(beneficiaryService.getBeneficiaryById(authentication.getName(), beneficiaryId));
    }

    @PatchMapping("/{beneficiaryId}")
    public ResponseEntity<BeneficiaryResponse> updateNickname(
            Authentication authentication,
            @PathVariable Long beneficiaryId,
            @Valid @RequestBody UpdateBeneficiaryRequest request) {
        return ResponseEntity.ok(beneficiaryService.updateNickname(
                authentication.getName(), beneficiaryId, request));
    }

    @DeleteMapping("/{beneficiaryId}")
    public ResponseEntity<Void> deactivateBeneficiary(
            Authentication authentication,
            @PathVariable Long beneficiaryId) {
        beneficiaryService.deactivateBeneficiary(authentication.getName(), beneficiaryId);
        return ResponseEntity.noContent().build();
    }
}
