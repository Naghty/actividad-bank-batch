package com.duoc.bankbatch.batch.dailytransactions;

import com.duoc.bankbatch.entity.TransactionSummaryEntity;
import com.duoc.bankbatch.listener.ErrorLoggingSkipListener;
import com.duoc.bankbatch.listener.JobCompletionListener;
import com.duoc.bankbatch.model.TransactionRecord;
import com.duoc.bankbatch.policy.BankBatchSkipPolicy;
import com.duoc.bankbatch.repository.AccountRepository;
import com.duoc.bankbatch.repository.BatchErrorLogRepository;
import com.duoc.bankbatch.repository.TransactionSummaryRepository;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.Step;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.item.ItemStreamReader;
import org.springframework.batch.item.data.RepositoryItemWriter;
import org.springframework.batch.item.file.FlatFileItemReader;
import org.springframework.batch.item.file.builder.FlatFileItemReaderBuilder;
import org.springframework.batch.item.file.mapping.BeanWrapperFieldSetMapper;
import org.springframework.batch.item.support.SynchronizedItemStreamReader;
import org.springframework.batch.item.support.builder.SynchronizedItemStreamReaderBuilder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.transaction.PlatformTransactionManager;

import java.io.FileNotFoundException;

@Configuration
public class DailyTransactionJobConfig {

    @Value("${batch.input.transactions-file}")
    private Resource transactionsFile;

    @Value("${batch.chunk-size}")
    private int chunkSize;

    @Value("${batch.skip-limit}")
    private int skipLimit;

    @Value("${batch.daily-transactions.thread-pool-size}")
    private int threadPoolSize;

    @Bean
    public FlatFileItemReader<TransactionRecord> transactionFileReader() throws FileNotFoundException {
        return new FlatFileItemReaderBuilder<TransactionRecord>()
                .name("transactionFileReader")
                .resource(transactionsFile)
                .linesToSkip(1)
                .delimited()
                .names("transactionId", "accountId", "transactionDate", "transactionType", "amount", "currency", "status")
                .fieldSetMapper(new BeanWrapperFieldSetMapper<>() {{
                    setTargetType(TransactionRecord.class);
                }})
                .build();
    }

    @Bean
    public SynchronizedItemStreamReader<TransactionRecord> synchronizedTransactionReader(
            FlatFileItemReader<TransactionRecord> transactionFileReader) {
        return new SynchronizedItemStreamReaderBuilder<TransactionRecord>()
                .delegate(transactionFileReader)
                .build();
    }

    @Bean
    public TransactionProcessor transactionProcessor(AccountRepository accountRepository) {
        return new TransactionProcessor(accountRepository);
    }

    @Bean
    public RepositoryItemWriter<TransactionSummaryEntity> transactionSummaryWriter(
            TransactionSummaryRepository transactionSummaryRepository) {
        RepositoryItemWriter<TransactionSummaryEntity> writer = new RepositoryItemWriter<>();
        writer.setRepository(transactionSummaryRepository);
        writer.setMethodName("save");
        return writer;
    }

    @Bean
    public ThreadPoolTaskExecutor dailyTransactionTaskExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(threadPoolSize);
        executor.setMaxPoolSize(threadPoolSize);
        executor.setThreadNamePrefix("daily-txn-");
        executor.initialize();
        return executor;
    }

    @Bean
    public Step dailyTransactionStep(JobRepository jobRepository,
                                      PlatformTransactionManager transactionManager,
                                      ItemStreamReader<TransactionRecord> synchronizedTransactionReader,
                                      TransactionProcessor transactionProcessor,
                                      RepositoryItemWriter<TransactionSummaryEntity> transactionSummaryWriter,
                                      BatchErrorLogRepository batchErrorLogRepository,
                                      ThreadPoolTaskExecutor dailyTransactionTaskExecutor) {
        return new StepBuilder("dailyTransactionStep", jobRepository)
                .<TransactionRecord, TransactionSummaryEntity>chunk(chunkSize, transactionManager)
                .reader(synchronizedTransactionReader)
                .processor(transactionProcessor)
                .writer(transactionSummaryWriter)
                .faultTolerant()
                .skipPolicy(new BankBatchSkipPolicy(skipLimit))
                .retryLimit(3)
                .retry(org.springframework.dao.TransientDataAccessException.class)
                .listener(new ErrorLoggingSkipListener<TransactionRecord, TransactionSummaryEntity>(
                        batchErrorLogRepository, "dailyTransactionReportJob"))
                .taskExecutor(dailyTransactionTaskExecutor)
                .build();
    }

    @Bean
    public Job dailyTransactionReportJob(JobRepository jobRepository, Step dailyTransactionStep) {
        return new JobBuilder("dailyTransactionReportJob", jobRepository)
                .listener(new JobCompletionListener())
                .start(dailyTransactionStep)
                .build();
    }
}
