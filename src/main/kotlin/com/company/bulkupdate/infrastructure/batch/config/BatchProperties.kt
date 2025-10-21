package com.company.bulkupdate.infrastructure.batch.config

import org.springframework.boot.context.properties.ConfigurationProperties
import org.springframework.context.annotation.Configuration

@Configuration
@ConfigurationProperties(prefix = "batch")
data class BatchProperties(
    var chunkSize: Int = 1000,
    var parallelism: Int = 4,
    var lightMaxRecords: Int = 1000,
    var mediumMaxRecords: Int = 100000
)
