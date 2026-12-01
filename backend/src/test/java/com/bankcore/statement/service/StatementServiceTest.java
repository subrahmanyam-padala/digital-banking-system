package com.bankcore.statement.service;

import com.bankcore.account.domain.Account;
import com.bankcore.account.domain.AccountType;
import com.bankcore.account.repository.AccountRepository;
import com.bankcore.beneficiary.domain.Beneficiary;
import com.bankcore.customer.domain.CustomerProfile;
import com.bankcore.identity.domain.Role;
import com.bankcore.identity.domain.User;
import com.bankcore.statement.dto.TransactionDirection;
import com.bankcore.statement.dto.TransactionHistoryResponse;
import com.bankcore.transfer.domain.Transfer;
import com.bankcore.transfer.domain.TransferStatus;
import com.bankcore.transfer.exception.TransferValidationException;
import com.bankcore.transfer.repository.TransferRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StatementServiceTest {

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private TransferRepository transferRepository;

    private StatementService statementService;
    private Account aliceAccount;
    private Account bobAccount;
    private CustomerProfile alice;

    @BeforeEach
    void setUp() {
        statementService = new StatementService(accountRepository, transferRepository);

        User aliceUser = new User("Alice", "alice@example.com", "+14155552671", "hash", Role.CUSTOMER);
        alice = new CustomerProfile(aliceUser, "Alice", "+14155552671");
        aliceAccount = new Account("BC1000000001", alice, AccountType.CURRENT, "USD", new BigDecimal("1000.0000"));
        ReflectionTestUtils.setField(aliceAccount, "id", 10L);

        User bobUser = new User("Bob", "bob@example.com", "+14155550000", "hash", Role.CUSTOMER);
        CustomerProfile bob = new CustomerProfile(bobUser, "Bob", "+14155550000");
        bobAccount = new Account("BC2000000002", bob, AccountType.SAVINGS, "USD", new BigDecimal("500.0000"));
        ReflectionTestUtils.setField(bobAccount, "id", 20L);
    }

    @Test
    void getTransactions_emptyResults_returnsEmptyPage() {
        when(accountRepository.findById(10L)).thenReturn(Optional.of(aliceAccount));
        when(transferRepository.findAll(any(Specification.class), any(Pageable.class)))
                .thenReturn(Page.empty());

        Page<TransactionHistoryResponse> result = statementService.getTransactions(
                "alice@example.com", 10L, TransactionDirection.ALL, null, null, null, PageRequest.of(0, 20));

        assertTrue(result.isEmpty());
    }

    @Test
    void getTransactions_invalidDateRange_throwsValidationException() {
        Instant now = Instant.now();
        Instant yesterday = now.minus(1, ChronoUnit.DAYS);

        assertThrows(TransferValidationException.class, () ->
                statementService.getTransactions(
                        "alice@example.com", 10L, TransactionDirection.ALL, null, now, yesterday, PageRequest.of(0, 20)));
    }

    @Test
    void getTransactions_notOwner_throwsAccessDeniedException() {
        when(accountRepository.findById(20L)).thenReturn(Optional.of(bobAccount));

        assertThrows(AccessDeniedException.class, () ->
                statementService.getTransactions(
                        "alice@example.com", 20L, TransactionDirection.ALL, null, null, null, PageRequest.of(0, 20)));
    }

    @Test
    void generateCsvStatement_validRange_formatsHeaderAndRowsCorrectly() {
        Beneficiary ben = new Beneficiary(alice, bobAccount, "Bob");
        Transfer t = new Transfer(
                "TXN-ABC123", alice, aliceAccount, bobAccount, ben,
                new BigDecimal("125.5000"), "USD", "Dinner, drinks",
                TransferStatus.COMPLETED, "k1", "h1"
        );
        ReflectionTestUtils.setField(t, "createdAt", Instant.parse("2026-12-01T00:00:00Z"));

        when(accountRepository.findById(10L)).thenReturn(Optional.of(aliceAccount));
        when(transferRepository.findAll(any(Specification.class), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(t)));

        String csv = statementService.generateCsvStatement(
                "alice@example.com",
                10L,
                Instant.parse("2026-11-01T00:00:00Z"),
                Instant.parse("2026-12-01T23:59:59Z")
        );

        assertTrue(csv.startsWith("TransferReference,Direction,SourceAccount,DestinationAccount,Amount,Currency,Status,Description,Timestamp\n"));
        assertTrue(csv.contains("TXN-ABC123,OUTGOING,****0001,****0002,125.5000,USD,COMPLETED,\"Dinner, drinks\",2026-12-01T00:00:00Z"));
    }
}
