package com.company.bulkupdate.infrastructure.batch.reader

import com.company.bulkupdate.domain.model.BulkUpdateEntity
import com.company.bulkupdate.domain.repository.BulkUpdateRepository
import org.springframework.batch.item.ItemReader
import org.springframework.stereotype.Component

@Component
class BulkUpdateItemReader(
    private val repository: BulkUpdateRepository
) : ItemReader<BulkUpdateEntity> {

    private var entityIterator: Iterator<BulkUpdateEntity>? = null
    private var initialized = false

    override fun read(): BulkUpdateEntity? {
        if (!initialized) {
            val entities = repository.findUnprocessed()
            entityIterator = entities.iterator()
            initialized = true
        }

        return if (entityIterator?.hasNext() == true) {
            entityIterator?.next()
        } else {
            null
        }
    }
}
