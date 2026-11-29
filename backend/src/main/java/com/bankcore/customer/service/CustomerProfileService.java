package com.bankcore.customer.service;

import com.bankcore.common.exception.ResourceNotFoundException;
import com.bankcore.customer.domain.CustomerProfile;
import com.bankcore.customer.dto.CustomerProfileResponse;
import com.bankcore.customer.dto.UpdateCustomerProfileRequest;
import com.bankcore.customer.repository.CustomerProfileRepository;
import com.bankcore.identity.domain.User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CustomerProfileService {

    private final CustomerProfileRepository customerProfileRepository;

    public CustomerProfileService(CustomerProfileRepository customerProfileRepository) {
        this.customerProfileRepository = customerProfileRepository;
    }

    @Transactional
    public CustomerProfile createProfileForUser(User user) {
        CustomerProfile profile = new CustomerProfile(user, user.getFullName(), user.getPhone());
        return customerProfileRepository.save(profile);
    }

    @Transactional(readOnly = true)
    public CustomerProfileResponse getMyProfile(String authenticatedEmail) {
        CustomerProfile profile = customerProfileRepository.findByUserEmail(authenticatedEmail)
                .orElseThrow(() -> new ResourceNotFoundException("Customer profile not found"));
        return toResponse(profile);
    }

    @Transactional
    public CustomerProfileResponse updateMyProfile(String authenticatedEmail, UpdateCustomerProfileRequest request) {
        CustomerProfile profile = customerProfileRepository.findByUserEmail(authenticatedEmail)
                .orElseThrow(() -> new ResourceNotFoundException("Customer profile not found"));

        profile.updatePermittedFields(
                request.fullName().trim(),
                request.phone().trim(),
                trimOrNull(request.address()),
                trimOrNull(request.city()),
                trimOrNull(request.state()),
                trimOrNull(request.postalCode()),
                trimOrNull(request.country())
        );

        CustomerProfile saved = customerProfileRepository.save(profile);
        return toResponse(saved);
    }

    private CustomerProfileResponse toResponse(CustomerProfile profile) {
        User user = profile.getUser();
        return new CustomerProfileResponse(
                profile.getId(),
                user.getId(),
                user.getEmail(),
                profile.getFullName(),
                profile.getPhone(),
                profile.getAddress(),
                profile.getCity(),
                profile.getState(),
                profile.getPostalCode(),
                profile.getCountry(),
                profile.getCreatedAt(),
                profile.getUpdatedAt()
        );
    }

    private String trimOrNull(String value) {
        return value == null ? null : value.trim();
    }
}
