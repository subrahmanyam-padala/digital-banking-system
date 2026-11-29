package com.bankcore.customer.service;

import com.bankcore.common.exception.ResourceNotFoundException;
import com.bankcore.customer.domain.CustomerProfile;
import com.bankcore.customer.dto.CustomerProfileResponse;
import com.bankcore.customer.dto.UpdateCustomerProfileRequest;
import com.bankcore.customer.repository.CustomerProfileRepository;
import com.bankcore.identity.domain.Role;
import com.bankcore.identity.domain.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CustomerProfileServiceTest {

    @Mock
    private CustomerProfileRepository customerProfileRepository;

    private CustomerProfileService customerProfileService;

    @BeforeEach
    void setUp() {
        customerProfileService = new CustomerProfileService(customerProfileRepository);
    }

    @Test
    void getMyProfile_existingCustomer_returnsProfile() {
        User user = new User("Alice", "alice@example.com", "+14155552671", "hash", Role.CUSTOMER);
        CustomerProfile profile = new CustomerProfile(user, "Alice", "+14155552671");
        when(customerProfileRepository.findByUserEmail("alice@example.com")).thenReturn(Optional.of(profile));

        CustomerProfileResponse response = customerProfileService.getMyProfile("alice@example.com");

        assertEquals("alice@example.com", response.email());
        assertEquals("Alice", response.fullName());
        assertEquals("+14155552671", response.phone());
    }

    @Test
    void getMyProfile_missingProfile_throwsResourceNotFoundException() {
        when(customerProfileRepository.findByUserEmail("unknown@example.com")).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> customerProfileService.getMyProfile("unknown@example.com"));
    }

    @Test
    void updateMyProfile_validRequest_updatesPermittedFieldsOnly() {
        User user = new User("Alice", "alice@example.com", "+14155552671", "hash", Role.CUSTOMER);
        CustomerProfile profile = new CustomerProfile(user, "Alice", "+14155552671");
        when(customerProfileRepository.findByUserEmail("alice@example.com")).thenReturn(Optional.of(profile));
        when(customerProfileRepository.save(any(CustomerProfile.class))).thenAnswer(inv -> inv.getArgument(0));

        UpdateCustomerProfileRequest request = new UpdateCustomerProfileRequest(
                "Alice M. Johnson",
                "+14155559999",
                "123 Market St",
                "San Francisco",
                "CA",
                "94105",
                "USA"
        );

        CustomerProfileResponse response = customerProfileService.updateMyProfile("alice@example.com", request);

        assertEquals("Alice M. Johnson", response.fullName());
        assertEquals("+14155559999", response.phone());
        assertEquals("123 Market St", response.address());
        assertEquals("San Francisco", response.city());
        assertEquals("alice@example.com", response.email());
    }
}
