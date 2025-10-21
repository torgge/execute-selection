package com.company.bulkupdate.config

import org.springframework.context.annotation.Configuration
import org.springframework.data.jpa.repository.config.EnableJpaRepositories
import org.springframework.transaction.annotation.EnableTransactionManagement

@Configuration
@EnableJpaRepositories(basePackages = ["com.company.bulkupdate.infrastructure.persistence.repository"])
@EnableTransactionManagement
class DatabaseConfiguration {
    // Spring Boot auto-configures DataSource from application.yml
}
