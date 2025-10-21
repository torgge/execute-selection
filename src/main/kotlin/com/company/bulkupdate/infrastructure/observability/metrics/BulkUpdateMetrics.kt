package com.company.bulkupdate.infrastructure.observability.metrics

import com.company.bulkupdate.domain.model.BulkUpdateStrategy
import io.micrometer.core.instrument.MeterRegistry
import io.micrometer.core.instrument.Timer
import org.springframework.stereotype.Component
import java.time.Duration
import java.util.concurrent.atomic.AtomicReference

@Component
class BulkUpdateMetrics(private val meterRegistry: MeterRegistry) {

    private val throughputGauges = mutableMapOf<BulkUpdateStrategy, AtomicReference<Double>>()

    init {
        BulkUpdateStrategy.values().forEach { strategy ->
            val gaugeRef = AtomicReference(0.0)
            throughputGauges[strategy] = gaugeRef

            meterRegistry.gauge(
                "bulk_update.throughput",
                listOf(io.micrometer.core.instrument.Tag.of("strategy", strategy.name)),
                gaugeRef
            ) { it.get() }
        }
    }

    fun recordExecution(strategy: BulkUpdateStrategy, duration: Duration, recordCount: Int) {
        Timer.builder("bulk_update.execution.duration")
            .tag("strategy", strategy.name)
            .description("Duration of bulk update execution")
            .register(meterRegistry)
            .record(duration)

        meterRegistry.counter(
            "bulk_update.records.processed",
            "strategy", strategy.name
        ).increment(recordCount.toDouble())
    }

    fun recordError(strategy: BulkUpdateStrategy, errorType: String) {
        meterRegistry.counter(
            "bulk_update.errors",
            "strategy", strategy.name,
            "error_type", errorType
        ).increment()
    }

    fun recordThroughput(strategy: BulkUpdateStrategy, recordsPerSecond: Double) {
        throughputGauges[strategy]?.set(recordsPerSecond)
    }

    fun recordStrategySelection(strategy: BulkUpdateStrategy, estimatedRecords: Int) {
        meterRegistry.counter(
            "bulk_update.strategy.selected",
            "strategy", strategy.name
        ).increment()

        meterRegistry.gauge(
            "bulk_update.estimated.records",
            listOf(io.micrometer.core.instrument.Tag.of("strategy", strategy.name)),
            estimatedRecords
        )
    }
}
