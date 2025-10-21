package com.company.bulkupdate.application.dto

import jakarta.validation.constraints.DecimalMin
import jakarta.validation.constraints.NotNull
import java.math.BigDecimal

data class BulkUpdateRequest(
    @field:NotNull(message = "Multiplier é obrigatório")
    @field:DecimalMin(value = "0.0", inclusive = false, message = "Multiplier deve ser maior que 0")
    val multiplier: BigDecimal,

    val forceStrategy: String? = null
)
