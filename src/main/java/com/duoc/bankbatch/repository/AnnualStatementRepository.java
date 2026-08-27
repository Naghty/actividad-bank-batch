package com.duoc.bankbatch.repository;

import com.duoc.bankbatch.entity.AnnualStatementEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AnnualStatementRepository extends JpaRepository<AnnualStatementEntity, Long> {
}
