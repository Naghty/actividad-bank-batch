package com.duoc.bankbatch.batch.interest;

import com.duoc.bankbatch.common.SynchronizedListItemReader;
import com.duoc.bankbatch.entity.AccountEntity;
import com.duoc.bankbatch.listener.ErrorLoggingSkipListener;
import com.duoc.bankbatch.listener.JobCompletionListener;
import com.duoc.bankbatch.policy.BankBatchSkipPolicy;
import com.duoc.bankbatch.repository.AccountRepository;
import com.duoc.bankbatch.repository.BatchErrorLogRepository;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.Step;
import org.springframework.batch.core.configuration.annotation.StepScope;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.item.ItemReader;
import org.springframework.batch.item.ItemStreamReader;
import org.springframework.batch.item.data.RepositoryItemWriter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.transaction.PlatformTransactionManager;

import java.math.BigDecimal;

@Configuration
public class MonthlyInterestJobConfig {

    @Value("${batch.chunk-size}")
    private int chunkSize;

    @Value("${batch.skip-limit}")
    private int skipLimit;

    @Value("${batch.monthly-interest.min-threads}")
    private int minThreads;

    @Value("${batch.monthly-interest.max-threads}")
    private int maxThreads;

    @Value("${batch.monthly-interest.savings-rate}")
    private BigDecimal savingsRate;

    @Value("${batch.monthly-interest.loan-rate}")
    private BigDecimal loanRate;

    @Bean
    @StepScope
    public ItemStreamReader<AccountEntity> activeAccountReader(AccountRepository accountRepository) {
        return new SynchronizedListItemReader<>(accountRepository.findByStatusOrderByAccountIdAsc("ACTIVE"));
    }

    @Bean
    public InterestProcessor interestProcessor() {
        return new InterestProcessor(savingsRate, loanRate);
    }

    @Bean
    public RepositoryItemWriter<AccountEntity> interestAccountWriter(AccountRepository accountRepository) {
        RepositoryItemWriter<AccountEntity> writer = new RepositoryItemWriter<>();
        writer.setRepository(accountRepository);
        writer.setMethodName("save");
        return writer;
    }

    @Bean
    public ThreadPoolTaskExecutor monthlyInterestTaskExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(minThreads);
        executor.setMaxPoolSize(maxThreads);
        executor.setThreadNamePrefix("monthly-interest-");
        executor.initialize();
        return executor;
    }

    @Bean
    public Step monthlyInterestStep(JobRepository jobRepository,
                                     PlatformTransactionManager transactionManager,
                                     ItemReader<AccountEntity> activeAccountReader,
                                     InterestProcessor interestProcessor,
                                     RepositoryItemWriter<AccountEntity> interestAccountWriter,
                                     BatchErrorLogRepository batchErrorLogRepository,
                                     ThreadPoolTaskExecutor monthlyInterestTaskExecutor) {
        return new StepBuilder("monthlyInterestStep", jobRepository)
                .<AccountEntity, AccountEntity>chunk(chunkSize, transactionManager)
                .reader(activeAccountReader)
                .processor(interestProcessor)
                .writer(interestAccountWriter)
                .faultTolerant()
                .skipPolicy(new BankBatchSkipPolicy(skipLimit))
                .retryLimit(3)
                .retry(org.springframework.dao.TransientDataAccessException.class)
                .listener(new ErrorLoggingSkipListener<AccountEntity, AccountEntity>(
                        batchErrorLogRepository, "monthlyInterestJob"))
                .taskExecutor(monthlyInterestTaskExecutor)
                .build();
    }

    @Bean
    public Job monthlyInterestJob(JobRepository jobRepository, Step monthlyInterestStep) {
        return new JobBuilder("monthlyInterestJob", jobRepository)
                .listener(new JobCompletionListener())
                .start(monthlyInterestStep)
                .build();
    }
}
