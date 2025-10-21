package com.company.bulkupdate.infrastructure.web.controller

import com.company.bulkupdate.application.dto.BulkUpdateRequest
import com.company.bulkupdate.application.dto.BulkUpdateResponse
import com.company.bulkupdate.application.dto.EstimateResponse
import com.company.bulkupdate.application.usecase.EstimateBulkUpdateUseCase
import com.company.bulkupdate.application.usecase.ExecuteBulkUpdateUseCase
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/v1/bulk-update")
@Tag(name = "Bulk Update", description = "Endpoints para operações de atualização em massa")
class BulkUpdateController(
    private val estimateUseCase: EstimateBulkUpdateUseCase,
    private val executeUseCase: ExecuteBulkUpdateUseCase
) {

    @PostMapping("/estimate")
    @Operation(summary = "Estimar volume e estratégia", description = "Retorna o volume estimado de registros e a estratégia recomendada")
    fun estimate(@Valid @RequestBody request: BulkUpdateRequest): ResponseEntity<EstimateResponse> {
        val response = estimateUseCase.execute(request)
        return ResponseEntity.ok(response)
    }

    @PostMapping("/execute")
    @Operation(summary = "Executar bulk update", description = "Executa a atualização em massa com a estratégia apropriada")
    fun execute(@Valid @RequestBody request: BulkUpdateRequest): ResponseEntity<BulkUpdateResponse> {
        val response = executeUseCase.execute(request)
        return ResponseEntity.ok(response)
    }
}
