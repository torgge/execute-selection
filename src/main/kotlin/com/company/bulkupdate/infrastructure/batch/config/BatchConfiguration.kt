package com.company.bulkupdate.infrastructure.batch.config

import com.company.bulkupdate.domain.model.BulkUpdateEntity
import com.company.bulkupdate.infrastructure.batch.processor.BulkUpdateItemProcessor
import com.company.bulkupdate.infrastructure.batch.reader.BulkUpdateItemReader
import com.company.bulkupdate.infrastructure.batch.writer.BulkUpdateItemWriter
import org.springframework.batch.core.Job
import org.springframework.batch.core.Step
import org.springframework.batch.core.configuration.annotation.EnableBatchProcessing
import org.springframework.batch.core.job.builder.JobBuilder
import org.springframework.batch.core.repository.JobRepository
import org.springframework.batch.core.step.builder.StepBuilder
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.transaction.PlatformTransactionManager

@Configuration
@EnableBatchProcessing
class BatchConfiguration(
    private val jobRepository: JobRepository,
    private val transactionManager: PlatformTransactionManager
) {

    @Bean
    fun bulkUpdateJob(bulkUpdateStep: Step): Job {
        return JobBuilder("bulkUpdateJob", jobRepository)
            .start(bulkUpdateStep)
            .build()
    }

    @Bean
    fun bulkUpdateStep(
        reader: BulkUpdateItemReader,
        processor: BulkUpdateItemProcessor,
        writer: BulkUpdateItemWriter
    ): Step {
        return StepBuilder("bulkUpdateStep", jobRepository)
            .chunk<BulkUpdateEntity, BulkUpdateEntity>(1000, transactionManager)
            .reader(reader)
            .processor(processor)
            .writer(writer)
            .build()
    }
}
