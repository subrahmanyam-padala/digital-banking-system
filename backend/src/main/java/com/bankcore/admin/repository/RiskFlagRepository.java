package com.bankcore.admin.repository;

import com.bankcore.admin.domain.RiskFlag;
import com.bankcore.admin.domain.RiskFlagStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RiskFlagRepository extends JpaRepository<RiskFlag, Long> {

    List<RiskFlag> findAllByOrderByCreatedAtDesc();

    long countByStatus(RiskFlagStatus status);
}
