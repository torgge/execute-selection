package com.company.bulkupdate.domain.model

import java.time.Duration
import java.time.Instant

data class BulkUpdateResult(
    val strategy: BulkUpdateStrategy,
    val totalRecords: Int,
    val successRecords: Int,
    val failedRecords: Int,
    val startTime: Instant,
    val endTime: Instant,
    val duration: Duration = Duration.between(startTime, endTime),
    val throughput: Double = if (duration.seconds > 0) successRecords.toDouble() / duration.seconds else 0.0
) {
    val successRate: Double = if (totalRecords > 0) (successRecords.toDouble() / totalRecords) * 100 else 0.0

    fun isSuccessful(): Boolean = successRate >= 95.0
}
