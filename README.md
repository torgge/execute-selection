# Spring Bulk Operations

Aplicação Spring Boot em Kotlin para processar atualizações em massa (bulk operations) de forma adaptativa, selecionando automaticamente a melhor estratégia baseada no volume de dados.

## Visão Geral

Sistema que implementa três estratégias diferentes para processamento em massa:

- **LIGHT** (0-1.000 registros): JDBC Batch para pequenos volumes
- **MEDIUM** (1.001-100.000 registros): Kotlin Coroutines com chunking
- **HEAVY** (100.001+ registros): Spring Batch para grandes volumes

## Stack Tecnológico

- **Kotlin** 1.9+
- **Spring Boot** 3.2+
- **JDK** 21
- **PostgreSQL** 16+
- **Gradle** 8+ (Kotlin DSL)
- **Docker** & Docker Compose
- **OpenTelemetry** para observabilidade
- **Prometheus** & Grafana para métricas
- **Jaeger** para tracing distribuído

## Arquitetura

O projeto segue os princípios de DDD (Domain-Driven Design) e Arquitetura Hexagonal:

```
src/main/kotlin/com/company/bulkupdate/
├── domain/              # Camada de domínio (regras de negócio)
├── application/         # Casos de uso e DTOs
├── infrastructure/      # Implementações técnicas
│   ├── persistence/     # JPA e repositórios
│   ├── batch/          # Estratégias de bulk update
│   ├── observability/  # Métricas e tracing
│   └── web/            # Controllers REST
└── config/             # Configurações Spring
```

## Requisitos

- JDK 21+
- Docker & Docker Compose
- 4GB+ RAM disponível

## Quick Start

### Opção 1: Script Interativo (Recomendado)

Use o script de gerenciamento interativo para controlar todos os serviços e testar a aplicação:

```bash
./manage-services.sh
```

O script oferece um menu completo com:
- Iniciar/parar/reiniciar serviços
- Popular banco com dados de teste
- Executar testes automatizados da API
- Testes de carga (benchmark) para cada estratégia
- Visualizar logs de serviços específicos
- Remover todos os containers e volumes

Veja [USAGE.md](USAGE.md) para documentação completa do script.

### Opção 2: Manualmente com Docker Compose

#### 1. Clone o repositório

```bash
git clone <repository-url>
cd spring-bulk-operations
```

#### 2. Inicie os serviços com Docker Compose

```bash
docker-compose up -d
```

Isso irá iniciar:
- PostgreSQL (porta 5432)
- Aplicação (porta 8080)
- Jaeger (porta 16686)
- Prometheus (porta 9090)
- Grafana (porta 3000)

#### 3. Acesse a aplicação

- API: http://localhost:8080
- Swagger UI: http://localhost:8080/swagger-ui.html
- Actuator Health: http://localhost:8080/actuator/health
- Jaeger UI: http://localhost:16686
- Prometheus: http://localhost:9090
- Grafana: http://localhost:3000 (admin/admin)

## API Endpoints

### Estimar Volume e Estratégia

```bash
POST /api/v1/bulk-update/estimate
Content-Type: application/json

{
  "multiplier": 1.5
}
```

Resposta:
```json
{
  "estimatedRecords": 50000,
  "recommendedStrategy": "MEDIUM",
  "strategyDescription": "Coroutines com chunking para volumes médios"
}
```

### Executar Bulk Update

```bash
POST /api/v1/bulk-update/execute
Content-Type: application/json

{
  "multiplier": 2.0,
  "forceStrategy": "MEDIUM"  // opcional
}
```

Resposta:
```json
{
  "strategy": "MEDIUM",
  "totalRecords": 50000,
  "successRecords": 50000,
  "failedRecords": 0,
  "successRate": 100.0,
  "startTime": "2025-01-15T10:00:00Z",
  "endTime": "2025-01-15T10:00:25Z",
  "duration": "PT25S",
  "throughput": 2000.0,
  "isSuccessful": true
}
```

### Status dos Registros

