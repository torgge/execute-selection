package com.company.bulkupdate.infrastructure.batch.writer

import com.company.bulkupdate.domain.model.BulkUpdateEntity
import com.company.bulkupdate.domain.repository.BulkUpdateRepository
import org.springframework.batch.item.Chunk
import org.springframework.batch.item.ItemWriter
import org.springframework.stereotype.Component

@Component
class BulkUpdateItemWriter(
    private val repository: BulkUpdateRepository
) : ItemWriter<BulkUpdateEntity> {

    override fun write(chunk: Chunk<out BulkUpdateEntity>) {
        val entities = chunk.items.toList()
        repository.saveAll(entities)
    }
}
