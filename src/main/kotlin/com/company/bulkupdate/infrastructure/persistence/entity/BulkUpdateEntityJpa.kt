package com.company.bulkupdate.infrastructure.persistence.entity

import jakarta.persistence.*
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "bulk_update_entity")
data class BulkUpdateEntityJpa(
    @Id
    @Column(name = "id", columnDefinition = "UUID")
    val id: UUID = UUID.randomUUID(),

    @Column(name = "valor_inicial", nullable = false, precision = 19, scale = 4)
    val valorInicial: BigDecimal,

    @Column(name = "valor_final", precision = 19, scale = 4)
    var valorFinal: BigDecimal? = null,

    @Column(name = "processed_at")
    var processedAt: Instant? = null,

    @Column(name = "created_at", nullable = false, updatable = false)
    val createdAt: Instant = Instant.now(),

    @Column(name = "updated_at", nullable = false)
    var updatedAt: Instant = Instant.now()
)
