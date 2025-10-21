package com.company.bulkupdate.application.usecase

import com.company.bulkupdate.application.dto.BulkUpdateRequest
import com.company.bulkupdate.application.dto.EstimateResponse
import com.company.bulkupdate.domain.repository.BulkUpdateRepository
import com.company.bulkupdate.domain.service.StrategySelector
import org.springframework.stereotype.Service

@Service
class EstimateBulkUpdateUseCase(
    private val repository: BulkUpdateRepository,
    private val strategySelector: StrategySelector
) {

    fun execute(request: BulkUpdateRequest): EstimateResponse {
        val unprocessedCount = repository.countUnprocessed()
        val recommendedStrategy = strategySelector.select(unprocessedCount)

        return EstimateResponse(
            estimatedRecords = unprocessedCount,
            recommendedStrategy = recommendedStrategy,
            strategyDescription = recommendedStrategy.description
        )
    }
}
