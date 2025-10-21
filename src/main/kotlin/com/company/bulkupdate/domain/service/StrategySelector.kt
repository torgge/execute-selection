package com.company.bulkupdate.domain.service

import com.company.bulkupdate.domain.model.BulkUpdateStrategy

interface StrategySelector {
    fun select(estimatedRecords: Int): BulkUpdateStrategy
}
