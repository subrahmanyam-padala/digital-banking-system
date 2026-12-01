package com.bankcore.account.service;

import com.bankcore.account.domain.Account;
import com.bankcore.account.domain.AccountAuditLog;
import com.bankcore.account.dto.AccountResponse;
import com.bankcore.account.dto.CreateAccountRequest;
import com.bankcore.account.repository.AccountAuditLogRepository;
import com.bankcore.account.repository.AccountRepository;
import com.bankcore.audit.domain.AuditOutcome;
import com.bankcore.audit.service.AuditService;
import com.bankcore.common.exception.ResourceNotFoundException;
import com.bankcore.customer.domain.CustomerProfile;
import com.bankcore.customer.repository.CustomerProfileRepository;
import com.bankcore.ledger.service.LedgerService;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.security.SecureRandom;
import java.util.List;

@Service
public class AccountService {

    private static final SecureRandom RANDOM = new SecureRandom();

    private final AccountRepository accountRepository;
    private final AccountAuditLogRepository accountAuditLogRepository;
    private final CustomerProfileRepository customerProfileRepository;
    private final LedgerService ledgerService;
    private final AuditService auditService;

    public AccountService(
            AccountRepository accountRepository,
            AccountAuditLogRepository accountAuditLogRepository,
            CustomerProfileRepository customerProfileRepository,
            LedgerService ledgerService,
            AuditService auditService) {
        this.accountRepository = accountRepository;
        this.accountAuditLogRepository = accountAuditLogRepository;
        this.customerProfileRepository = customerProfileRepository;
        this.ledgerService = ledgerService;
        this.auditService = auditService;
    }

    @Transactional
    public AccountResponse createAccount(String authenticatedEmail, CreateAccountRequest request) {
        CustomerProfile customer = customerProfileRepository.findByUserEmail(authenticatedEmail)
                .orElseThrow(() -> new ResourceNotFoundException("Customer profile not found"));

        BigDecimal openingBalance = (request.openingBalance() != null
                ? request.openingBalance()
                : BigDecimal.ZERO).setScale(4, RoundingMode.HALF_UP);

        String accountNumber = generateUniqueAccountNumber();
        Account account = new Account(
                accountNumber,
                customer,
                request.accountType(),
                request.currency(),
                openingBalance
        );
        Account saved = accountRepository.save(account);

        AccountAuditLog auditLog = new AccountAuditLog(
                saved,
                "OPENING_BALANCE_CREDIT",
                openingBalance,
                saved.getCurrency(),
                authenticatedEmail,
                "Simulated opening balance recorded at account creation"
        );
        accountAuditLogRepository.save(auditLog);
        ledgerService.recordOpeningBalanceCredit(saved, openingBalance, saved.getCurrency());
        auditService.record(authenticatedEmail, "CREATE_ACCOUNT", "Account", String.valueOf(saved.getId()), AuditOutcome.SUCCESS);

        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<AccountResponse> getMyAccounts(String authenticatedEmail) {
        CustomerProfile customer = customerProfileRepository.findByUserEmail(authenticatedEmail)
                .orElseThrow(() -> new ResourceNotFoundException("Customer profile not found"));

        return accountRepository.findAllByCustomerIdOrderByCreatedAtDesc(customer.getId())
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public AccountResponse getAccountById(String authenticatedEmail, Long accountId) {
        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> new ResourceNotFoundException("Account not found"));

        String ownerEmail = account.getCustomer().getUser().getEmail();
        if (!ownerEmail.equals(authenticatedEmail)) {
            throw new AccessDeniedException("You do not have permission to access this account");
        }

        return toResponse(account);
    }

    private String generateUniqueAccountNumber() {
        String candidate;
        do {
            long number = 1_000_000_000L + Math.abs(RANDOM.nextLong() % 9_000_000_000L);
            candidate = "BC" + number;
        } while (accountRepository.existsByAccountNumber(candidate));
        return candidate;
    }

    private AccountResponse toResponse(Account account) {
        return new AccountResponse(
                account.getId(),
                maskAccountNumber(account.getAccountNumber()),
                account.getAccountType(),
                account.getCurrency(),
                account.getBalance(),
                account.getStatus(),
                account.getCreatedAt(),
                account.getUpdatedAt()
        );
    }

    private String maskAccountNumber(String accountNumber) {
        if (accountNumber == null || accountNumber.length() <= 4) {
            return "****";
        }
        String lastFour = accountNumber.substring(accountNumber.length() - 4);
        return "****" + lastFour;
    }
}
