package com.bankcore.beneficiary.service;

import com.bankcore.account.domain.Account;
import com.bankcore.account.domain.AccountStatus;
import com.bankcore.account.domain.AccountType;
import com.bankcore.account.repository.AccountRepository;
import com.bankcore.beneficiary.domain.Beneficiary;
import com.bankcore.beneficiary.domain.BeneficiaryStatus;
import com.bankcore.beneficiary.dto.BeneficiaryResponse;
import com.bankcore.beneficiary.dto.CreateBeneficiaryRequest;
import com.bankcore.beneficiary.dto.UpdateBeneficiaryRequest;
import com.bankcore.beneficiary.exception.InvalidBeneficiaryException;
import com.bankcore.beneficiary.repository.BeneficiaryRepository;
import com.bankcore.customer.domain.CustomerProfile;
import com.bankcore.customer.repository.CustomerProfileRepository;
import com.bankcore.identity.domain.Role;
import com.bankcore.identity.domain.User;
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
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BeneficiaryServiceTest {

    @Mock
    private BeneficiaryRepository beneficiaryRepository;

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private CustomerProfileRepository customerProfileRepository;

    private BeneficiaryService beneficiaryService;

    @BeforeEach
    void setUp() {
        beneficiaryService = new BeneficiaryService(
                beneficiaryRepository,
                accountRepository,
                customerProfileRepository
        );
    }

    @Test
    void addBeneficiary_validDestination_returnsMaskedResponse() {
        User aliceUser = new User("Alice", "alice@example.com", "+14155552671", "hash", Role.CUSTOMER);
        CustomerProfile alice = new CustomerProfile(aliceUser, "Alice", "+14155552671");

        User bobUser = new User("Bob", "bob@example.com", "+14155550000", "hash", Role.CUSTOMER);
        CustomerProfile bob = new CustomerProfile(bobUser, "Bob", "+14155550000");
        Account destAccount = new Account("BC1234567890", bob, AccountType.SAVINGS, "USD", BigDecimal.ZERO);

        when(customerProfileRepository.findByUserEmail("alice@example.com")).thenReturn(Optional.of(alice));
        when(accountRepository.findByAccountNumber("BC1234567890")).thenReturn(Optional.of(destAccount));
        when(beneficiaryRepository.findByCustomerIdAndDestinationAccountId(any(), any())).thenReturn(Optional.empty());
        when(beneficiaryRepository.save(any(Beneficiary.class))).thenAnswer(inv -> inv.getArgument(0));

        BeneficiaryResponse response = beneficiaryService.addBeneficiary(
                "alice@example.com",
                new CreateBeneficiaryRequest("BC1234567890", "Bob Savings")
        );

        assertEquals("Bob Savings", response.nickname());
        assertEquals("****7890", response.maskedDestinationAccountNumber());
        assertEquals("USD", response.currency());
        assertEquals(BeneficiaryStatus.ACTIVE, response.status());
    }

    @Test
    void addBeneficiary_frozenDestinationAccount_throwsInvalidBeneficiaryException() {
        User aliceUser = new User("Alice", "alice@example.com", "+14155552671", "hash", Role.CUSTOMER);
        CustomerProfile alice = new CustomerProfile(aliceUser, "Alice", "+14155552671");

        Account frozenAccount = new Account("BC1234567890", alice, AccountType.SAVINGS, "USD", BigDecimal.ZERO);
        frozenAccount.setStatus(AccountStatus.FROZEN);

        when(customerProfileRepository.findByUserEmail("alice@example.com")).thenReturn(Optional.of(alice));
        when(accountRepository.findByAccountNumber("BC1234567890")).thenReturn(Optional.of(frozenAccount));

        assertThrows(InvalidBeneficiaryException.class, () ->
                beneficiaryService.addBeneficiary(
                        "alice@example.com",
                        new CreateBeneficiaryRequest("BC1234567890", "Frozen Acct")
                ));
    }

    @Test
    void updateNickname_notOwner_throwsAccessDeniedException() {
        User bobUser = new User("Bob", "bob@example.com", "+14155550000", "hash", Role.CUSTOMER);
        CustomerProfile bob = new CustomerProfile(bobUser, "Bob", "+14155550000");
        Account destAccount = new Account("BC1234567890", bob, AccountType.SAVINGS, "USD", BigDecimal.ZERO);
        Beneficiary bobBeneficiary = new Beneficiary(bob, destAccount, "My Savings");

        when(beneficiaryRepository.findById(10L)).thenReturn(Optional.of(bobBeneficiary));

        assertThrows(AccessDeniedException.class, () ->
                beneficiaryService.updateNickname("alice@example.com", 10L, new UpdateBeneficiaryRequest("Hacked")));
    }

    @Test
    void deactivateBeneficiary_owner_setsStatusInactive() {
        User aliceUser = new User("Alice", "alice@example.com", "+14155552671", "hash", Role.CUSTOMER);
        CustomerProfile alice = new CustomerProfile(aliceUser, "Alice", "+14155552671");
        Account destAccount = new Account("BC1234567890", alice, AccountType.SAVINGS, "USD", BigDecimal.ZERO);
        Beneficiary beneficiary = new Beneficiary(alice, destAccount, "Rent");

        when(beneficiaryRepository.findById(5L)).thenReturn(Optional.of(beneficiary));

        beneficiaryService.deactivateBeneficiary("alice@example.com", 5L);

        assertEquals(BeneficiaryStatus.INACTIVE, beneficiary.getStatus());
        verify(beneficiaryRepository).save(beneficiary);
    }

    @Test
    void getMyBeneficiaries_returnsOnlyOwnedBeneficiaries() {
        User aliceUser = new User("Alice", "alice@example.com", "+14155552671", "hash", Role.CUSTOMER);
        CustomerProfile alice = new CustomerProfile(aliceUser, "Alice", "+14155552671");
        Account destAccount = new Account("BC1234567890", alice, AccountType.SAVINGS, "USD", BigDecimal.ZERO);
        Beneficiary beneficiary = new Beneficiary(alice, destAccount, "Rent");

        when(customerProfileRepository.findByUserEmail("alice@example.com")).thenReturn(Optional.of(alice));
        when(beneficiaryRepository.findAllByCustomerIdOrderByCreatedAtDesc(alice.getId()))
                .thenReturn(List.of(beneficiary));

        List<BeneficiaryResponse> result = beneficiaryService.getMyBeneficiaries("alice@example.com");

        assertEquals(1, result.size());
        assertEquals("Rent", result.get(0).nickname());
    }
}
