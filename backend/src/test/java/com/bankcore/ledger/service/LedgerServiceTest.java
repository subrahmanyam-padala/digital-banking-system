package com.bankcore.ledger.service;

import com.bankcore.account.domain.Account;
import com.bankcore.account.domain.AccountType;
import com.bankcore.account.repository.AccountRepository;
import com.bankcore.customer.domain.CustomerProfile;
import com.bankcore.identity.domain.Role;
import com.bankcore.identity.domain.User;
import com.bankcore.ledger.domain.LedgerEntry;
import com.bankcore.ledger.domain.LedgerEntryType;
import com.bankcore.ledger.dto.ReconciliationResult;
import com.bankcore.ledger.repository.LedgerEntryRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LedgerServiceTest {

    @Mock
    private LedgerEntryRepository ledgerEntryRepository;

    @Mock
    private AccountRepository accountRepository;

    private LedgerService ledgerService;

    @BeforeEach
    void setUp() {
        ledgerService = new LedgerService(ledgerEntryRepository, accountRepository);
    }

    @Test
    void recordTransferEntries_createsBalancedDebitAndCreditPair() {
        User u = new User("Alice", "alice@example.com", "+14155552671", "hash", Role.CUSTOMER);
        CustomerProfile cp = new CustomerProfile(u, "Alice", "+14155552671");
        Account src = new Account("BC1000000001", cp, AccountType.CURRENT, "USD", new BigDecimal("500.0000"));
        Account dst = new Account("BC2000000002", cp, AccountType.SAVINGS, "USD", new BigDecimal("100.0000"));

        ledgerService.recordTransferEntries(src, dst, "TXN-123", new BigDecimal("150.0000"), "USD", "Rent");

        ArgumentCaptor<LedgerEntry> captor = ArgumentCaptor.forClass(LedgerEntry.class);
        verify(ledgerEntryRepository, times(2)).save(captor.capture());

        List<LedgerEntry> saved = captor.getAllValues();
        assertEquals(LedgerEntryType.DEBIT, saved.get(0).getEntryType());
        assertEquals(src, saved.get(0).getAccount());
        assertEquals(new BigDecimal("150.0000"), saved.get(0).getAmount());

        assertEquals(LedgerEntryType.CREDIT, saved.get(1).getEntryType());
        assertEquals(dst, saved.get(1).getAccount());
        assertEquals(new BigDecimal("150.0000"), saved.get(1).getAmount());
    }

    @Test
    void reconcileAccountBalance_matchingLedger_returnsBalancedTrue() {
        User u = new User("Alice", "alice@example.com", "+14155552671", "hash", Role.CUSTOMER);
        CustomerProfile cp = new CustomerProfile(u, "Alice", "+14155552671");
        Account account = new Account("BC1000000001", cp, AccountType.CURRENT, "USD", new BigDecimal("350.0000"));

        when(accountRepository.findById(1L)).thenReturn(Optional.of(account));
        when(ledgerEntryRepository.sumByAccountIdAndEntryType(1L, LedgerEntryType.CREDIT))
                .thenReturn(new BigDecimal("500.0000"));
        when(ledgerEntryRepository.sumByAccountIdAndEntryType(1L, LedgerEntryType.DEBIT))
                .thenReturn(new BigDecimal("150.0000"));

        ReconciliationResult result = ledgerService.reconcileAccountBalance(1L);

        assertTrue(result.balanced());
        assertEquals(new BigDecimal("350.0000"), result.ledgerNetBalance());
    }
}
