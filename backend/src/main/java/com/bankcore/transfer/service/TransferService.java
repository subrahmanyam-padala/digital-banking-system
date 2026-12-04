package com.bankcore.transfer.service;

import com.bankcore.account.domain.Account;
import com.bankcore.account.domain.AccountStatus;
import com.bankcore.account.repository.AccountRepository;
import com.bankcore.admin.service.RiskService;
import com.bankcore.audit.domain.AuditOutcome;
import com.bankcore.audit.service.AuditService;
import com.bankcore.beneficiary.domain.Beneficiary;
import com.bankcore.beneficiary.domain.BeneficiaryStatus;
import com.bankcore.beneficiary.repository.BeneficiaryRepository;
import com.bankcore.common.exception.ResourceNotFoundException;
import com.bankcore.customer.domain.CustomerProfile;
import com.bankcore.customer.repository.CustomerProfileRepository;
import com.bankcore.ledger.service.LedgerService;
import com.bankcore.notification.service.NotificationService;
import com.bankcore.transfer.domain.Transfer;
import com.bankcore.transfer.domain.TransferStatus;
import com.bankcore.transfer.dto.TransferReceiptResponse;
import com.bankcore.transfer.dto.TransferRequest;
import com.bankcore.transfer.exception.IdempotencyConflictException;
import com.bankcore.transfer.exception.TransferValidationException;
import com.bankcore.transfer.repository.TransferRepository;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HexFormat;
import java.util.Optional;
import java.util.UUID;

@Service
public class TransferService {

    private final TransferRepository transferRepository;
    private final AccountRepository accountRepository;
    private final BeneficiaryRepository beneficiaryRepository;
    private final CustomerProfileRepository customerProfileRepository;
    private final LedgerService ledgerService;
    private final AuditService auditService;
    private final RiskService riskService;
    private final NotificationService notificationService;
    private final MeterRegistry meterRegistry;
    private final BigDecimal perTransferLimit;
    private final BigDecimal dailyLimit;

    public TransferService(
            TransferRepository transferRepository,
            AccountRepository accountRepository,
            BeneficiaryRepository beneficiaryRepository,
            CustomerProfileRepository customerProfileRepository,
            LedgerService ledgerService,
            AuditService auditService,
            RiskService riskService,
            NotificationService notificationService,
            MeterRegistry meterRegistry,
            @Value("${app.transfer.per-transfer-limit:10000.00}") BigDecimal perTransferLimit,
            @Value("${app.transfer.daily-limit:25000.00}") BigDecimal dailyLimit) {
        this.transferRepository = transferRepository;
        this.accountRepository = accountRepository;
        this.beneficiaryRepository = beneficiaryRepository;
        this.customerProfileRepository = customerProfileRepository;
        this.ledgerService = ledgerService;
        this.auditService = auditService;
        this.riskService = riskService;
        this.notificationService = notificationService;
        this.meterRegistry = meterRegistry;
        this.perTransferLimit = perTransferLimit;
        this.dailyLimit = dailyLimit;
    }

    @Transactional
    public TransferReceiptResponse executeTransfer(
            String authenticatedEmail,
            String idempotencyKey,
            TransferRequest request) {

        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            throw new TransferValidationException("Idempotency-Key header is required");
        }

        CustomerProfile customer = customerProfileRepository.findByUserEmail(authenticatedEmail)
                .orElseThrow(() -> new ResourceNotFoundException("Customer profile not found"));

        BigDecimal normalizedAmount = request.amount().setScale(4, RoundingMode.HALF_UP);
        String requestHash = computeRequestHash(request, normalizedAmount);

        Optional<Transfer> existingOpt = transferRepository
                .findByCustomerIdAndIdempotencyKey(customer.getId(), idempotencyKey.trim());
        if (existingOpt.isPresent()) {
            Transfer existing = existingOpt.get();
            if (!existing.getRequestHash().equals(requestHash)) {
                throw new IdempotencyConflictException(
                        "Idempotency-Key already used with a different transfer payload");
            }
            return toReceipt(existing);
        }

        Beneficiary beneficiary = beneficiaryRepository.findById(request.beneficiaryId())
                .orElseThrow(() -> new ResourceNotFoundException("Beneficiary not found"));

        if (!beneficiary.getCustomer().getId().equals(customer.getId())) {
            throw new AccessDeniedException("You do not have permission to use this beneficiary");
        }
        if (beneficiary.getStatus() != BeneficiaryStatus.ACTIVE) {
            throw new TransferValidationException("Beneficiary is not active");
        }

        Long sourceId = request.sourceAccountId();
        Long destId = beneficiary.getDestinationAccount().getId();
        if (sourceId.equals(destId)) {
            throw new TransferValidationException("Cannot transfer to the same account");
        }

