package com.company.bulkupdate.infrastructure.observability.tracing

import io.micrometer.tracing.Tracer
import org.springframework.stereotype.Component

@Component
class BulkUpdateTracing(
    private val tracer: Tracer
) {

    fun <T> traceOperation(operationName: String, block: () -> T): T {
        val span = tracer.nextSpan().name(operationName).start()

        return try {
            span.tag("operation", operationName)
            span.event("Starting $operationName")
            val result = block()
            span.event("Completed $operationName")
            result
        } catch (e: Exception) {
            span.error(e)
            span.event("Failed $operationName: ${e.message}")
            throw e
        } finally {
            span.end()
        }
    }

    fun addTag(key: String, value: String) {
        tracer.currentSpan()?.tag(key, value)
    }

    fun addEvent(event: String) {
        tracer.currentSpan()?.event(event)
    }
}
