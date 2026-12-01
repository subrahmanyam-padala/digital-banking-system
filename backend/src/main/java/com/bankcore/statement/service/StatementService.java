package com.bankcore.statement.service;

import com.bankcore.account.domain.Account;
import com.bankcore.account.repository.AccountRepository;
import com.bankcore.common.exception.ResourceNotFoundException;
import com.bankcore.statement.dto.TransactionDirection;
import com.bankcore.statement.dto.TransactionHistoryResponse;
import com.bankcore.transfer.domain.Transfer;
import com.bankcore.transfer.domain.TransferStatus;
import com.bankcore.transfer.exception.TransferValidationException;
import com.bankcore.transfer.repository.TransferRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Service
public class StatementService {

    private static final long MAX_STATEMENT_DAYS = 365;
    private static final int CSV_BATCH_SIZE = 200;

    private final AccountRepository accountRepository;
    private final TransferRepository transferRepository;

    public StatementService(AccountRepository accountRepository, TransferRepository transferRepository) {
        this.accountRepository = accountRepository;
        this.transferRepository = transferRepository;
    }

    @Transactional(readOnly = true)
    public Page<TransactionHistoryResponse> getTransactions(
            String authenticatedEmail,
            Long accountId,
            TransactionDirection direction,
            TransferStatus status,
            Instant from,
            Instant to,
            Pageable pageable) {

        validateDateRange(from, to, false);
        Account account = findOwnedAccount(authenticatedEmail, accountId);

        TransactionDirection effectiveDirection = direction != null ? direction : TransactionDirection.ALL;
        Specification<Transfer> spec = buildSpec(account.getId(), effectiveDirection, status, from, to);

        return transferRepository.findAll(spec, pageable)
                .map(t -> toHistoryResponse(t, account.getId()));
    }

    @Transactional(readOnly = true)
    public String generateCsvStatement(
            String authenticatedEmail,
            Long accountId,
            Instant from,
            Instant to) {

        validateDateRange(from, to, true);
        Account account = findOwnedAccount(authenticatedEmail, accountId);

        StringBuilder csv = new StringBuilder();
        csv.append("TransferReference,Direction,SourceAccount,DestinationAccount,Amount,Currency,Status,Description,Timestamp\n");

        int page = 0;
        Page<Transfer> batch;
        do {
            Pageable pageable = PageRequest.of(page, CSV_BATCH_SIZE, Sort.by(Sort.Direction.DESC, "createdAt"));
            Specification<Transfer> spec = buildSpec(account.getId(), TransactionDirection.ALL, null, from, to);
            batch = transferRepository.findAll(spec, pageable);

            for (Transfer t : batch.getContent()) {
                TransactionHistoryResponse row = toHistoryResponse(t, account.getId());
                csv.append(escapeCsv(row.transferReference())).append(',')
                        .append(row.direction().name()).append(',')
                        .append(escapeCsv(row.maskedSourceAccount())).append(',')
                        .append(escapeCsv(row.maskedDestinationAccount())).append(',')
                        .append(row.amount().toPlainString()).append(',')
                        .append(escapeCsv(row.currency())).append(',')
                        .append(row.status().name()).append(',')
                        .append(escapeCsv(row.description() != null ? row.description() : "")).append(',')
                        .append(row.createdAt().toString())
                        .append('\n');
            }
            page++;
        } while (batch.hasNext());

        return csv.toString();
    }

    private Account findOwnedAccount(String authenticatedEmail, Long accountId) {
        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> new ResourceNotFoundException("Account not found"));

        if (!account.getCustomer().getUser().getEmail().equals(authenticatedEmail)) {
            throw new AccessDeniedException("You do not have permission to access this account's transactions");
        }
        return account;
    }

    private void validateDateRange(Instant from, Instant to, boolean required) {
        if (required && (from == null || to == null)) {
            throw new TransferValidationException("Both 'from' and 'to' dates are required for statements");
        }
        if (from != null && to != null) {
            if (from.isAfter(to)) {
                throw new TransferValidationException("'from' date must not be after 'to' date");
            }
            if (Duration.between(from, to).toDays() > MAX_STATEMENT_DAYS) {
                throw new TransferValidationException("Date range must not exceed 365 days");
            }
        }
    }

    private Specification<Transfer> buildSpec(
            Long accountId,
            TransactionDirection direction,
            TransferStatus status,
            Instant from,
            Instant to) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            Predicate outgoing = cb.equal(root.get("sourceAccount").get("id"), accountId);
            Predicate incoming = cb.equal(root.get("destinationAccount").get("id"), accountId);

            switch (direction) {
                case OUTGOING -> predicates.add(outgoing);
                case INCOMING -> predicates.add(incoming);
                case ALL -> predicates.add(cb.or(outgoing, incoming));
            }

            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (from != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("createdAt"), from));
            }
            if (to != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("createdAt"), to));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    private TransactionHistoryResponse toHistoryResponse(Transfer transfer, Long accountId) {
        TransactionDirection dir = transfer.getSourceAccount().getId().equals(accountId)
                ? TransactionDirection.OUTGOING
                : TransactionDirection.INCOMING;

        return new TransactionHistoryResponse(
                transfer.getTransferReference(),
                dir,
                maskAccountNumber(transfer.getSourceAccount().getAccountNumber()),
                maskAccountNumber(transfer.getDestinationAccount().getAccountNumber()),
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

    private String escapeCsv(String value) {
        if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }
}
