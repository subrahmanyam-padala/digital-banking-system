package com.bankcore.account.repository;

import com.bankcore.account.domain.Account;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AccountRepository extends JpaRepository<Account, Long> {

    List<Account> findAllByCustomerIdOrderByCreatedAtDesc(Long customerId);

    boolean existsByAccountNumber(String accountNumber);
}
