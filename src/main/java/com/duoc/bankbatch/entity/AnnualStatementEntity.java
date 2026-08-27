package com.duoc.bankbatch.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Entity
@Table(name = "annual_statement")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AnnualStatementEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "account_id")
    private String accountId;

    @Column(name = "year")
    private int year;

    @Column(name = "total_deposits")
    private BigDecimal totalDeposits;

    @Column(name = "total_withdrawals")
    private BigDecimal totalWithdrawals;

    @Column(name = "transaction_count")
    private int transactionCount;

    @Column(name = "closing_balance")
    private BigDecimal closingBalance;
}
