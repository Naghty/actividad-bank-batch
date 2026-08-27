package com.duoc.bankbatch.batch.dailytransactions;

import com.duoc.bankbatch.entity.TransactionSummaryEntity;
import com.duoc.bankbatch.exception.InvalidRecordException;
import com.duoc.bankbatch.model.TransactionRecord;
import com.duoc.bankbatch.repository.AccountRepository;
import org.springframework.batch.item.ItemProcessor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

public class TransactionProcessor implements ItemProcessor<TransactionRecord, TransactionSummaryEntity> {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ISO_LOCAL_DATE;
    private static final BigDecimal LARGE_AMOUNT_THRESHOLD = new BigDecimal("5000000");

    private final AccountRepository accountRepository;

    public TransactionProcessor(AccountRepository accountRepository) {
        this.accountRepository = accountRepository;
    }

    @Override
    public TransactionSummaryEntity process(TransactionRecord record) {
        if (record.getAccountId() == null || record.getAccountId().isBlank()) {
            throw new InvalidRecordException("Missing account id in transaction " + record.getTransactionId());
        }

        if (!accountRepository.existsById(record.getAccountId())) {
            throw new InvalidRecordException("Unknown account id " + record.getAccountId());
        }

        LocalDate transactionDate;
        try {
            transactionDate = LocalDate.parse(record.getTransactionDate(), DATE_FORMAT);
        } catch (Exception ex) {
            throw new InvalidRecordException("Invalid date format for transaction " + record.getTransactionId(), ex);
        }

        BigDecimal amount;
        try {
            amount = new BigDecimal(record.getAmount());
        } catch (Exception ex) {
            throw new InvalidRecordException("Invalid amount for transaction " + record.getTransactionId(), ex);
        }

        boolean anomaly = false;
        String anomalyReason = null;

        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            anomaly = true;
            anomalyReason = "Non positive amount";
        } else if (amount.compareTo(LARGE_AMOUNT_THRESHOLD) > 0) {
            anomaly = true;
            anomalyReason = "Amount above threshold";
        }

        TransactionSummaryEntity entity = new TransactionSummaryEntity();
        entity.setTransactionId(record.getTransactionId());
        entity.setAccountId(record.getAccountId());
        entity.setTransactionDate(transactionDate);
        entity.setTransactionType(record.getTransactionType());
        entity.setAmount(amount);
        entity.setCurrency(record.getCurrency());
        entity.setAnomaly(anomaly);
        entity.setAnomalyReason(anomalyReason);

        return entity;
    }
}
