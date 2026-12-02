package com.bankcore.transfer.repository;

import com.bankcore.transfer.domain.Transfer;
import com.bankcore.transfer.domain.TransferStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;

public interface TransferRepository extends JpaRepository<Transfer, Long>, JpaSpecificationExecutor<Transfer> {

    Optional<Transfer> findByCustomerIdAndIdempotencyKey(Long customerId, String idempotencyKey);

    @Query("SELECT COALESCE(SUM(t.amount), 0) FROM Transfer t " +
           "WHERE t.sourceAccount.id = :accountId " +
           "AND t.status = :status " +
           "AND t.createdAt >= :since")
    BigDecimal sumAmountBySourceAccountSince(
            @Param("accountId") Long accountId,
            @Param("status") TransferStatus status,
            @Param("since") Instant since);

    long countByCustomerIdAndCreatedAtAfter(Long customerId, Instant since);

    long countByStatus(TransferStatus status);

    @Query("SELECT COALESCE(SUM(t.amount), 0) FROM Transfer t WHERE t.status = :status")
    BigDecimal sumTotalAmountByStatus(@Param("status") TransferStatus status);
}
