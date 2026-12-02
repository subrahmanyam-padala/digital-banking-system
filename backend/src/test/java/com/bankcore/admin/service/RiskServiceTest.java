package com.bankcore.admin.service;

import com.bankcore.account.domain.Account;
import com.bankcore.account.domain.AccountType;
import com.bankcore.account.repository.AccountRepository;
import com.bankcore.admin.domain.RiskFlag;
import com.bankcore.admin.domain.RiskFlagStatus;
import com.bankcore.admin.dto.RiskFlagResponse;
import com.bankcore.admin.repository.RiskFlagRepository;
import com.bankcore.audit.domain.AuditOutcome;
import com.bankcore.audit.service.AuditService;
import com.bankcore.beneficiary.domain.Beneficiary;
import com.bankcore.customer.domain.CustomerProfile;
import com.bankcore.identity.domain.Role;
import com.bankcore.identity.domain.User;
import com.bankcore.transfer.domain.Transfer;
import com.bankcore.transfer.domain.TransferStatus;
import com.bankcore.transfer.repository.TransferRepository;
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
class RiskServiceTest {

    @Mock
    private RiskFlagRepository riskFlagRepository;
    @Mock
    private AccountRepository accountRepository;
    @Mock
    private TransferRepository transferRepository;
    @Mock
    private AuditService auditService;

    private RiskService riskService;

    @BeforeEach
    void setUp() {
        riskService = new RiskService(riskFlagRepository, accountRepository, transferRepository, auditService);
    }

    @Test
    void evaluateTransfer_highValueTransfer_createsRiskFlag() {
        User u = new User("Alice", "alice@example.com", "+14155552671", "hash", Role.CUSTOMER);
        CustomerProfile alice = new CustomerProfile(u, "Alice", "+14155552671");
        ReflectionTestUtils.setField(alice, "id", 1L);
        Account src = new Account("BC1000000001", alice, AccountType.CURRENT, "USD", new BigDecimal("9000.0000"));
        Account dst = new Account("BC2000000002", alice, AccountType.SAVINGS, "USD", BigDecimal.ZERO);
        Beneficiary ben = new Beneficiary(alice, dst, "Savings");
        Transfer t = new Transfer(
                "TXN-HIGH", alice, src, dst, ben,
                new BigDecimal("6000.0000"), "USD", "Big transfer",
                TransferStatus.COMPLETED, "k1", "h1"
        );

        when(transferRepository.countByCustomerIdAndCreatedAtAfter(eq(1L), any())).thenReturn(1L);

        riskService.evaluateTransfer(t);

        verify(riskFlagRepository, times(1)).save(any(RiskFlag.class));
    }

    @Test
    void markReviewed_updatesStatusAndRecordsAudit() {
        User u = new User("Alice", "alice@example.com", "+14155552671", "hash", Role.CUSTOMER);
        CustomerProfile alice = new CustomerProfile(u, "Alice", "+14155552671");
        ReflectionTestUtils.setField(alice, "id", 1L);
        RiskFlag flag = new RiskFlag("TXN-HIGH", alice, "HIGH_VALUE_TRANSFER", "Amount >= 5000");
        ReflectionTestUtils.setField(flag, "id", 55L);

        when(riskFlagRepository.findById(55L)).thenReturn(Optional.of(flag));
        when(riskFlagRepository.save(any(RiskFlag.class))).thenAnswer(inv -> inv.getArgument(0));

        RiskFlagResponse response = riskService.markReviewed("admin@example.com", 55L);

        assertEquals(RiskFlagStatus.REVIEWED, response.status());
        assertEquals("admin@example.com", response.reviewedBy());
        verify(auditService).record("admin@example.com", "REVIEW_RISK_FLAG", "RiskFlag", "55", AuditOutcome.SUCCESS);
    }
}
