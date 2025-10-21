package com.company.bulkupdate.domain.repository
import java.math.BigDecimal

import com.company.bulkupdate.domain.model.BulkUpdateEntity
import java.util.UUID

interface BulkUpdateRepository {
    fun findAll(): List<BulkUpdateEntity>
    fun findById(id: UUID): BulkUpdateEntity?
    fun findUnprocessed(): List<BulkUpdateEntity>
    fun save(entity: BulkUpdateEntity): BulkUpdateEntity
    fun saveAll(entities: List<BulkUpdateEntity>): List<BulkUpdateEntity>
    fun countUnprocessed(): Int
    fun bulkUpdateByIds(ids: List<UUID>, multiplier: BigDecimal): Int
}
