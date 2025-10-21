package com.company.bulkupdate.infrastructure.persistence.repository

import com.company.bulkupdate.domain.model.BulkUpdateEntity
import com.company.bulkupdate.domain.repository.BulkUpdateRepository
import com.company.bulkupdate.infrastructure.persistence.mapper.BulkUpdateMapper
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.util.UUID

@Repository
@Transactional
class BulkUpdateRepositoryImpl(
    private val jpaRepository: BulkUpdateJpaRepository,
    private val mapper: BulkUpdateMapper
) : BulkUpdateRepository {

    override fun findAll(): List<BulkUpdateEntity> {
        return mapper.toDomainList(jpaRepository.findAll())
    }

    override fun findById(id: UUID): BulkUpdateEntity? {
        return jpaRepository.findById(id)
            .map { mapper.toDomain(it) }
            .orElse(null)
    }

    override fun findUnprocessed(): List<BulkUpdateEntity> {
        return mapper.toDomainList(jpaRepository.findUnprocessed())
    }

    override fun save(entity: BulkUpdateEntity): BulkUpdateEntity {
        val jpaEntity = mapper.toJpa(entity)
        val saved = jpaRepository.save(jpaEntity)
        return mapper.toDomain(saved)
    }

    override fun saveAll(entities: List<BulkUpdateEntity>): List<BulkUpdateEntity> {
        val jpaEntities = mapper.toJpaList(entities)
        val saved = jpaRepository.saveAll(jpaEntities)
        return mapper.toDomainList(saved)
    }

    override fun countUnprocessed(): Int {
        return jpaRepository.countUnprocessed()
    }

    override fun bulkUpdateByIds(ids: List<UUID>, multiplier: BigDecimal): Int {
        return jpaRepository.bulkUpdateByIds(ids, multiplier)
    }
}
