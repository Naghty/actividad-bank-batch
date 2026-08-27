package com.duoc.bankbatch.repository;

import com.duoc.bankbatch.entity.AccountEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AccountRepository extends JpaRepository<AccountEntity, String> {

    List<AccountEntity> findByStatusOrderByAccountIdAsc(String status);
}
