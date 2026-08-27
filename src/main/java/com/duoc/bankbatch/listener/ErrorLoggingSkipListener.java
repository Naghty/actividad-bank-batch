package com.duoc.bankbatch.listener;

import com.duoc.bankbatch.entity.BatchErrorLogEntity;
import com.duoc.bankbatch.repository.BatchErrorLogRepository;
import org.springframework.batch.core.SkipListener;

import java.time.LocalDateTime;

public class ErrorLoggingSkipListener<T, S> implements SkipListener<T, S> {

    private final BatchErrorLogRepository errorLogRepository;
    private final String jobName;

    public ErrorLoggingSkipListener(BatchErrorLogRepository errorLogRepository, String jobName) {
        this.errorLogRepository = errorLogRepository;
        this.jobName = jobName;
    }

    @Override
    public void onSkipInRead(Throwable t) {
        save(null, t);
    }

    @Override
    public void onSkipInWrite(S item, Throwable t) {
        save(item, t);
    }

    @Override
    public void onSkipInProcess(T item, Throwable t) {
        save(item, t);
    }

    private void save(Object item, Throwable t) {
        BatchErrorLogEntity entity = new BatchErrorLogEntity();
        entity.setJobName(jobName);
        entity.setRawRecord(item == null ? "unparseable-line" : item.toString());
        entity.setErrorMessage(t.getMessage());
        entity.setOccurredAt(LocalDateTime.now());
        errorLogRepository.save(entity);
    }
}
