package com.company.bulkupdate.infrastructure.batch.selector

import com.company.bulkupdate.domain.model.BulkUpdateStrategy
import com.company.bulkupdate.domain.service.StrategySelector
import org.springframework.stereotype.Component

@Component
class BulkUpdateStrategySelector : StrategySelector {

    override fun select(estimatedRecords: Int): BulkUpdateStrategy {
        return BulkUpdateStrategy.selectStrategy(estimatedRecords)
    }
}
