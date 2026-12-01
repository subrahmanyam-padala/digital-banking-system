package com.bankcore.ledger.service;

import com.bankcore.account.domain.Account;
import com.bankcore.account.repository.AccountRepository;
import com.bankcore.common.exception.ResourceNotFoundException;
import com.bankcore.ledger.domain.LedgerEntry;
import com.bankcore.ledger.domain.LedgerEntryType;
import com.bankcore.ledger.dto.ReconciliationResult;
import com.bankcore.ledger.repository.LedgerEntryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
public class LedgerService {

    private final LedgerEntryRepository ledgerEntryRepository;
    private final AccountRepository accountRepository;

    public LedgerService(LedgerEntryRepository ledgerEntryRepository, AccountRepository accountRepository) {
        this.ledgerEntryRepository = ledgerEntryRepository;
        this.accountRepository = accountRepository;
    }

    @Transactional
    public void recordTransferEntries(
            Account sourceAccount,
            Account destinationAccount,
            String transferReference,
            BigDecimal amount,
            String currency,
            String description) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Ledger amount must be positive");
        }

        LedgerEntry debitEntry = new LedgerEntry(
                sourceAccount, transferReference, LedgerEntryType.DEBIT, amount, currency, description);
        LedgerEntry creditEntry = new LedgerEntry(
                destinationAccount, transferReference, LedgerEntryType.CREDIT, amount, currency, description);

        ledgerEntryRepository.save(debitEntry);
        ledgerEntryRepository.save(creditEntry);
    }

    @Transactional
    public void recordOpeningBalanceCredit(Account account, BigDecimal amount, String currency) {
        if (amount != null && amount.compareTo(BigDecimal.ZERO) > 0) {
            LedgerEntry credit = new LedgerEntry(
                    account,
                    "OPEN-" + account.getAccountNumber(),
                    LedgerEntryType.CREDIT,
                    amount,
                    currency,
                    "Simulated opening balance credit"
            );
            ledgerEntryRepository.save(credit);
        }
    }

    @Transactional(readOnly = true)
    public ReconciliationResult reconcileAccountBalance(Long accountId) {
        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> new ResourceNotFoundException("Account not found"));

        BigDecimal credits = ledgerEntryRepository.sumByAccountIdAndEntryType(accountId, LedgerEntryType.CREDIT);
        BigDecimal debits = ledgerEntryRepository.sumByAccountIdAndEntryType(accountId, LedgerEntryType.DEBIT);
        BigDecimal net = credits.subtract(debits);
        boolean balanced = account.getBalance().compareTo(net) == 0;

        return new ReconciliationResult(
                accountId,
                account.getBalance(),
                credits,
                debits,
                net,
                balanced
        );
    }
}
