package com.company.bulkupdate.infrastructure.batch.strategy
import java.math.BigDecimal

import com.company.bulkupdate.domain.model.BulkUpdateResult
import com.company.bulkupdate.domain.model.BulkUpdateStrategy
import io.micrometer.core.instrument.MeterRegistry
import org.springframework.batch.core.Job
import org.springframework.batch.core.JobParametersBuilder
import org.springframework.batch.core.launch.JobLauncher
import org.springframework.stereotype.Component
import java.time.Instant

@Component
class HeavyUpdateStrategy(
    private val jobLauncher: JobLauncher,
    private val bulkUpdateJob: Job,
    private val meterRegistry: MeterRegistry
) {

    fun execute(multiplier: BigDecimal): BulkUpdateResult {
        val startTime = Instant.now()

        meterRegistry.counter("bulk_update.strategy.heavy.executions").increment()

        val jobParameters = JobParametersBuilder()
            .addLong("startTime", System.currentTimeMillis())
            .addDouble("multiplier", multiplier.toDouble())
            .toJobParameters()

        val execution = jobLauncher.run(bulkUpdateJob, jobParameters)

        val endTime = Instant.now()

        val successRecords = execution.stepExecutions.sumOf { it.writeCount.toInt() }
        val failedRecords = execution.stepExecutions.sumOf { it.writeSkipCount.toInt() }
        val totalRecords = successRecords + failedRecords

        return BulkUpdateResult(
            strategy = BulkUpdateStrategy.HEAVY,
            totalRecords = totalRecords,
            successRecords = successRecords,
            failedRecords = failedRecords,
            startTime = startTime,
            endTime = endTime
        )
    }
}
