## 📋 Visão Geral

Implemente uma aplicação Spring Boot completa em **Kotlin** para processar atualizações em massa (bulk operations) de forma adaptativa, selecionando automaticamente a melhor estratégia baseada no volume de dados.

---

## 🎯 Objetivos

1. **Sistema Adaptativo**: Selecionar automaticamente entre 3 estratégias (LIGHT, MEDIUM, HEAVY) baseado no volume estimado
2. **Performance**: Processar até 2M de registros em ~30 segundos
3. **Observabilidade**: Métricas e traces via OpenTelemetry
4. **Qualidade**: Cobertura de testes seguindo Test Pyramid
5. **Produção Ready**: Docker, CI/CD, migrations, health checks

---

## 🛠️ Stack Tecnológico

### Core

- **Linguagem**: Kotlin 1.9+
- **Framework**: Spring Boot 3.2+
- **Build**: Gradle 8+ com Kotlin DSL
- **JDK**: 21

### Dependências Principais

- Spring Boot Starter Web
- Spring Boot Starter Data JPA
- Spring Batch
- Spring Boot Starter Actuator
- PostgreSQL Driver
- Flyway Core
- Micrometer + OpenTelemetry
- Kotlin Coroutines (para estratégia MEDIUM)

### Testes

- JUnit 5
- MockK
- Testcontainers (PostgreSQL)
- Rest Assured
- AssertJ

---

## 📐 Arquitetura (DDD + Hexagonal)

```
src/main/kotlin/com/company/bulkupdate/
├── domain/
│   ├── model/
│   │   ├── BulkUpdateEntity.kt
│   │   ├── BulkUpdateStrategy.kt
│   │   └── BulkUpdateResult.kt
│   ├── service/
│   │   ├── BulkUpdateService.kt (interface - porta)
│   │   └── StrategySelector.kt (interface)
│   └── repository/
│       └── BulkUpdateRepository.kt (interface - porta)
├── application/
│   ├── usecase/
│   │   ├── EstimateBulkUpdateUseCase.kt
│   │   └── ExecuteBulkUpdateUseCase.kt
│   └── dto/
│       ├── BulkUpdateRequest.kt
│       └── BulkUpdateResponse.kt
├── infrastructure/
│   ├── persistence/
│   │   ├── entity/
│   │   │   └── BulkUpdateEntityJpa.kt
│   │   ├── repository/
│   │   │   └── BulkUpdateRepositoryImpl.kt
│   │   └── mapper/
│   │       └── BulkUpdateMapper.kt
│   ├── batch/
│   │   ├── config/
│   │   │   ├── BatchConfiguration.kt
│   │   │   └── BatchProperties.kt
│   │   ├── strategy/
│   │   │   ├── LightUpdateStrategy.kt (JDBC Batch)
│   │   │   ├── MediumUpdateStrategy.kt (Coroutines + Chunking)
│   │   │   └── HeavyUpdateStrategy.kt (Spring Batch)
│   │   ├── selector/
│   │   │   └── BulkUpdateStrategySelector.kt
│   │   ├── tracker/
│   │   │   └── BulkOperationTracker.kt
│   │   ├── reader/
│   │   │   └── BulkUpdateItemReader.kt
│   │   ├── processor/
│   │   │   └── BulkUpdateItemProcessor.kt
│   │   └── writer/
│   │       └── BulkUpdateItemWriter.kt
│   ├── observability/
│   │   ├── metrics/
│   │   │   └── BulkUpdateMetrics.kt
│   │   └── tracing/
│   │       └── BulkUpdateTracing.kt
│   └── web/
│       ├── controller/
│       │   ├── BulkUpdateController.kt
│       │   └── BulkUpdateStatusController.kt
│       └── exception/
│           └── GlobalExceptionHandler.kt
└── config/
    ├── DatabaseConfiguration.kt
    ├── ObservabilityConfiguration.kt
    └── SecurityConfiguration.kt
```

---

## 🎨 Design Patterns

1. **Strategy Pattern**: Para as 3 estratégias de bulk update
2. **Factory Pattern**: Para seleção da estratégia apropriada
3. **Repository Pattern**: Abstração de persistência
4. **Use Case Pattern**: Orquestração de lógica de negócio
5. **Builder Pattern**: Construção de objetos complexos
6. **Template Method**: Spring Batch (reader, processor, writer)

---

## 📊 Modelo de Domínio

### Entidade Principal

