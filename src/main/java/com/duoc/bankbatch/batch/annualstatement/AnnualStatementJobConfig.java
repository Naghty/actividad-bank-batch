package com.duoc.bankbatch.batch.annualstatement;

import com.duoc.bankbatch.entity.AccountEntity;
import com.duoc.bankbatch.entity.AnnualStatementEntity;
import com.duoc.bankbatch.listener.ErrorLoggingSkipListener;
import com.duoc.bankbatch.listener.JobCompletionListener;
import com.duoc.bankbatch.policy.BankBatchSkipPolicy;
import com.duoc.bankbatch.repository.AccountRepository;
import com.duoc.bankbatch.repository.BatchErrorLogRepository;
import com.duoc.bankbatch.repository.TransactionSummaryRepository;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.Step;
import org.springframework.batch.core.configuration.annotation.StepScope;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.partition.support.Partitioner;
import org.springframework.batch.core.partition.support.TaskExecutorPartitionHandler;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.item.ItemReader;
import org.springframework.batch.item.data.RepositoryItemWriter;
import org.springframework.batch.item.support.ListItemReader;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.transaction.PlatformTransactionManager;

import java.time.Year;
import java.util.Arrays;
import java.util.List;

@Configuration
public class AnnualStatementJobConfig {

    @Value("${batch.chunk-size}")
    private int chunkSize;

    @Value("${batch.skip-limit}")
    private int skipLimit;

    @Value("${batch.annual-statement.grid-size}")
    private int gridSize;

    @Value("${batch.annual-statement.thread-pool-size}")
    private int threadPoolSize;

    @Bean
    @StepScope
    public Partitioner accountRangePartitioner(AccountRepository accountRepository) {
        List<String> accountIds = accountRepository.findAll()
                .stream()
                .map(AccountEntity::getAccountId)
                .toList();
        return new AccountRangePartitioner(accountIds);
    }

    @Bean
    @StepScope
    public ItemReader<AccountEntity> partitionedAccountReader(
            AccountRepository accountRepository,
            @Value("#{stepExecutionContext['accountIds']}") String accountIdsCsv) {
        List<String> ids = accountIdsCsv == null || accountIdsCsv.isBlank()
                ? List.of()
                : Arrays.asList(accountIdsCsv.split(","));
        return new ListItemReader<>(accountRepository.findAllById(ids));
    }

    @Bean
    public AnnualStatementProcessor annualStatementProcessor(TransactionSummaryRepository transactionSummaryRepository) {
        return new AnnualStatementProcessor(transactionSummaryRepository, Year.now().getValue());
    }

    @Bean
    public RepositoryItemWriter<AnnualStatementEntity> annualStatementWriter(
            com.duoc.bankbatch.repository.AnnualStatementRepository annualStatementRepository) {
        RepositoryItemWriter<AnnualStatementEntity> writer = new RepositoryItemWriter<>();
        writer.setRepository(annualStatementRepository);
        writer.setMethodName("save");
        return writer;
    }

    @Bean
    public ThreadPoolTaskExecutor annualStatementTaskExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(threadPoolSize);
        executor.setMaxPoolSize(threadPoolSize);
        executor.setThreadNamePrefix("annual-stmt-");
        executor.initialize();
        return executor;
    }

    @Bean
    public Step annualStatementWorkerStep(JobRepository jobRepository,
                                           PlatformTransactionManager transactionManager,
                                           ItemReader<AccountEntity> partitionedAccountReader,
                                           AnnualStatementProcessor annualStatementProcessor,
                                           RepositoryItemWriter<AnnualStatementEntity> annualStatementWriter,
                                           BatchErrorLogRepository batchErrorLogRepository) {
        return new StepBuilder("annualStatementWorkerStep", jobRepository)
                .<AccountEntity, AnnualStatementEntity>chunk(chunkSize, transactionManager)
                .reader(partitionedAccountReader)
                .processor(annualStatementProcessor)
                .writer(annualStatementWriter)
                .faultTolerant()
                .skipPolicy(new BankBatchSkipPolicy(skipLimit))
                .listener(new ErrorLoggingSkipListener<AccountEntity, AnnualStatementEntity>(
                        batchErrorLogRepository, "annualStatementJob"))
                .build();
    }

    @Bean
    public Step annualStatementPartitionedStep(JobRepository jobRepository,
                                                Partitioner accountRangePartitioner,
                                                Step annualStatementWorkerStep,
                                                ThreadPoolTaskExecutor annualStatementTaskExecutor) {
        TaskExecutorPartitionHandler partitionHandler = new TaskExecutorPartitionHandler();
        partitionHandler.setTaskExecutor(annualStatementTaskExecutor);
        partitionHandler.setStep(annualStatementWorkerStep);
        partitionHandler.setGridSize(gridSize);

        return new StepBuilder("annualStatementPartitionedStep", jobRepository)
                .partitioner("annualStatementWorkerStep", accountRangePartitioner)
                .partitionHandler(partitionHandler)
                .build();
    }

    @Bean
    public Job annualStatementJob(JobRepository jobRepository, Step annualStatementPartitionedStep) {
        return new JobBuilder("annualStatementJob", jobRepository)
                .listener(new JobCompletionListener())
                .start(annualStatementPartitionedStep)
                .build();
    }
}
