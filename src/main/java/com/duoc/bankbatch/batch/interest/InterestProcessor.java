package com.duoc.bankbatch.batch.interest;

import com.duoc.bankbatch.entity.AccountEntity;
import com.duoc.bankbatch.exception.InvalidRecordException;
import org.springframework.batch.item.ItemProcessor;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;

public class InterestProcessor implements ItemProcessor<AccountEntity, AccountEntity> {

    private final BigDecimal savingsRate;
    private final BigDecimal loanRate;

    public InterestProcessor(BigDecimal savingsRate, BigDecimal loanRate) {
        this.savingsRate = savingsRate;
        this.loanRate = loanRate;
    }

    @Override
    public AccountEntity process(AccountEntity account) {
        if (account.getBalance() == null) {
            throw new InvalidRecordException("Missing balance for account " + account.getAccountId());
        }

        BigDecimal rate = "LOAN".equalsIgnoreCase(account.getAccountType()) ? loanRate : savingsRate;
        BigDecimal interest = account.getBalance().abs().multiply(rate).setScale(2, RoundingMode.HALF_UP);

        BigDecimal newBalance;
        if ("LOAN".equalsIgnoreCase(account.getAccountType())) {
            newBalance = account.getBalance().subtract(interest);
        } else {
            newBalance = account.getBalance().add(interest);
        }

        account.setBalance(newBalance);
        account.setLastInterestApplied(LocalDate.now());
        return account;
    }
}
