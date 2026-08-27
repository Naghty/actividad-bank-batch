package com.duoc.bankbatch.model;

import lombok.Data;

@Data
public class AccountRecord {

    private String accountId;
    private String customerId;
    private String accountType;
    private String balance;
    private String interestRate;
    private String openDate;
    private String status;
}
