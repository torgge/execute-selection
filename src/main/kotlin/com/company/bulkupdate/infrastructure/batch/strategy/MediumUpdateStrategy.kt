package com.company.bulkupdate.infrastructure.batch.strategy
import java.math.BigDecimal

import com.company.bulkupdate.domain.model.BulkUpdateResult
import com.company.bulkupdate.domain.model.BulkUpdateStrategy
import com.company.bulkupdate.domain.repository.BulkUpdateRepository
import io.micrometer.core.instrument.MeterRegistry
import kotlinx.coroutines.*
import org.springframework.stereotype.Component
import java.time.Instant
import java.util.UUID

@Component
class MediumUpdateStrategy(
    private val repository: BulkUpdateRepository,
    private val meterRegistry: MeterRegistry
) {

    companion object {
        private const val CHUNK_SIZE = 1000
        private const val PARALLELISM = 4
    }

    suspend fun execute(entityIds: List<UUID>, multiplier: BigDecimal): BulkUpdateResult = coroutineScope {
        val startTime = Instant.now()

        meterRegistry.counter("bulk_update.strategy.medium.executions").increment()

        val chunks = entityIds.chunked(CHUNK_SIZE)

        val results = chunks.map { chunk ->
            async(Dispatchers.IO) {
                processChunk(chunk, multiplier)
            }
        }.awaitAll()

        val successCount = results.sum()
        val endTime = Instant.now()

        BulkUpdateResult(
            strategy = BulkUpdateStrategy.MEDIUM,
            totalRecords = entityIds.size,
            successRecords = successCount,
            failedRecords = entityIds.size - successCount,
            startTime = startTime,
            endTime = endTime
        )
    }

    private fun processChunk(ids: List<UUID>, multiplier: BigDecimal): Int {
        return try {
            repository.bulkUpdateByIds(ids, multiplier)
        } catch (e: Exception) {
            meterRegistry.counter("bulk_update.strategy.medium.errors").increment()
            0
        }
    }
}