```kotlin
// domain/model/BulkUpdateEntity.kt
package [com.company](http://com.company).bulkupdate.domain.model

import java.time.Instant
import java.util.UUID

data class BulkUpdateEntity(
    val id: UUID,
    val valorInicial: Double,
    val valorFinal: Double?,
    val processedAt: Instant?,
    val createdAt: Instant,
    val updatedAt: Instant
) {
    fun isProcessed(): Boolean = valorFinal != null && processedAt != null
    
    fun calculateValue(multiplier: Double): Double = valorInicial * multiplier
}
```

### Strategy Enum

```kotlin
// domain/model/BulkUpdateStrategy.kt
package [com.company](http://com.company).bulkupdate.domain.model

enum class BulkUpdateStrategy(
    val minRecords: Int,
    val maxRecords: Int,
    val description: String
) {
    LIGHT(0, 1000, "JDBC Batch para pequenos volumes"),
    MEDIUM(1001, 100000, "Coroutines com chunking para volumes médios"),
    HEAVY(100001, Int.MAX_VALUE, "Spring Batch para grandes volumes");
    
    companion object {
        fun selectStrategy(estimatedRecords: Int): BulkUpdateStrategy {
            return values().first { 
                estimatedRecords >= it.minRecords && estimatedRecords <= it.maxRecords 
            }
        }
    }
}
```

### Result Model

```kotlin
// domain/model/BulkUpdateResult.kt
package [com.company](http://com.company).bulkupdate.domain.model

import java.time.Duration
import java.time.Instant

data class BulkUpdateResult(
    val strategy: BulkUpdateStrategy,
    val totalRecords: Int,
    val successRecords: Int,
    val failedRecords: Int,
    val startTime: Instant,
    val endTime: Instant,
    val duration: Duration = Duration.between(startTime, endTime),
    val throughput: Double = successRecords.toDouble() / duration.seconds
) {
    val successRate: Double = (successRecords.toDouble() / totalRecords) * 100
    
    fun isSuccessful(): Boolean = successRate >= 95.0
}
```

---

## 🔧 Implementação das Estratégias

### 1. LIGHT Strategy (JDBC Batch)

```kotlin
// infrastructure/batch/strategy/LightUpdateStrategy.kt
package [com.company](http://com.company).bulkupdate.infrastructure.batch.strategy

import [com.company](http://com.company).bulkupdate.domain.model.BulkUpdateEntity
import [com.company](http://com.company).bulkupdate.domain.model.BulkUpdateResult
import [com.company](http://com.company).bulkupdate.domain.model.BulkUpdateStrategy
import io.micrometer.core.instrument.MeterRegistry
import org.springframework.jdbc.core.BatchPreparedStatementSetter
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.stereotype.Component
import java.sql.PreparedStatement
import java.time.Instant

@Component
class LightUpdateStrategy(
    private val jdbcTemplate: JdbcTemplate,
    private val meterRegistry: MeterRegistry
) {
    
    fun execute(entities: List<BulkUpdateEntity>, multiplier: Double): BulkUpdateResult {
        val startTime = [Instant.now](http://Instant.now)()
        
        val sql = """
            UPDATE bulk_update_entity 
            SET valor_final = ?, processed_at = ?, updated_at = ?
            WHERE id = ?
        """.trimIndent()
        
        meterRegistry.counter("bulk_update.strategy.light.executions").increment()
        
        val batchArgs = [entities.map](http://entities.map) { entity ->
            arrayOf(
                entity.calculateValue(multiplier),
                [Instant.now](http://Instant.now)(),
                [Instant.now](http://Instant.now)(),
                [entity.id](http://entity.id)
            )
        }
        
        jdbcTemplate.batchUpdate(sql, object : BatchPreparedStatementSetter {
            override fun setValues(ps: PreparedStatement, i: Int) {
                val args = batchArgs[i]
                ps.setDouble(1, args[0] as Double)
                ps.setObject(2, args[1])
                ps.setObject(3, args[2])
                ps.setObject(4, args[3])
            }
            
            override fun getBatchSize(): Int = batchArgs.size
        })
        
        val endTime = [Instant.now](http://Instant.now)()
        
        return BulkUpdateResult(
            strategy = BulkUpdateStrategy.LIGHT,
            totalRecords = entities.size,
            successRecords = entities.size,
            failedRecords = 0,
            startTime = startTime,
            endTime = endTime
        )
    }
}
```

### 2. MEDIUM Strategy (Coroutines)

