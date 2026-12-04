package com.bankcore.transfer.service;

import com.bankcore.account.domain.Account;
import com.bankcore.account.domain.AccountStatus;
import com.bankcore.account.domain.AccountType;
import com.bankcore.account.repository.AccountRepository;
import com.bankcore.admin.service.RiskService;
import com.bankcore.audit.service.AuditService;
import com.bankcore.beneficiary.domain.Beneficiary;
import com.bankcore.beneficiary.repository.BeneficiaryRepository;
import com.bankcore.customer.domain.CustomerProfile;
import com.bankcore.customer.repository.CustomerProfileRepository;
import com.bankcore.identity.domain.Role;
import com.bankcore.identity.domain.User;
import com.bankcore.ledger.service.LedgerService;
import com.bankcore.notification.service.NotificationService;
import com.bankcore.transfer.domain.Transfer;
import com.bankcore.transfer.domain.TransferStatus;
import com.bankcore.transfer.dto.TransferReceiptResponse;
import com.bankcore.transfer.dto.TransferRequest;
import com.bankcore.transfer.exception.IdempotencyConflictException;
import com.bankcore.transfer.exception.TransferValidationException;
import com.bankcore.transfer.repository.TransferRepository;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TransferServiceTest {

    @Mock
    private TransferRepository transferRepository;
    @Mock
    private AccountRepository accountRepository;
    @Mock
    private BeneficiaryRepository beneficiaryRepository;
    @Mock
    private CustomerProfileRepository customerProfileRepository;
    @Mock
    private LedgerService ledgerService;
    @Mock
    private AuditService auditService;
    @Mock
    private RiskService riskService;
    @Mock
    private NotificationService notificationService;

    private TransferService transferService;

    private CustomerProfile alice;
    private Account sourceAccount;
    private Account destAccount;
    private Beneficiary beneficiary;

    @BeforeEach
    void setUp() {
        transferService = new TransferService(
                transferRepository,
                accountRepository,
                beneficiaryRepository,
                customerProfileRepository,
                ledgerService,
                auditService,
                riskService,
                notificationService,
                new SimpleMeterRegistry(),
                new BigDecimal("10000.00"),
                new BigDecimal("25000.00")
        );

        User aliceUser = new User("Alice", "alice@example.com", "+14155552671", "hash", Role.CUSTOMER);
        alice = new CustomerProfile(aliceUser, "Alice", "+14155552671");
        ReflectionTestUtils.setField(alice, "id", 1L);

        User bobUser = new User("Bob", "bob@example.com", "+14155550000", "hash", Role.CUSTOMER);
        CustomerProfile bob = new CustomerProfile(bobUser, "Bob", "+14155550000");
        ReflectionTestUtils.setField(bob, "id", 2L);

        sourceAccount = new Account("BC1000000001", alice, AccountType.CURRENT, "USD", new BigDecimal("1000.0000"));
        ReflectionTestUtils.setField(sourceAccount, "id", 10L);

        destAccount = new Account("BC2000000002", bob, AccountType.SAVINGS, "USD", new BigDecimal("200.0000"));
        ReflectionTestUtils.setField(destAccount, "id", 20L);

        beneficiary = new Beneficiary(alice, destAccount, "Bob Savings");
        ReflectionTestUtils.setField(beneficiary, "id", 100L);
    }

    @Test
    void executeTransfer_validRequest_debitsSourceCreditsDestAndReturnsReceipt() {
        TransferRequest request = new TransferRequest(10L, 100L, new BigDecimal("250.00"), "USD", "Rent");

        when(customerProfileRepository.findByUserEmail("alice@example.com")).thenReturn(Optional.of(alice));
        when(transferRepository.findByCustomerIdAndIdempotencyKey(1L, "key-1")).thenReturn(Optional.empty());
        when(beneficiaryRepository.findById(100L)).thenReturn(Optional.of(beneficiary));
        when(accountRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(sourceAccount));
        when(accountRepository.findByIdForUpdate(20L)).thenReturn(Optional.of(destAccount));
        when(transferRepository.sumAmountBySourceAccountSince(eq(10L), eq(TransferStatus.COMPLETED), any()))
                .thenReturn(BigDecimal.ZERO);
        when(transferRepository.save(any(Transfer.class))).thenAnswer(inv -> inv.getArgument(0));

        TransferReceiptResponse receipt = transferService.executeTransfer("alice@example.com", "key-1", request);

        assertEquals(TransferStatus.COMPLETED, receipt.status());
        assertEquals(new BigDecimal("750.0000"), sourceAccount.getBalance());
        assertEquals(new BigDecimal("450.0000"), destAccount.getBalance());
        assertEquals("****0001", receipt.maskedSourceAccount());
        assertEquals("****0002", receipt.maskedDestinationAccount());
        assertTrue(receipt.transferReference().startsWith("TXN-"));
    }

    @Test
    void executeTransfer_insufficientBalance_throwsValidationException() {
        TransferRequest request = new TransferRequest(10L, 100L, new BigDecimal("5000.00"), "USD", "Too much");

        when(customerProfileRepository.findByUserEmail("alice@example.com")).thenReturn(Optional.of(alice));
        when(transferRepository.findByCustomerIdAndIdempotencyKey(1L, "key-2")).thenReturn(Optional.empty());
        when(beneficiaryRepository.findById(100L)).thenReturn(Optional.of(beneficiary));
        when(accountRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(sourceAccount));
        when(accountRepository.findByIdForUpdate(20L)).thenReturn(Optional.of(destAccount));
        when(transferRepository.sumAmountBySourceAccountSince(eq(10L), eq(TransferStatus.COMPLETED), any()))
                .thenReturn(BigDecimal.ZERO);

        assertThrows(TransferValidationException.class,
                () -> transferService.executeTransfer("alice@example.com", "key-2", request));
        assertEquals(new BigDecimal("1000.0000"), sourceAccount.getBalance());
    }

    @Test
    void executeTransfer_inactiveBeneficiary_throwsValidationException() {
        beneficiary.deactivate();
        TransferRequest request = new TransferRequest(10L, 100L, new BigDecimal("50.00"), "USD", "Test");

        when(customerProfileRepository.findByUserEmail("alice@example.com")).thenReturn(Optional.of(alice));
        when(transferRepository.findByCustomerIdAndIdempotencyKey(1L, "key-3")).thenReturn(Optional.empty());
        when(beneficiaryRepository.findById(100L)).thenReturn(Optional.of(beneficiary));

        assertThrows(TransferValidationException.class,
                () -> transferService.executeTransfer("alice@example.com", "key-3", request));
    }

    @Test
    void executeTransfer_frozenSourceAccount_throwsValidationException() {
        sourceAccount.setStatus(AccountStatus.FROZEN);
        TransferRequest request = new TransferRequest(10L, 100L, new BigDecimal("50.00"), "USD", "Test");

        when(customerProfileRepository.findByUserEmail("alice@example.com")).thenReturn(Optional.of(alice));
        when(transferRepository.findByCustomerIdAndIdempotencyKey(1L, "key-4")).thenReturn(Optional.empty());
        when(beneficiaryRepository.findById(100L)).thenReturn(Optional.of(beneficiary));
        when(accountRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(sourceAccount));
        when(accountRepository.findByIdForUpdate(20L)).thenReturn(Optional.of(destAccount));

        assertThrows(TransferValidationException.class,
                () -> transferService.executeTransfer("alice@example.com", "key-4", request));
    }

    @Test
    void executeTransfer_sameIdempotencyKeySamePayload_returnsExistingReceipt() {
        TransferRequest request = new TransferRequest(10L, 100L, new BigDecimal("100.00"), "USD", "Rent");
        when(customerProfileRepository.findByUserEmail("alice@example.com")).thenReturn(Optional.of(alice));

        // First execution
        when(transferRepository.findByCustomerIdAndIdempotencyKey(1L, "key-dup")).thenReturn(Optional.empty());
        when(beneficiaryRepository.findById(100L)).thenReturn(Optional.of(beneficiary));
        when(accountRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(sourceAccount));
        when(accountRepository.findByIdForUpdate(20L)).thenReturn(Optional.of(destAccount));
        when(transferRepository.sumAmountBySourceAccountSince(eq(10L), eq(TransferStatus.COMPLETED), any()))
                .thenReturn(BigDecimal.ZERO);
        when(transferRepository.save(any(Transfer.class))).thenAnswer(inv -> {
            Transfer t = inv.getArgument(0);
            when(transferRepository.findByCustomerIdAndIdempotencyKey(1L, "key-dup")).thenReturn(Optional.of(t));
            return t;
        });

        TransferReceiptResponse first = transferService.executeTransfer("alice@example.com", "key-dup", request);
        TransferReceiptResponse second = transferService.executeTransfer("alice@example.com", "key-dup", request);

        assertEquals(first.transferReference(), second.transferReference());
        assertEquals(new BigDecimal("900.0000"), sourceAccount.getBalance());
    }

    @Test
    void executeTransfer_sameIdempotencyKeyDifferentPayload_throwsConflict() {
        TransferRequest original = new TransferRequest(10L, 100L, new BigDecimal("100.00"), "USD", "Rent");
        Transfer existing = new Transfer(
                "TXN-EXISTING", alice, sourceAccount, destAccount, beneficiary,
                new BigDecimal("100.0000"), "USD", "Rent", TransferStatus.COMPLETED, "key-conflict",
                "different-hash"
        );
        when(customerProfileRepository.findByUserEmail("alice@example.com")).thenReturn(Optional.of(alice));
        when(transferRepository.findByCustomerIdAndIdempotencyKey(1L, "key-conflict"))
                .thenReturn(Optional.of(existing));

        assertThrows(IdempotencyConflictException.class,
                () -> transferService.executeTransfer("alice@example.com", "key-conflict", original));
    }

    @Test
    void accountDebit_neverAllowsNegativeBalance() {
        assertThrows(IllegalStateException.class,
                () -> sourceAccount.debit(new BigDecimal("1000.0001")));
        assertEquals(new BigDecimal("1000.0000"), sourceAccount.getBalance());
    }
}
