package com.duoc.bankbatch.repository;

import com.duoc.bankbatch.entity.TransactionSummaryEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TransactionSummaryRepository extends JpaRepository<TransactionSummaryEntity, Long> {

    List<TransactionSummaryEntity> findByAccountId(String accountId);
}
