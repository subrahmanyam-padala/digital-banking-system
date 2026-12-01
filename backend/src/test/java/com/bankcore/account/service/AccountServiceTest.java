package com.bankcore.account.service;

import com.bankcore.account.domain.Account;
import com.bankcore.account.domain.AccountAuditLog;
import com.bankcore.account.domain.AccountStatus;
import com.bankcore.account.domain.AccountType;
import com.bankcore.account.dto.AccountResponse;
import com.bankcore.account.dto.CreateAccountRequest;
import com.bankcore.account.repository.AccountAuditLogRepository;
import com.bankcore.account.repository.AccountRepository;
import com.bankcore.audit.service.AuditService;
import com.bankcore.customer.domain.CustomerProfile;
import com.bankcore.customer.repository.CustomerProfileRepository;
import com.bankcore.identity.domain.Role;
import com.bankcore.identity.domain.User;
import com.bankcore.ledger.service.LedgerService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AccountServiceTest {

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private AccountAuditLogRepository accountAuditLogRepository;

    @Mock
    private CustomerProfileRepository customerProfileRepository;

    @Mock
    private LedgerService ledgerService;

    @Mock
    private AuditService auditService;

    private AccountService accountService;

    @BeforeEach
    void setUp() {
        accountService = new AccountService(
                accountRepository,
                accountAuditLogRepository,
                customerProfileRepository,
                ledgerService,
                auditService
        );
    }

    @Test
    void createAccount_validRequest_createsAccountMasksNumberAndLogsAudit() {
        User user = new User("Alice", "alice@example.com", "+14155552671", "hash", Role.CUSTOMER);
        CustomerProfile profile = new CustomerProfile(user, "Alice", "+14155552671");

        when(customerProfileRepository.findByUserEmail("alice@example.com")).thenReturn(Optional.of(profile));
        when(accountRepository.existsByAccountNumber(anyString())).thenReturn(false);
        when(accountRepository.save(any(Account.class))).thenAnswer(inv -> inv.getArgument(0));

        CreateAccountRequest request = new CreateAccountRequest(
                AccountType.SAVINGS,
                "USD",
                new BigDecimal("500.00")
        );

        AccountResponse response = accountService.createAccount("alice@example.com", request);

        assertTrue(response.maskedAccountNumber().startsWith("****"));
        assertEquals(8, response.maskedAccountNumber().length());
        assertEquals(AccountType.SAVINGS, response.accountType());
        assertEquals("USD", response.currency());
        assertEquals(new BigDecimal("500.0000"), response.balance());
        assertEquals(AccountStatus.ACTIVE, response.status());
        verify(accountAuditLogRepository).save(any(AccountAuditLog.class));
    }

    @Test
    void getMyAccounts_returnsCustomerAccounts() {
        User user = new User("Alice", "alice@example.com", "+14155552671", "hash", Role.CUSTOMER);
        CustomerProfile profile = new CustomerProfile(user, "Alice", "+14155552671");
        Account account = new Account("BC1234567890", profile, AccountType.CURRENT, "USD", new BigDecimal("100.0000"));

        when(customerProfileRepository.findByUserEmail("alice@example.com")).thenReturn(Optional.of(profile));
        when(accountRepository.findAllByCustomerIdOrderByCreatedAtDesc(profile.getId())).thenReturn(List.of(account));

        List<AccountResponse> accounts = accountService.getMyAccounts("alice@example.com");

        assertEquals(1, accounts.size());
        assertEquals("****7890", accounts.get(0).maskedAccountNumber());
    }

    @Test
    void getAccountById_differentOwner_throwsAccessDeniedException() {
        User owner = new User("Bob", "bob@example.com", "+14155550000", "hash", Role.CUSTOMER);
        CustomerProfile bobProfile = new CustomerProfile(owner, "Bob", "+14155550000");
        Account bobAccount = new Account("BC9999991234", bobProfile, AccountType.SAVINGS, "USD", BigDecimal.ZERO);

        when(accountRepository.findById(42L)).thenReturn(Optional.of(bobAccount));

        assertThrows(AccessDeniedException.class,
                () -> accountService.getAccountById("alice@example.com", 42L));
    }
}
