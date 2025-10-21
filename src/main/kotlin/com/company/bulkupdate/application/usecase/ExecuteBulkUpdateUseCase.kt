package com.company.bulkupdate.application.usecase

import com.company.bulkupdate.application.dto.BulkUpdateRequest
import com.company.bulkupdate.application.dto.BulkUpdateResponse
import com.company.bulkupdate.domain.model.BulkUpdateResult
import com.company.bulkupdate.domain.model.BulkUpdateStrategy
import com.company.bulkupdate.domain.repository.BulkUpdateRepository
import com.company.bulkupdate.domain.service.StrategySelector
import com.company.bulkupdate.infrastructure.batch.strategy.HeavyUpdateStrategy
import com.company.bulkupdate.infrastructure.batch.strategy.LightUpdateStrategy
import com.company.bulkupdate.infrastructure.batch.strategy.MediumUpdateStrategy
import com.company.bulkupdate.infrastructure.observability.metrics.BulkUpdateMetrics
import kotlinx.coroutines.runBlocking
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import java.math.BigDecimal

@Service
class ExecuteBulkUpdateUseCase(
    private val repository: BulkUpdateRepository,
    private val strategySelector: StrategySelector,
    private val lightStrategy: LightUpdateStrategy,
    private val mediumStrategy: MediumUpdateStrategy,
    private val heavyStrategy: HeavyUpdateStrategy,
    private val metrics: BulkUpdateMetrics
) {

    private val logger = LoggerFactory.getLogger(ExecuteBulkUpdateUseCase::class.java)

    fun execute(request: BulkUpdateRequest): BulkUpdateResponse {
        val unprocessedCount = repository.countUnprocessed()

        val selectedStrategy = if (request.forceStrategy != null) {
            try {
                BulkUpdateStrategy.valueOf(request.forceStrategy)
            } catch (e: IllegalArgumentException) {
                strategySelector.select(unprocessedCount)
            }
        } else {
            strategySelector.select(unprocessedCount)
        }

        logger.info("Executing bulk update with strategy: $selectedStrategy for $unprocessedCount records")

        val result = when (selectedStrategy) {
            BulkUpdateStrategy.LIGHT -> executeLightStrategy(request.multiplier)
            BulkUpdateStrategy.MEDIUM -> executeMediumStrategy(request.multiplier)
            BulkUpdateStrategy.HEAVY -> executeHeavyStrategy(request.multiplier)
        }

        metrics.recordExecution(result.strategy, result.duration, result.successRecords)
        metrics.recordThroughput(result.strategy, result.throughput)

        logger.info(
            "Bulk update completed: strategy=${result.strategy}, " +
                "total=${result.totalRecords}, success=${result.successRecords}, " +
                "duration=${result.duration.toMillis()}ms"
        )

        return toResponse(result)
    }

    private fun executeLightStrategy(multiplier: BigDecimal): BulkUpdateResult {
        val entities = repository.findUnprocessed()
        return lightStrategy.execute(entities, multiplier)
    }

    private fun executeMediumStrategy(multiplier: BigDecimal): BulkUpdateResult = runBlocking {
        val unprocessed = repository.findUnprocessed()
        val ids = unprocessed.map { it.id }
        mediumStrategy.execute(ids, multiplier)
    }

    private fun executeHeavyStrategy(multiplier: BigDecimal): BulkUpdateResult {
        return heavyStrategy.execute(multiplier)
    }

    private fun toResponse(result: BulkUpdateResult): BulkUpdateResponse {
        return BulkUpdateResponse(
            strategy = result.strategy,
            totalRecords = result.totalRecords,
            successRecords = result.successRecords,
            failedRecords = result.failedRecords,
            successRate = result.successRate,
            startTime = result.startTime,
            endTime = result.endTime,
            duration = result.duration,
            throughput = result.throughput,
            isSuccessful = result.isSuccessful()
        )
    }
}