        // Lock accounts in ascending ID order to prevent deadlocks under concurrent transfers
        Long firstLockId = Math.min(sourceId, destId);
        Long secondLockId = Math.max(sourceId, destId);
        Account firstLocked = accountRepository.findByIdForUpdate(firstLockId)
                .orElseThrow(() -> new ResourceNotFoundException("Account not found"));
        Account secondLocked = accountRepository.findByIdForUpdate(secondLockId)
                .orElseThrow(() -> new ResourceNotFoundException("Account not found"));

        Account sourceAccount = sourceId.equals(firstLockId) ? firstLocked : secondLocked;
        Account destinationAccount = destId.equals(firstLockId) ? firstLocked : secondLocked;

        if (!sourceAccount.getCustomer().getId().equals(customer.getId())) {
            throw new AccessDeniedException("You do not have permission to transfer from this account");
        }
        if (sourceAccount.getStatus() != AccountStatus.ACTIVE) {
            throw new TransferValidationException("Source account is not active");
        }
        if (destinationAccount.getStatus() != AccountStatus.ACTIVE) {
            throw new TransferValidationException("Destination account is not active");
        }
        if (!sourceAccount.getCurrency().equals(request.currency())
                || !destinationAccount.getCurrency().equals(request.currency())) {
            throw new TransferValidationException("Currency mismatch between accounts and transfer request");
        }
        if (normalizedAmount.compareTo(perTransferLimit) > 0) {
            throw new TransferValidationException("Transfer amount exceeds per-transfer limit");
        }

        Instant startOfDay = Instant.now().truncatedTo(ChronoUnit.DAYS);
        BigDecimal dailyTotal = transferRepository.sumAmountBySourceAccountSince(
                sourceAccount.getId(), TransferStatus.COMPLETED, startOfDay);
        if (dailyTotal.add(normalizedAmount).compareTo(dailyLimit) > 0) {
            throw new TransferValidationException("Transfer exceeds daily transfer limit");
        }

        if (sourceAccount.getBalance().compareTo(normalizedAmount) < 0) {
            throw new TransferValidationException("Insufficient balance");
        }

        sourceAccount.debit(normalizedAmount);
        destinationAccount.credit(normalizedAmount);
        accountRepository.save(sourceAccount);
        accountRepository.save(destinationAccount);

        Transfer transfer = new Transfer(
                "TXN-" + UUID.randomUUID().toString().substring(0, 12).toUpperCase(),
                customer,
                sourceAccount,
                destinationAccount,
                beneficiary,
                normalizedAmount,
                request.currency(),
                request.description() != null ? request.description().trim() : null,
                TransferStatus.COMPLETED,
                idempotencyKey.trim(),
                requestHash
        );

        Transfer saved = transferRepository.save(transfer);
        ledgerService.recordTransferEntries(
                sourceAccount,
                destinationAccount,
                saved.getTransferReference(),
                normalizedAmount,
                saved.getCurrency(),
                saved.getDescription()
        );
        auditService.record(
                authenticatedEmail,
                "EXECUTE_TRANSFER",
                "Transfer",
                saved.getTransferReference(),
                AuditOutcome.SUCCESS
        );
        riskService.evaluateTransfer(saved);
        notificationService.notifyTransferCompleted(
                customer.getUser(),
                saved.getTransferReference(),
                normalizedAmount,
                saved.getCurrency()
        );
        meterRegistry.counter("bankcore.transfers.completed", "currency", saved.getCurrency()).increment();
        return toReceipt(saved);
    }

    private String computeRequestHash(TransferRequest request, BigDecimal normalizedAmount) {
        String raw = request.sourceAccountId() + "|" +
                request.beneficiaryId() + "|" +
                normalizedAmount.toPlainString() + "|" +
                request.currency() + "|" +
                (request.description() != null ? request.description().trim() : "");
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(raw.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 not available", e);
        }
    }

    private TransferReceiptResponse toReceipt(Transfer transfer) {
        return new TransferReceiptResponse(
                transfer.getTransferReference(),
                maskAccountNumber(transfer.getSourceAccount().getAccountNumber()),
                maskAccountNumber(transfer.getDestinationAccount().getAccountNumber()),
                transfer.getBeneficiary().getNickname(),
                transfer.getAmount(),
                transfer.getCurrency(),
                transfer.getDescription(),
                transfer.getStatus(),
                transfer.getCreatedAt()
        );
    }

    private String maskAccountNumber(String accountNumber) {
        if (accountNumber == null || accountNumber.length() <= 4) {
            return "****";
        }
        return "****" + accountNumber.substring(accountNumber.length() - 4);
    }
}
