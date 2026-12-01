package com.bankcore.statement.controller;

import com.bankcore.statement.dto.TransactionDirection;
import com.bankcore.statement.dto.TransactionHistoryResponse;
import com.bankcore.statement.service.StatementService;
import com.bankcore.transfer.domain.TransferStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;

@RestController
@RequestMapping("/api/v1/accounts/{accountId}")
public class StatementController {

    private final StatementService statementService;

    public StatementController(StatementService statementService) {
        this.statementService = statementService;
    }

    @GetMapping("/transactions")
    public ResponseEntity<Page<TransactionHistoryResponse>> getTransactions(
            Authentication authentication,
            @PathVariable Long accountId,
            @RequestParam(required = false) TransactionDirection direction,
            @RequestParam(required = false) TransferStatus status,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {

        Page<TransactionHistoryResponse> page = statementService.getTransactions(
                authentication.getName(), accountId, direction, status, from, to, pageable);
        return ResponseEntity.ok(page);
    }

    @GetMapping(value = "/statements/csv", produces = "text/csv")
    public ResponseEntity<String> downloadCsvStatement(
            Authentication authentication,
            @PathVariable Long accountId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to) {

        String csv = statementService.generateCsvStatement(authentication.getName(), accountId, from, to);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"statement-" + accountId + ".csv\"")
                .contentType(MediaType.parseMediaType("text/csv"))
                .body(csv);
    }
}
