package com.bankcore.customer.repository;

import com.bankcore.customer.domain.CustomerProfile;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CustomerProfileRepository extends JpaRepository<CustomerProfile, Long> {

    Optional<CustomerProfile> findByUserEmail(String email);

    Optional<CustomerProfile> findByUserId(Long userId);
}
