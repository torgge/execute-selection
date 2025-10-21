package com.company.bulkupdate.infrastructure.batch.processor

import com.company.bulkupdate.domain.model.BulkUpdateEntity
import org.springframework.batch.core.StepExecution
import org.springframework.batch.core.annotation.BeforeStep
import org.springframework.batch.item.ItemProcessor
import org.springframework.stereotype.Component
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

@Component
class BulkUpdateItemProcessor : ItemProcessor<BulkUpdateEntity, BulkUpdateEntity> {

    private var multiplier: BigDecimal = BigDecimal.ONE

    @BeforeStep
    fun beforeStep(stepExecution: StepExecution) {
        multiplier = stepExecution.jobParameters.getDouble("multiplier")?.toBigDecimal() ?: BigDecimal.ONE
    }

    override fun process(item: BulkUpdateEntity): BulkUpdateEntity {
        val valorFinal = item.calculateValue(multiplier)

        return BulkUpdateEntity(
            id = item.id,
            valorInicial = item.valorInicial,
            valorFinal = valorFinal,
            processedAt = Instant.now(),
            createdAt = item.createdAt,
            updatedAt = Instant.now()
        )
    }
}
