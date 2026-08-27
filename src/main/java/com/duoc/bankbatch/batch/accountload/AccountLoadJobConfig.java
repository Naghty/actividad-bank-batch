package com.duoc.bankbatch.batch.accountload;

import com.duoc.bankbatch.entity.AccountEntity;
import com.duoc.bankbatch.listener.ErrorLoggingSkipListener;
import com.duoc.bankbatch.listener.JobCompletionListener;
import com.duoc.bankbatch.model.AccountRecord;
import com.duoc.bankbatch.policy.BankBatchSkipPolicy;
import com.duoc.bankbatch.repository.AccountRepository;
import com.duoc.bankbatch.repository.BatchErrorLogRepository;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.Step;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.item.data.RepositoryItemWriter;
import org.springframework.batch.item.file.FlatFileItemReader;
import org.springframework.batch.item.file.builder.FlatFileItemReaderBuilder;
import org.springframework.batch.item.file.mapping.BeanWrapperFieldSetMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;
import org.springframework.transaction.PlatformTransactionManager;

import java.io.FileNotFoundException;

@Configuration
public class AccountLoadJobConfig {

    @Value("${batch.input.accounts-file}")
    private Resource accountsFile;

    @Value("${batch.chunk-size}")
    private int chunkSize;

    @Value("${batch.skip-limit}")
    private int skipLimit;

    @Bean
    public FlatFileItemReader<AccountRecord> accountFileReader() throws FileNotFoundException {
        return new FlatFileItemReaderBuilder<AccountRecord>()
                .name("accountFileReader")
                .resource(accountsFile)
                .linesToSkip(1)
                .delimited()
                .names("accountId", "customerId", "accountType", "balance", "interestRate", "openDate", "status")
                .fieldSetMapper(new BeanWrapperFieldSetMapper<>() {{
                    setTargetType(AccountRecord.class);
                }})
                .build();
    }

    @Bean
    public AccountRecordProcessor accountRecordProcessor() {
        return new AccountRecordProcessor();
    }

    @Bean
    public RepositoryItemWriter<AccountEntity> accountWriter(AccountRepository accountRepository) {
        RepositoryItemWriter<AccountEntity> writer = new RepositoryItemWriter<>();
        writer.setRepository(accountRepository);
        writer.setMethodName("save");
        return writer;
    }

    @Bean
    public Step accountLoadStep(JobRepository jobRepository,
                                 PlatformTransactionManager transactionManager,
                                 FlatFileItemReader<AccountRecord> accountFileReader,
                                 AccountRecordProcessor accountRecordProcessor,
                                 RepositoryItemWriter<AccountEntity> accountWriter,
                                 BatchErrorLogRepository batchErrorLogRepository) {
        return new StepBuilder("accountLoadStep", jobRepository)
                .<AccountRecord, AccountEntity>chunk(chunkSize, transactionManager)
                .reader(accountFileReader)
                .processor(accountRecordProcessor)
                .writer(accountWriter)
                .faultTolerant()
                .skipPolicy(new BankBatchSkipPolicy(skipLimit))
                .listener(new ErrorLoggingSkipListener<AccountRecord, AccountEntity>(
                        batchErrorLogRepository, "accountLoadJob"))
                .build();
    }

    @Bean
    public Job accountLoadJob(JobRepository jobRepository, Step accountLoadStep) {
        return new JobBuilder("accountLoadJob", jobRepository)
                .listener(new JobCompletionListener())
                .start(accountLoadStep)
                .build();
    }
}
