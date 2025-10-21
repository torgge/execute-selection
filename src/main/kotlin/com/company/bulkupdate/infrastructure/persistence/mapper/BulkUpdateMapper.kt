package com.company.bulkupdate.infrastructure.persistence.mapper

import com.company.bulkupdate.domain.model.BulkUpdateEntity
import com.company.bulkupdate.infrastructure.persistence.entity.BulkUpdateEntityJpa
import org.springframework.stereotype.Component

@Component
class BulkUpdateMapper {

    fun toDomain(jpa: BulkUpdateEntityJpa): BulkUpdateEntity {
        return BulkUpdateEntity(
            id = jpa.id,
            valorInicial = jpa.valorInicial,
            valorFinal = jpa.valorFinal,
            processedAt = jpa.processedAt,
            createdAt = jpa.createdAt,
            updatedAt = jpa.updatedAt
        )
    }

    fun toJpa(domain: BulkUpdateEntity): BulkUpdateEntityJpa {
        return BulkUpdateEntityJpa(
            id = domain.id,
            valorInicial = domain.valorInicial,
            valorFinal = domain.valorFinal,
            processedAt = domain.processedAt,
            createdAt = domain.createdAt,
            updatedAt = domain.updatedAt
        )
    }

    fun toDomainList(jpaList: List<BulkUpdateEntityJpa>): List<BulkUpdateEntity> {
        return jpaList.map { toDomain(it) }
    }

    fun toJpaList(domainList: List<BulkUpdateEntity>): List<BulkUpdateEntityJpa> {
        return domainList.map { toJpa(it) }
    }
}
