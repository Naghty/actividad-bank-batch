package com.duoc.bankbatch.repository;

import com.duoc.bankbatch.entity.BatchErrorLogEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BatchErrorLogRepository extends JpaRepository<BatchErrorLogEntity, Long> {
}
