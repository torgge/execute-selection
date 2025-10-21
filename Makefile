.PHONY: help start stop restart status logs clean test seed benchmark build

# Cores
GREEN  := \033[0;32m
YELLOW := \033[1;33m
CYAN   := \033[0;36m
NC     := \033[0m # No Color

help: ## Exibe este menu de ajuda
	@echo "$(CYAN)╔════════════════════════════════════════════════════════════╗$(NC)"
	@echo "$(CYAN)║         Spring Bulk Operations - Makefile                 ║$(NC)"
	@echo "$(CYAN)╚════════════════════════════════════════════════════════════╝$(NC)"
	@echo ""
	@echo "$(GREEN)Comandos disponíveis:$(NC)"
	@echo ""
	@grep -E '^[a-zA-Z_-]+:.*?## .*$$' $(MAKEFILE_LIST) | awk 'BEGIN {FS = ":.*?## "}; {printf "  $(CYAN)%-15s$(NC) %s\n", $$1, $$2}'
	@echo ""

start: ## Inicia todos os serviços
	@echo "$(YELLOW)Iniciando serviços...$(NC)"
	@docker-compose up -d --build
	@echo "$(GREEN)✓ Serviços iniciados$(NC)"
	@echo ""
	@echo "$(CYAN)URLs disponíveis:$(NC)"
	@echo "  • Aplicação:  http://localhost:8080"
	@echo "  • Swagger:    http://localhost:8080/swagger-ui.html"
	@echo "  • Jaeger:     http://localhost:16686"
	@echo "  • Prometheus: http://localhost:9090"
	@echo "  • Grafana:    http://localhost:3000"

stop: ## Para todos os serviços
	@echo "$(YELLOW)Parando serviços...$(NC)"
	@docker-compose stop
	@echo "$(GREEN)✓ Serviços parados$(NC)"

restart: stop start ## Reinicia todos os serviços

status: ## Exibe status dos serviços
	@docker-compose ps

logs: ## Exibe logs da aplicação
	@docker-compose logs -f app

logs-postgres: ## Exibe logs do PostgreSQL
	@docker-compose logs -f postgres

logs-all: ## Exibe logs de todos os serviços
	@docker-compose logs -f

clean: ## Remove todos containers, volumes e dados
	@echo "$(YELLOW)⚠ ATENÇÃO: Isso irá remover TODOS os containers e volumes!$(NC)"
	@echo -n "Tem certeza? [s/N] " && read ans && [ $${ans:-N} = s ]
	@docker-compose down -v --remove-orphans
	@echo "$(GREEN)✓ Tudo removido$(NC)"

seed: ## Popula banco de dados com dados de teste
	@echo "$(YELLOW)Populando banco de dados...$(NC)"
	@docker exec -i bulkupdate-postgres psql -U postgres -d bulkupdate < scripts/seed-data.sql
	@echo "$(GREEN)✓ Banco populado$(NC)"

health: ## Verifica health da aplicação
	@curl -s http://localhost:8080/actuator/health | jq '.' || curl -s http://localhost:8080/actuator/health

test-api: ## Testa endpoints da API
	@echo "$(CYAN)Testando API...$(NC)"
	@echo ""
	@echo "$(YELLOW)1. Health Check$(NC)"
	@curl -s http://localhost:8080/actuator/health | jq '.'
	@echo ""
	@echo "$(YELLOW)2. Status (não processados)$(NC)"
	@curl -s http://localhost:8080/api/v1/bulk-update/status/unprocessed | jq '.'
	@echo ""
	@echo "$(YELLOW)3. Estimar estratégia$(NC)"
	@curl -s -X POST http://localhost:8080/api/v1/bulk-update/estimate \
		-H "Content-Type: application/json" \
		-d '{"multiplier": 1.5}' | jq '.'
	@echo ""

estimate: ## Estima estratégia de processamento
	@curl -s -X POST http://localhost:8080/api/v1/bulk-update/estimate \
		-H "Content-Type: application/json" \
		-d '{"multiplier": 1.5}' | jq '.'

execute: ## Executa bulk update (use MULTIPLIER=2.0 para customizar)
	@echo "$(YELLOW)Executando bulk update...$(NC)"
	@curl -s -X POST http://localhost:8080/api/v1/bulk-update/execute \
		-H "Content-Type: application/json" \
		-d '{"multiplier": $(or $(MULTIPLIER),2.0)}' | jq '.'

build: ## Build do projeto com Gradle
	@echo "$(YELLOW)Compilando projeto...$(NC)"
	@./gradlew build --no-daemon
	@echo "$(GREEN)✓ Build concluído$(NC)"

test: ## Executa testes
	@echo "$(YELLOW)Executando testes...$(NC)"
	@./gradlew test --no-daemon
	@echo "$(GREEN)✓ Testes concluídos$(NC)"

coverage: ## Gera relatório de cobertura
	@./gradlew jacocoTestReport
	@echo "$(GREEN)✓ Relatório gerado em: build/reports/jacoco/test/html/index.html$(NC)"

benchmark-light: ## Teste de carga LIGHT (500 registros)
	@echo "$(CYAN)Benchmark LIGHT Strategy (500 registros)$(NC)"
	@docker exec -i bulkupdate-postgres psql -U postgres -d bulkupdate -c "TRUNCATE bulk_update_entity CASCADE;"
	@docker exec -i bulkupdate-postgres psql -U postgres -d bulkupdate -c \
		"INSERT INTO bulk_update_entity (id, valor_inicial, created_at, updated_at) \
		SELECT gen_random_uuid(), ROUND((RANDOM() * 1000)::numeric, 2), CURRENT_TIMESTAMP, CURRENT_TIMESTAMP \
		FROM generate_series(1, 500);"
	@curl -s -X POST http://localhost:8080/api/v1/bulk-update/execute \
		-H "Content-Type: application/json" \
		-d '{"multiplier": 1.5, "forceStrategy": "LIGHT"}' | jq '.'

benchmark-medium: ## Teste de carga MEDIUM (5.000 registros)
	@echo "$(CYAN)Benchmark MEDIUM Strategy (5.000 registros)$(NC)"
	@docker exec -i bulkupdate-postgres psql -U postgres -d bulkupdate -c "TRUNCATE bulk_update_entity CASCADE;"
	@docker exec -i bulkupdate-postgres psql -U postgres -d bulkupdate -c \
		"INSERT INTO bulk_update_entity (id, valor_inicial, created_at, updated_at) \
		SELECT gen_random_uuid(), ROUND((RANDOM() * 1000)::numeric, 2), CURRENT_TIMESTAMP, CURRENT_TIMESTAMP \
		FROM generate_series(1, 5000);"
	@curl -s -X POST http://localhost:8080/api/v1/bulk-update/execute \
		-H "Content-Type: application/json" \
		-d '{"multiplier": 1.5, "forceStrategy": "MEDIUM"}' | jq '.'

benchmark-heavy: ## Teste de carga HEAVY (150.000 registros)
	@echo "$(CYAN)Benchmark HEAVY Strategy (150.000 registros)$(NC)"
	@echo "$(YELLOW)Isso pode levar alguns minutos...$(NC)"
	@docker exec -i bulkupdate-postgres psql -U postgres -d bulkupdate -c "TRUNCATE bulk_update_entity CASCADE;"
	@docker exec -i bulkupdate-postgres psql -U postgres -d bulkupdate -c \
		"INSERT INTO bulk_update_entity (id, valor_inicial, created_at, updated_at) \
		SELECT gen_random_uuid(), ROUND((RANDOM() * 1000)::numeric, 2), CURRENT_TIMESTAMP, CURRENT_TIMESTAMP \
		FROM generate_series(1, 150000);"
	@curl -s -X POST http://localhost:8080/api/v1/bulk-update/execute \
		-H "Content-Type: application/json" \
		-d '{"multiplier": 1.5, "forceStrategy": "HEAVY"}' | jq '.'

open-swagger: ## Abre Swagger UI no navegador
	@open http://localhost:8080/swagger-ui.html || xdg-open http://localhost:8080/swagger-ui.html

open-jaeger: ## Abre Jaeger UI no navegador
	@open http://localhost:16686 || xdg-open http://localhost:16686

open-grafana: ## Abre Grafana no navegador
	@open http://localhost:3000 || xdg-open http://localhost:3000

open-prometheus: ## Abre Prometheus no navegador
	@open http://localhost:9090 || xdg-open http://localhost:9090

shell-app: ## Abre shell no container da aplicação
	@docker exec -it bulkupdate-app sh

shell-postgres: ## Abre psql no PostgreSQL
	@docker exec -it bulkupdate-postgres psql -U postgres -d bulkupdate

interactive: ## Executa script interativo
	@./manage-services.sh

docker-build: ## Build da imagem Docker
	@docker build -t spring-bulk-operations:latest .

docker-push: docker-build ## Build e push da imagem Docker (requer REGISTRY)
	@docker tag spring-bulk-operations:latest $(REGISTRY)/spring-bulk-operations:latest
	@docker push $(REGISTRY)/spring-bulk-operations:latest
