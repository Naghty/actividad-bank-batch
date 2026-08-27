package com.duoc.bankbatch.policy;

import com.duoc.bankbatch.exception.InvalidRecordException;
import org.springframework.batch.core.step.skip.SkipLimitExceededException;
import org.springframework.batch.core.step.skip.SkipPolicy;
import org.springframework.batch.item.file.FlatFileParseException;

public class BankBatchSkipPolicy implements SkipPolicy {

    private final int skipLimit;
    private int skipCount = 0;

    public BankBatchSkipPolicy(int skipLimit) {
        this.skipLimit = skipLimit;
    }

    @Override
    public boolean shouldSkip(Throwable throwable, long skipCountFromBatch) throws SkipLimitExceededException {
        if (throwable instanceof FlatFileParseException || throwable instanceof InvalidRecordException) {
            skipCount++;
            if (skipCount > skipLimit) {
                throw new SkipLimitExceededException(skipLimit, throwable);
            }
            return true;
        }
        return false;
    }
}
