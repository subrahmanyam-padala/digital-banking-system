package com.bankcore.account.repository;

import com.bankcore.account.domain.AccountAuditLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AccountAuditLogRepository extends JpaRepository<AccountAuditLog, Long> {

    List<AccountAuditLog> findAllByAccountIdOrderByCreatedAtDesc(Long accountId);
}
