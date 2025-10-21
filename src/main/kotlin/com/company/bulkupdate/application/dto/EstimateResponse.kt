package com.company.bulkupdate.application.dto

import com.company.bulkupdate.domain.model.BulkUpdateStrategy

data class EstimateResponse(
    val estimatedRecords: Int,
    val recommendedStrategy: BulkUpdateStrategy,
    val strategyDescription: String
)
