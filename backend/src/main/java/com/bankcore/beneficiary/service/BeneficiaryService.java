package com.bankcore.beneficiary.service;

import com.bankcore.account.domain.Account;
import com.bankcore.account.domain.AccountStatus;
import com.bankcore.account.repository.AccountRepository;
import com.bankcore.beneficiary.domain.Beneficiary;
import com.bankcore.beneficiary.domain.BeneficiaryStatus;
import com.bankcore.beneficiary.dto.BeneficiaryResponse;
import com.bankcore.beneficiary.dto.CreateBeneficiaryRequest;
import com.bankcore.beneficiary.dto.UpdateBeneficiaryRequest;
import com.bankcore.beneficiary.exception.InvalidBeneficiaryException;
import com.bankcore.beneficiary.repository.BeneficiaryRepository;
import com.bankcore.common.exception.ResourceNotFoundException;
import com.bankcore.customer.domain.CustomerProfile;
import com.bankcore.customer.repository.CustomerProfileRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
public class BeneficiaryService {

    private final BeneficiaryRepository beneficiaryRepository;
    private final AccountRepository accountRepository;
    private final CustomerProfileRepository customerProfileRepository;

    public BeneficiaryService(
            BeneficiaryRepository beneficiaryRepository,
            AccountRepository accountRepository,
            CustomerProfileRepository customerProfileRepository) {
        this.beneficiaryRepository = beneficiaryRepository;
        this.accountRepository = accountRepository;
        this.customerProfileRepository = customerProfileRepository;
    }

    @Transactional
    public BeneficiaryResponse addBeneficiary(String authenticatedEmail, CreateBeneficiaryRequest request) {
        CustomerProfile customer = customerProfileRepository.findByUserEmail(authenticatedEmail)
                .orElseThrow(() -> new ResourceNotFoundException("Customer profile not found"));

        Account destination = accountRepository.findByAccountNumber(request.destinationAccountNumber().trim())
                .orElseThrow(() -> new InvalidBeneficiaryException("Destination account does not exist"));

        if (destination.getStatus() != AccountStatus.ACTIVE) {
            throw new InvalidBeneficiaryException("Destination account is not active");
        }

        Optional<Beneficiary> existingOpt = beneficiaryRepository
                .findByCustomerIdAndDestinationAccountId(customer.getId(), destination.getId());

        if (existingOpt.isPresent()) {
            Beneficiary existing = existingOpt.get();
            if (existing.getStatus() == BeneficiaryStatus.ACTIVE) {
                throw new InvalidBeneficiaryException("Beneficiary already exists for this destination account");
            }
            existing.activate();
            existing.updateNickname(request.nickname().trim());
            return toResponse(beneficiaryRepository.save(existing));
        }

        Beneficiary beneficiary = new Beneficiary(customer, destination, request.nickname().trim());
        return toResponse(beneficiaryRepository.save(beneficiary));
    }

    @Transactional(readOnly = true)
    public List<BeneficiaryResponse> getMyBeneficiaries(String authenticatedEmail) {
        CustomerProfile customer = customerProfileRepository.findByUserEmail(authenticatedEmail)
                .orElseThrow(() -> new ResourceNotFoundException("Customer profile not found"));

        return beneficiaryRepository.findAllByCustomerIdOrderByCreatedAtDesc(customer.getId())
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public BeneficiaryResponse getBeneficiaryById(String authenticatedEmail, Long beneficiaryId) {
        Beneficiary beneficiary = findOwnedBeneficiary(authenticatedEmail, beneficiaryId);
        return toResponse(beneficiary);
    }

    @Transactional
    public BeneficiaryResponse updateNickname(
            String authenticatedEmail,
            Long beneficiaryId,
            UpdateBeneficiaryRequest request) {
        Beneficiary beneficiary = findOwnedBeneficiary(authenticatedEmail, beneficiaryId);
        beneficiary.updateNickname(request.nickname().trim());
        return toResponse(beneficiaryRepository.save(beneficiary));
    }

    @Transactional
    public void deactivateBeneficiary(String authenticatedEmail, Long beneficiaryId) {
        Beneficiary beneficiary = findOwnedBeneficiary(authenticatedEmail, beneficiaryId);
        beneficiary.deactivate();
        beneficiaryRepository.save(beneficiary);
    }

    private Beneficiary findOwnedBeneficiary(String authenticatedEmail, Long beneficiaryId) {
        Beneficiary beneficiary = beneficiaryRepository.findById(beneficiaryId)
                .orElseThrow(() -> new ResourceNotFoundException("Beneficiary not found"));

        String ownerEmail = beneficiary.getCustomer().getUser().getEmail();
        if (!ownerEmail.equals(authenticatedEmail)) {
            throw new AccessDeniedException("You do not have permission to manage this beneficiary");
        }
        return beneficiary;
    }

    private BeneficiaryResponse toResponse(Beneficiary beneficiary) {
        Account dest = beneficiary.getDestinationAccount();
        return new BeneficiaryResponse(
                beneficiary.getId(),
                beneficiary.getNickname(),
                maskAccountNumber(dest.getAccountNumber()),
                dest.getCurrency(),
                beneficiary.getStatus(),
                beneficiary.getCreatedAt(),
                beneficiary.getUpdatedAt()
        );
    }

    private String maskAccountNumber(String accountNumber) {
        if (accountNumber == null || accountNumber.length() <= 4) {
            return "****";
        }
        return "****" + accountNumber.substring(accountNumber.length() - 4);
    }
}
