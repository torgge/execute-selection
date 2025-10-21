package com.company.bulkupdate.infrastructure.web.controller

import com.company.bulkupdate.domain.repository.BulkUpdateRepository
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/v1/bulk-update/status")
@Tag(name = "Bulk Update Status", description = "Endpoints para consultar status das operações")
class BulkUpdateStatusController(
    private val repository: BulkUpdateRepository
) {

    @GetMapping("/unprocessed")
    @Operation(summary = "Contar registros não processados")
    fun countUnprocessed(): ResponseEntity<Map<String, Int>> {
        val count = repository.countUnprocessed()
        return ResponseEntity.ok(mapOf("unprocessed" to count))
    }

    @GetMapping("/total")
    @Operation(summary = "Contar total de registros")
    fun countTotal(): ResponseEntity<Map<String, Int>> {
        val count = repository.findAll().size
        return ResponseEntity.ok(mapOf("total" to count))
    }
}