```kotlin
// infrastructure/batch/strategy/MediumUpdateStrategy.kt
package [com.company](http://com.company).bulkupdate.infrastructure.batch.strategy

import [com.company](http://com.company).bulkupdate.domain.model.BulkUpdateEntity
import [com.company](http://com.company).bulkupdate.domain.model.BulkUpdateResult
import [com.company](http://com.company).bulkupdate.domain.model.BulkUpdateStrategy
import [com.company](http://com.company).bulkupdate.domain.repository.BulkUpdateRepository
import io.micrometer.core.instrument.MeterRegistry
import kotlinx.coroutines.*
import org.springframework.stereotype.Component
import java.time.Instant

@Component
class MediumUpdateStrategy(
    private val repository: BulkUpdateRepository,
    private val meterRegistry: MeterRegistry
) {
    
    companion object {
        private const val CHUNK_SIZE = 1000
        private const val PARALLELISM = 4
    }
    
    suspend fun execute(entityIds: List<UUID>, multiplier: Double): BulkUpdateResult = coroutineScope {
        val startTime = [Instant.now](http://Instant.now)()
        
        meterRegistry.counter("bulk_update.strategy.medium.executions").increment()
        
        val chunks = entityIds.chunked(CHUNK_SIZE)
        
        val results = [chunks.map](http://chunks.map) { chunk ->
            async([Dispatchers.IO](http://Dispatchers.IO)) {
                processChunk(chunk, multiplier)
            }
        }.awaitAll()
        
        val successCount = results.sum()
        val endTime = [Instant.now](http://Instant.now)()
        
        BulkUpdateResult(
            strategy = BulkUpdateStrategy.MEDIUM,
            totalRecords = entityIds.size,
            successRecords = successCount,
            failedRecords = entityIds.size - successCount,
            startTime = startTime,
            endTime = endTime
        )
    }
    
    private fun processChunk(ids: List<UUID>, multiplier: Double): Int {
        return try {
            repository.bulkUpdateByIds(ids, multiplier)
        } catch (e: Exception) {
            meterRegistry.counter("bulk_update.strategy.medium.errors").increment()
            0
        }
    }
}
```

### 3. HEAVY Strategy (Spring Batch)

```kotlin
// infrastructure/batch/strategy/HeavyUpdateStrategy.kt
package [com.company](http://com.company).bulkupdate.infrastructure.batch.strategy

import [com.company](http://com.company).bulkupdate.domain.model.BulkUpdateResult
import [com.company](http://com.company).bulkupdate.domain.model.BulkUpdateStrategy
import io.micrometer.core.instrument.MeterRegistry
import org.springframework.batch.core.Job
import org.springframework.batch.core.JobParametersBuilder
import org.springframework.batch.core.launch.JobLauncher
import org.springframework.stereotype.Component
import java.time.Instant

@Component
class HeavyUpdateStrategy(
    private val jobLauncher: JobLauncher,
    private val bulkUpdateJob: Job,
    private val meterRegistry: MeterRegistry
) {
    
    fun execute(multiplier: Double): BulkUpdateResult {
        val startTime = [Instant.now](http://Instant.now)()
        
        meterRegistry.counter("bulk_update.strategy.heavy.executions").increment()
        
        val jobParameters = JobParametersBuilder()
            .addLong("startTime", System.currentTimeMillis())
            .addDouble("multiplier", multiplier)
            .toJobParameters()
        
        val execution = [jobLauncher.run](http://jobLauncher.run)(bulkUpdateJob, jobParameters)
        
        val endTime = [Instant.now](http://Instant.now)()
        
        return BulkUpdateResult(
            strategy = BulkUpdateStrategy.HEAVY,
            totalRecords = execution.jobInstance.instanceId.toInt(),
            successRecords = execution.stepExecutions.sumOf { it.writeCount.toInt() },
            failedRecords = execution.stepExecutions.sumOf { it.writeSkipCount.toInt() },
            startTime = startTime,
            endTime = endTime
        )
    }
}
```

---

## 🎯 Spring Batch Configuration

