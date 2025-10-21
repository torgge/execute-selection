package com.company.bulkupdate.infrastructure.batch.strategy

import com.company.bulkupdate.domain.model.BulkUpdateEntity
import com.company.bulkupdate.domain.model.BulkUpdateResult
import com.company.bulkupdate.domain.model.BulkUpdateStrategy
import io.micrometer.core.instrument.MeterRegistry
import org.springframework.jdbc.core.BatchPreparedStatementSetter
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.stereotype.Component
import java.math.BigDecimal
import java.sql.PreparedStatement
import java.sql.Timestamp
import java.time.Instant

@Component
class LightUpdateStrategy(
    private val jdbcTemplate: JdbcTemplate,
    private val meterRegistry: MeterRegistry
) {

    fun execute(entities: List<BulkUpdateEntity>, multiplier: BigDecimal): BulkUpdateResult {
        val startTime = Instant.now()

        val sql = """
            UPDATE bulk_update_entity
            SET valor_final = ?, processed_at = ?, updated_at = ?
            WHERE id = ?
        """.trimIndent()

        meterRegistry.counter("bulk_update.strategy.light.executions").increment()

        val batchArgs = entities.map { entity ->
            val now = Instant.now()
            arrayOf(
                entity.calculateValue(multiplier),
                Timestamp.from(now),
                Timestamp.from(now),
                entity.id
            )
        }

        try {
            jdbcTemplate.batchUpdate(sql, object : BatchPreparedStatementSetter {
                override fun setValues(ps: PreparedStatement, i: Int) {
                    val args = batchArgs[i]
                    ps.setBigDecimal(1, args[0] as BigDecimal)
                    ps.setObject(2, args[1] as Timestamp)
                    ps.setObject(3, args[2] as Timestamp)
                    ps.setObject(4, args[3])
                }

                override fun getBatchSize(): Int = batchArgs.size
            })
        } catch (e: Exception) {
            meterRegistry.counter("bulk_update.strategy.light.errors").increment()
            throw e
        }

        val endTime = Instant.now()

        return BulkUpdateResult(
            strategy = BulkUpdateStrategy.LIGHT,
            totalRecords = entities.size,
            successRecords = entities.size,
            failedRecords = 0,
            startTime = startTime,
            endTime = endTime
        )
    }
}