```bash
GET /api/v1/bulk-update/status/unprocessed
GET /api/v1/bulk-update/status/total
```

## Desenvolvimento Local

### Build da aplicação

```bash
./gradlew build
```

### Executar testes

```bash
./gradlew test
```

### Verificar cobertura de testes

```bash
./gradlew jacocoTestReport
./gradlew jacocoTestCoverageVerification
```

### Executar aplicação local

```bash
./gradlew bootRun
```

Ou com variáveis de ambiente:

```bash
export DATABASE_URL=jdbc:postgresql://localhost:5432/bulkupdate
export DATABASE_USERNAME=postgres
export DATABASE_PASSWORD=postgres
./gradlew bootRun
```

## Configuração

As principais configurações estão em `src/main/resources/application.yml`:

```yaml
spring:
  datasource:
    url: ${DATABASE_URL:jdbc:postgresql://localhost:5432/bulkupdate}
    username: ${DATABASE_USERNAME:postgres}
    password: ${DATABASE_PASSWORD:postgres}

batch:
  chunk-size: 1000
  parallelism: 4
  light-max-records: 1000
  medium-max-records: 100000
```

## Estratégias de Processamento

### LIGHT Strategy (JDBC Batch)
- Ideal para: 0-1.000 registros
- Tecnologia: JDBC BatchPreparedStatementSetter
- Performance: < 800ms para 500 registros

### MEDIUM Strategy (Coroutines)
- Ideal para: 1.001-100.000 registros
- Tecnologia: Kotlin Coroutines + Chunking
- Paralelismo: 4 workers concorrentes
- Chunk size: 1.000 registros
- Performance: < 30s para 50.000 registros

### HEAVY Strategy (Spring Batch)
- Ideal para: 100.001+ registros
- Tecnologia: Spring Batch com ItemReader/Processor/Writer
- Chunk size: 1.000 registros
- Performance: < 30s para 2M registros

## Observabilidade

### Métricas Disponíveis

- `bulk_update.execution.duration` - Duração da execução por estratégia
- `bulk_update.records.processed` - Total de registros processados
- `bulk_update.throughput` - Throughput em registros/segundo
- `bulk_update.errors` - Erros por estratégia
- `bulk_update.strategy.selected` - Contagem de seleção por estratégia

### Tracing

Todas as operações são rastreadas via OpenTelemetry e podem ser visualizadas no Jaeger:

http://localhost:16686

### Health Checks

```bash
curl http://localhost:8080/actuator/health
```

## CI/CD

O projeto possui pipeline GitHub Actions configurado que:

1. Build e testes automatizados
2. Verificação de cobertura de código (mínimo 80%)
3. Build de imagem Docker
4. Security scan de dependências

## Performance Targets

| Estratégia | Volume | Tempo Alvo | Throughput Alvo |
|-----------|---------|------------|-----------------|
| LIGHT | 500 | < 800ms | 625 rec/s |
| MEDIUM | 50.000 | < 30s | 1.666 rec/s |
| HEAVY | 2.000.000 | < 30s | 66.666 rec/s |

## Troubleshooting

### Problema: Conexão com PostgreSQL falha

Verifique se o PostgreSQL está rodando:
```bash
docker-compose ps postgres
```

Logs do PostgreSQL:
```bash
docker-compose logs postgres
```

### Problema: Out of Memory

Ajuste as configurações de memória no `docker-compose.yml`:
```yaml
environment:
  JAVA_OPTS: "-Xmx4g -Xms1g"
```

### Problema: Migrations Flyway falhando

Limpe o banco e reinicie:
```bash
docker-compose down -v
docker-compose up -d
```

## Contribuindo

1. Fork o projeto
2. Crie uma branch para sua feature (`git checkout -b feature/amazing-feature`)
3. Commit suas mudanças (`git commit -m 'Add amazing feature'`)
4. Push para a branch (`git push origin feature/amazing-feature`)
5. Abra um Pull Request

## Licença

Este projeto está sob a licença MIT.

## Autores

Technology Leadership Team

## Contato

Para questões ou sugestões, abra uma issue no GitHub.