```kotlin
// infrastructure/batch/config/BatchConfiguration.kt
package [com.company](http://com.company).bulkupdate.infrastructure.batch.config

import [com.company](http://com.company).bulkupdate.domain.model.BulkUpdateEntity
import [com.company](http://com.company).bulkupdate.infrastructure.batch.reader.BulkUpdateItemReader
import [com.company](http://com.company).bulkupdate.infrastructure.batch.processor.BulkUpdateItemProcessor
import [com.company](http://com.company).bulkupdate.infrastructure.batch.writer.BulkUpdateItemWriter
import org.springframework.batch.core.Job
import org.springframework.batch.core.Step
import org.springframework.batch.core.configuration.annotation.EnableBatchProcessing
import org.springframework.batch.core.job.builder.JobBuilder
import org.springframework.batch.core.repository.JobRepository
import org.springframework.batch.core.step.builder.StepBuilder
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.transaction.PlatformTransactionManager

@Configuration
@EnableBatchProcessing
class BatchConfiguration(
    private val jobRepository: JobRepository,
    private val transactionManager: PlatformTransactionManager
) {
    
    @Bean
    fun bulkUpdateJob(bulkUpdateStep: Step): Job {
        return JobBuilder("bulkUpdateJob", jobRepository)
            .start(bulkUpdateStep)
            .build()
    }
    
    @Bean
    fun bulkUpdateStep(
        reader: BulkUpdateItemReader,
        processor: BulkUpdateItemProcessor,
        writer: BulkUpdateItemWriter
    ): Step {
        return StepBuilder("bulkUpdateStep", jobRepository)
            .chunk<BulkUpdateEntity, BulkUpdateEntity>(1000, transactionManager)
            .reader(reader)
            .processor(processor)
            .writer(writer)
            .build()
    }
}
```

---

## 🌐 REST API

```kotlin
// infrastructure/web/controller/BulkUpdateController.kt
package [com.company](http://com.company).bulkupdate.infrastructure.web.controller

import [com.company](http://com.company).bulkupdate.application.dto.BulkUpdateRequest
import [com.company](http://com.company).bulkupdate.application.dto.BulkUpdateResponse
import [com.company](http://com.company).bulkupdate.application.usecase.EstimateBulkUpdateUseCase
import [com.company](http://com.company).bulkupdate.application.usecase.ExecuteBulkUpdateUseCase
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/v1/bulk-update")
@Tag(name = "Bulk Update", description = "Endpoints para operações de atualização em massa")
class BulkUpdateController(
    private val estimateUseCase: EstimateBulkUpdateUseCase,
    private val executeUseCase: ExecuteBulkUpdateUseCase
) {
    
    @PostMapping("/estimate")
    @Operation(summary = "Estimar volume e estratégia")
    fun estimate(@RequestBody request: BulkUpdateRequest): ResponseEntity<BulkUpdateResponse> {
        val response = estimateUseCase.execute(request)
        return ResponseEntity.ok(response)
    }
    
    @PostMapping("/execute")
    @Operation(summary = "Executar bulk update")
    fun execute(@RequestBody request: BulkUpdateRequest): ResponseEntity<BulkUpdateResponse> {
        val response = executeUseCase.execute(request)
        return ResponseEntity.ok(response)
    }
}
```

---

## 📊 Observabilidade

### Metrics

```kotlin
// infrastructure/observability/metrics/BulkUpdateMetrics.kt
package [com.company](http://com.company).bulkupdate.infrastructure.observability.metrics

import [com.company](http://com.company).bulkupdate.domain.model.BulkUpdateStrategy
import io.micrometer.core.instrument.MeterRegistry
import io.micrometer.core.instrument.Timer
import org.springframework.stereotype.Component
import java.time.Duration

@Component
class BulkUpdateMetrics(private val meterRegistry: MeterRegistry) {
    
    fun recordExecution(strategy: BulkUpdateStrategy, duration: Duration, recordCount: Int) {
        Timer.builder("bulk_update.execution.duration")
            .tag("strategy", [strategy.name](http://strategy.name))
            .register(meterRegistry)
            .record(duration)
        
        meterRegistry.counter(
            "bulk_update.records.processed",
            "strategy", [strategy.name](http://strategy.name)
        ).increment(recordCount.toDouble())
    }
    
    fun recordError(strategy: BulkUpdateStrategy, errorType: String) {
        meterRegistry.counter(
            "bulk_update.errors",
            "strategy", [strategy.name](http://strategy.name),
            "error_type", errorType
        ).increment()
    }
    
    fun recordThroughput(strategy: BulkUpdateStrategy, recordsPerSecond: Double) {
        meterRegistry.gauge(
            "bulk_update.throughput",
            listOf(io.micrometer.core.instrument.Tag.of("strategy", [strategy.name](http://strategy.name))),
            recordsPerSecond
        )
    }
}
```

---

## 🗄️ Database Setup

### Migration Flyway

