package com.duoc.bankbatch.batch.annualstatement;

import com.duoc.bankbatch.entity.AccountEntity;
import com.duoc.bankbatch.entity.AnnualStatementEntity;
import com.duoc.bankbatch.entity.TransactionSummaryEntity;
import com.duoc.bankbatch.repository.TransactionSummaryRepository;
import org.springframework.batch.item.ItemProcessor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public class AnnualStatementProcessor implements ItemProcessor<AccountEntity, AnnualStatementEntity> {

    private final TransactionSummaryRepository transactionSummaryRepository;
    private final int year;

    public AnnualStatementProcessor(TransactionSummaryRepository transactionSummaryRepository, int year) {
        this.transactionSummaryRepository = transactionSummaryRepository;
        this.year = year;
    }

    @Override
    public AnnualStatementEntity process(AccountEntity account) {
        List<TransactionSummaryEntity> transactions =
                transactionSummaryRepository.findByAccountId(account.getAccountId());

        BigDecimal deposits = BigDecimal.ZERO;
        BigDecimal withdrawals = BigDecimal.ZERO;
        int count = 0;

        for (TransactionSummaryEntity transaction : transactions) {
            LocalDate date = transaction.getTransactionDate();
            if (date == null || date.getYear() != year) {
                continue;
            }
            count++;
            if ("DEPOSIT".equalsIgnoreCase(transaction.getTransactionType())) {
                deposits = deposits.add(transaction.getAmount());
            } else if ("WITHDRAWAL".equalsIgnoreCase(transaction.getTransactionType())) {
                withdrawals = withdrawals.add(transaction.getAmount());
            }
        }

        AnnualStatementEntity statement = new AnnualStatementEntity();
        statement.setAccountId(account.getAccountId());
        statement.setYear(year);
        statement.setTotalDeposits(deposits);
        statement.setTotalWithdrawals(withdrawals);
        statement.setTransactionCount(count);
        statement.setClosingBalance(account.getBalance());
        return statement;
    }
}
