package com.company.bulkupdate.domain.model

enum class BulkUpdateStrategy(
    val minRecords: Int,
    val maxRecords: Int,
    val description: String
) {
    LIGHT(0, 1000, "JDBC Batch para pequenos volumes"),
    MEDIUM(1001, 100000, "Coroutines com chunking para volumes médios"),
    HEAVY(100001, Int.MAX_VALUE, "Spring Batch para grandes volumes");

    companion object {
        fun selectStrategy(estimatedRecords: Int): BulkUpdateStrategy {
            return values().first {
                estimatedRecords >= it.minRecords && estimatedRecords <= it.maxRecords
            }
        }
    }
}
