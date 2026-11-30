package com.bankcore.beneficiary.repository;

import com.bankcore.beneficiary.domain.Beneficiary;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BeneficiaryRepository extends JpaRepository<Beneficiary, Long> {

    List<Beneficiary> findAllByCustomerIdOrderByCreatedAtDesc(Long customerId);

    Optional<Beneficiary> findByCustomerIdAndDestinationAccountId(Long customerId, Long destinationAccountId);
}
