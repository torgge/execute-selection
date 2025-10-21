package com.company.bulkupdate.infrastructure.persistence.repository
import java.math.BigDecimal

import com.company.bulkupdate.infrastructure.persistence.entity.BulkUpdateEntityJpa
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import org.springframework.stereotype.Repository
import java.util.UUID

@Repository
interface BulkUpdateJpaRepository : JpaRepository<BulkUpdateEntityJpa, UUID> {

    @Query("SELECT e FROM BulkUpdateEntityJpa e WHERE e.valorFinal IS NULL")
    fun findUnprocessed(): List<BulkUpdateEntityJpa>

    @Query("SELECT COUNT(e) FROM BulkUpdateEntityJpa e WHERE e.valorFinal IS NULL")
    fun countUnprocessed(): Int

    @Modifying
    @Query("""
        UPDATE BulkUpdateEntityJpa e
        SET e.valorFinal = e.valorInicial * :multiplier,
            e.processedAt = CURRENT_TIMESTAMP,
            e.updatedAt = CURRENT_TIMESTAMP
        WHERE e.id IN :ids
    """)
    fun bulkUpdateByIds(@Param("ids") ids: List<UUID>, @Param("multiplier") multiplier: BigDecimal): Int
}
