package com.bankcore.transfer.controller;

import com.bankcore.transfer.dto.TransferReceiptResponse;
import com.bankcore.transfer.dto.TransferRequest;
import com.bankcore.transfer.service.TransferService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/transfers")
public class TransferController {

    private final TransferService transferService;

    public TransferController(TransferService transferService) {
        this.transferService = transferService;
    }

    @PostMapping
    public ResponseEntity<TransferReceiptResponse> createTransfer(
            Authentication authentication,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @Valid @RequestBody TransferRequest request) {
        TransferReceiptResponse receipt = transferService.executeTransfer(
                authentication.getName(), idempotencyKey, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(receipt);
    }
}