```sql
-- src/main/resources/db/migration/V1__create_bulk_update_entity.sql
CREATE TABLE bulk_update_entity (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    valor_inicial DECIMAL(19, 4) NOT NULL,
    valor_final DECIMAL(19, 4),
    processed_at TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_bulk_update_valor_final ON bulk_update_entity(valor_final) WHERE valor_final IS NULL;
CREATE INDEX idx_bulk_update_processed_at ON bulk_update_entity(processed_at);
CREATE INDEX idx_bulk_update_created_at ON bulk_update_entity(created_at);
```

---

## 🧪 Testes

### Unit Tests

```kotlin
class BulkUpdateStrategyTest {
    @Test
    fun `should select LIGHT strategy for 500 records`() {
        val strategy = BulkUpdateStrategy.selectStrategy(500)
        assertThat(strategy).isEqualTo(BulkUpdateStrategy.LIGHT)
    }
    
    @Test
    fun `should select MEDIUM strategy for 50000 records`() {
        val strategy = BulkUpdateStrategy.selectStrategy(50000)
        assertThat(strategy).isEqualTo(BulkUpdateStrategy.MEDIUM)
    }
    
    @Test
    fun `should select HEAVY strategy for 2000000 records`() {
        val strategy = BulkUpdateStrategy.selectStrategy(2000000)
        assertThat(strategy).isEqualTo(BulkUpdateStrategy.HEAVY)
    }
}
```

### Integration Tests

```kotlin
@SpringBootTest
@Testcontainers
class BulkUpdateIntegrationTest {
    
    @Container
    private val postgres = PostgreSQLContainer<Nothing>("postgres:16-alpine").apply {
        withDatabaseName("testdb")
        withUsername("test")
        withPassword("test")
    }
    
    @Autowired
    private lateinit var executeUseCase: ExecuteBulkUpdateUseCase
    
    @Test
    fun `should process 1000 records with LIGHT strategy`() {
        // Given
        val entities = (1..1000).map { createTestEntity() }
        repository.saveAll(entities)
        
        val request = BulkUpdateRequest(multiplier = 1.5)
        
        // When
        val result = executeUseCase.execute(request)
        
        // Then
        assertThat(result.strategy).isEqualTo(BulkUpdateStrategy.LIGHT)
        assertThat(result.successRecords).isEqualTo(1000)
        assertThat(result.duration?.toMillis()).isLessThan(1000)
    }
}
```

---

## 🐳 Docker

### Dockerfile

```docker
FROM gradle:8-jdk21-alpine AS build
WORKDIR /app
COPY build.gradle.kts settings.gradle.kts ./
COPY src ./src
RUN gradle build --no-daemon -x test

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
COPY --from=build /app/build/libs/*.jar app.jar

ENV JAVA_OPTS="-Xmx2g -Xms512m"
EXPOSE 8080

ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]
```

### Docker Compose

```yaml
version: '3.8'

services:
  postgres:
    image: postgres:16-alpine
    environment:
      POSTGRES_DB: bulkupdate
      POSTGRES_USER: postgres
      POSTGRES_PASSWORD: postgres
    ports:
      - "5432:5432"
    volumes:
      - postgres_data:/var/lib/postgresql/data

  app:
    build: .
    ports:
      - "8080:8080"
    environment:
      SPRING_DATASOURCE_URL: jdbc:postgresql://postgres:5432/bulkupdate
      SPRING_DATASOURCE_USERNAME: postgres
      SPRING_DATASOURCE_PASSWORD: postgres
    depends_on:
      - postgres

  jaeger:
    image: jaegertracing/all-in-one:latest
    ports:
      - "16686:16686"
      - "4317:4317"

volumes:
  postgres_data:
```

---

## 🚀 CI/CD - GitHub Actions

```yaml
name: CI/CD Pipeline

on:
  push:
    branches: [ main, develop ]
  pull_request:
    branches: [ main, develop ]

jobs:
  build:
    runs-on: ubuntu-latest
    
    steps:
    - uses: actions/checkout@v4
    
    - name: Set up JDK 21
      uses: actions/setup-java@v4
      with:
        java-version: '21'
        distribution: 'temurin'
        cache: 'gradle'
    
    - name: Build with Gradle
      run: ./gradlew build
    
    - name: Run tests
      run: ./gradlew test
    
    - name: Build Docker image
      if: github.ref == 'refs/heads/main'
      run: docker build -t bulk-update-app:${{ github.sha }} .
```

---

## 📝 Checklist de Implementação

