package com.company.bulkupdate.domain.service

import com.company.bulkupdate.domain.model.BulkUpdateResult
import com.company.bulkupdate.domain.model.BulkUpdateStrategy

interface BulkUpdateService {
    suspend fun execute(multiplier: Double, strategy: BulkUpdateStrategy? = null): BulkUpdateResult
    fun estimateStrategy(): BulkUpdateStrategy
}
