package com.duoc.bankbatch.batch.accountload;

import com.duoc.bankbatch.entity.AccountEntity;
import com.duoc.bankbatch.exception.InvalidRecordException;
import com.duoc.bankbatch.model.AccountRecord;
import org.springframework.batch.item.ItemProcessor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

public class AccountRecordProcessor implements ItemProcessor<AccountRecord, AccountEntity> {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ISO_LOCAL_DATE;

    @Override
    public AccountEntity process(AccountRecord record) {
        if (record.getAccountId() == null || record.getAccountId().isBlank()) {
            throw new InvalidRecordException("Missing account id");
        }

        if (record.getBalance() == null || record.getBalance().isBlank()) {
            throw new InvalidRecordException("Missing balance for account " + record.getAccountId());
        }

        BigDecimal balance;
        BigDecimal interestRate;
        LocalDate openDate;

        try {
            balance = new BigDecimal(record.getBalance());
        } catch (Exception ex) {
            throw new InvalidRecordException("Invalid balance for account " + record.getAccountId(), ex);
        }

        try {
            interestRate = new BigDecimal(record.getInterestRate());
        } catch (Exception ex) {
            throw new InvalidRecordException("Invalid interest rate for account " + record.getAccountId(), ex);
        }

        try {
            openDate = LocalDate.parse(record.getOpenDate(), DATE_FORMAT);
        } catch (Exception ex) {
            throw new InvalidRecordException("Invalid open date for account " + record.getAccountId(), ex);
        }

        AccountEntity entity = new AccountEntity();
        entity.setAccountId(record.getAccountId());
        entity.setCustomerId(record.getCustomerId());
        entity.setAccountType(record.getAccountType());
        entity.setBalance(balance);
        entity.setInterestRate(interestRate);
        entity.setOpenDate(openDate);
        entity.setStatus(record.getStatus());
        return entity;
    }
}