### Fase 1: Setup Base (Dia 1)

- [ ]  Criar estrutura do projeto com Gradle Kotlin DSL
- [ ]  Configurar dependências no build.gradle.kts
- [ ]  Implementar modelo de domínio
- [ ]  Criar migrations Flyway
- [ ]  Configurar PostgreSQL no docker-compose
- [ ]  Setup de testes com Testcontainers

### Fase 2: Core Business Logic (Dia 2-3)

- [ ]  Implementar Repository (interface + JPA)
- [ ]  Implementar LightUpdateStrategy (JDBC Batch)
- [ ]  Implementar MediumUpdateStrategy (Coroutines)
- [ ]  Implementar HeavyUpdateStrategy (Spring Batch)
- [ ]  Implementar StrategySelector
- [ ]  Criar Use Cases (Estimate + Execute)
- [ ]  Testes unitários para cada estratégia

### Fase 3: Spring Batch (Dia 4)

- [ ]  Configurar BatchConfiguration
- [ ]  Implementar ItemReader
- [ ]  Implementar ItemProcessor
- [ ]  Implementar ItemWriter
- [ ]  Testes de integração do batch

### Fase 4: API REST (Dia 5)

- [ ]  Criar Controllers (BulkUpdate + Status)
- [ ]  Implementar DTOs (Request + Response)
- [ ]  Implementar Exception Handler
- [ ]  Documentação Swagger/OpenAPI
- [ ]  Testes E2E da API

### Fase 5: Observabilidade (Dia 6)

- [ ]  Configurar Micrometer Metrics
- [ ]  Configurar OpenTelemetry Tracing
- [ ]  Criar custom metrics (BulkUpdateMetrics)
- [ ]  Integrar Jaeger no docker-compose

### Fase 6: DevOps (Dia 7)

- [ ]  Criar Dockerfile otimizado (multi-stage)
- [ ]  Configurar docker-compose completo
- [ ]  Criar GitHub Actions (CI/CD)
- [ ]  Configurar health checks

### Fase 7: Testes & Qualidade (Dia 8)

- [ ]  Cobertura de testes > 80%
- [ ]  Testes de carga (k6 ou JMeter)
- [ ]  Performance baseline (500, 50k, 2M registros)

### Fase 8: Documentação & Deploy (Dia 9-10)

- [ ]  [README.md](http://README.md) completo
- [ ]  Runbook operacional
- [ ]  Troubleshooting guide
- [ ]  Deploy em staging
- [ ]  Deploy em produção

---

## 🎯 Performance Targets

| Strategy | Volume | Target Time | Target Throughput | LIGHT | 500 | < 800ms | 625 rec/s |
| --- | --- | --- | --- | --- | --- | --- | --- |
| MEDIUM | 50,000 | < 30s | 1,666 rec/s | HEAVY | 2,000,000 | < 30s | 66,666 rec/s |

---

## 📚 Referências

- Spring Batch Documentation
- Kotlin Coroutines Guide
- OpenTelemetry Java
- Test Pyramid
- Domain-Driven Design

---

## 🚨 Notas Importantes

1. **Escolha Estratégia Conservadora**: Sempre prefira MEDIUM se estiver em dúvida sobre o volume
2. **Monitore Recursos**: CPU, Memory, Database Connections devem ser observados
3. **Tenha Rollback Plan**: Sempre tenha backup antes de bulk updates em produção
4. **Feature Flags**: Implemente toggle para desabilitar funcionalidade rapidamente
5. **Rate Limiting**: Considere adicionar rate limiting na API
6. **Idempotência**: Garanta que operações sejam idempotentes
7. **Retry Policy**: Implemente retry com exponential backoff para falhas transientes

---

## 🎓 Próximos Passos Evolutivos

- [ ]  Implementar Circuit Breaker (Resilience4j)
- [ ]  Adicionar Kafka para processamento assíncrono
- [ ]  Implementar Dead Letter Queue para erros
- [ ]  Adicionar suporte a multi-tenancy
- [ ]  Implementar audit log completo
- [ ]  Criar dashboard de monitoramento (Grafana)
- [ ]  Implementar feature flags (LaunchDarkly ou similar)
- [ ]  Adicionar autenticação/autorização (OAuth2)

---

**Versão**: 1.0.0
**Última Atualização**: 15/10/2025
**Autor**: Technology Leadership Team
**Stack**: Spring Boot 3.2+ | Kotlin 1.9+ | Gradle 8+ | PostgreSQL 16+