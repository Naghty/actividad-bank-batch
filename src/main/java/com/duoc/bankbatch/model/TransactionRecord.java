package com.duoc.bankbatch.model;

import lombok.Data;

@Data
public class TransactionRecord {

    private String transactionId;
    private String accountId;
    private String transactionDate;
    private String transactionType;
    private String amount;
    private String currency;
    private String status;
}
