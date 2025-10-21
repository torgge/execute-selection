package com.company.bulkupdate.domain.model

import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

data class BulkUpdateEntity(
    val id: UUID,
    val valorInicial: BigDecimal,
    val valorFinal: BigDecimal?,
    val processedAt: Instant?,
    val createdAt: Instant,
    val updatedAt: Instant
) {
    fun isProcessed(): Boolean = valorFinal != null && processedAt != null

    fun calculateValue(multiplier: BigDecimal): BigDecimal = valorInicial * multiplier
}
