package com.company.bulkupdate.application.dto

import com.company.bulkupdate.domain.model.BulkUpdateStrategy
import java.time.Duration
import java.time.Instant

data class BulkUpdateResponse(
    val strategy: BulkUpdateStrategy,
    val totalRecords: Int,
    val successRecords: Int,
    val failedRecords: Int,
    val successRate: Double,
    val startTime: Instant,
    val endTime: Instant,
    val duration: Duration,
    val throughput: Double,
    val isSuccessful: Boolean
)
