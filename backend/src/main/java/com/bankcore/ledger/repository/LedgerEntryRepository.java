package com.bankcore.ledger.repository;

import com.bankcore.ledger.domain.LedgerEntry;
import com.bankcore.ledger.domain.LedgerEntryType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;

public interface LedgerEntryRepository extends JpaRepository<LedgerEntry, Long> {

    List<LedgerEntry> findAllByTransferReference(String transferReference);

    @Query("SELECT COALESCE(SUM(e.amount), 0) FROM LedgerEntry e " +
           "WHERE e.account.id = :accountId AND e.entryType = :entryType")
    BigDecimal sumByAccountIdAndEntryType(
            @Param("accountId") Long accountId,
            @Param("entryType") LedgerEntryType entryType);
}
