#!/bin/bash

# Cores para output
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
BLUE='\033[0;34m'
CYAN='\033[0;36m'
MAGENTA='\033[0;35m'
NC='\033[0m' # No Color

# Variáveis
APP_URL="http://localhost:8080"
JAEGER_URL="http://localhost:16686"
PROMETHEUS_URL="http://localhost:9090"
GRAFANA_URL="http://localhost:3000"

# Estado dos serviços
SERVICES_RUNNING=false

# Funções auxiliares
print_header() {
    clear
    echo -e "${CYAN}"
    echo "╔════════════════════════════════════════════════════════════════════╗"
    echo "║      Spring Bulk Operations - Automated Testing Suite             ║"
    echo "╚════════════════════════════════════════════════════════════════════╝"
    echo -e "${NC}"
}

print_success() {
    echo -e "${GREEN}✓ $1${NC}"
}

print_error() {
    echo -e "${RED}✗ $1${NC}"
}

print_info() {
    echo -e "${BLUE}ℹ $1${NC}"
}

print_warning() {
    echo -e "${YELLOW}⚠ $1${NC}"
}

print_separator() {
    echo -e "${CYAN}═══════════════════════════════════════════════════════════════════${NC}"
}

wait_for_service() {
    local url=$1
    local service_name=$2
    local max_attempts=60
    local attempt=0

    echo -e "${YELLOW}Aguardando $service_name estar disponível...${NC}"

    while [ $attempt -lt $max_attempts ]; do
        if curl -s -f -o /dev/null "$url"; then
            print_success "$service_name está disponível!"
            return 0
        fi

        echo -n "."
        sleep 2
        attempt=$((attempt + 1))
    done

    print_error "$service_name não respondeu após $((max_attempts * 2)) segundos"
    return 1
}

# Função para verificar se Docker está rodando
check_docker() {
    if ! docker info > /dev/null 2>&1; then
        print_error "Docker não está rodando. Por favor, inicie o Docker primeiro."
        exit 1
    fi
}

# Função para iniciar serviços
start_services() {
    print_header
    print_separator
    echo -e "${CYAN}INICIANDO SERVIÇOS${NC}"
    print_separator
    echo ""

    check_docker

    # Construir e iniciar containers
    echo -e "${BLUE}Construindo e iniciando containers...${NC}"
    docker-compose up -d --build

    if [ $? -ne 0 ]; then
        print_error "Falha ao iniciar containers"
        return 1
    fi

    print_success "Containers iniciados"
    echo ""

    # Aguardar serviços
    wait_for_service "$APP_URL/actuator/health" "Spring Boot Application"
    wait_for_service "$JAEGER_URL" "Jaeger"
    wait_for_service "$PROMETHEUS_URL" "Prometheus"
    wait_for_service "$GRAFANA_URL" "Grafana"

    echo ""
    print_success "Todos os serviços estão rodando!"
    SERVICES_RUNNING=true

    sleep 2
}

# Função para parar serviços
stop_services() {
    print_info "Parando serviços..."
    docker-compose stop > /dev/null 2>&1
    print_success "Serviços parados"
    SERVICES_RUNNING=false
}

# Função para remover tudo
cleanup_all() {
    print_info "Removendo containers, volumes e dados..."
    docker-compose down -v --remove-orphans > /dev/null 2>&1
    print_success "Limpeza completa realizada"
    SERVICES_RUNNING=false
}

# Função para executar teste completo
run_test_suite() {
    local strategy=$1
    local records=$2
    local strategy_name=$3

    print_header
    print_separator
    echo -e "${CYAN}TESTE DE CARGA - ESTRATÉGIA $strategy_name${NC}"
    print_separator
    echo ""

    print_info "Configuração do teste:"
    echo "  • Estratégia: $strategy_name"
    echo "  • Registros: $records"
    echo "  • Multiplier: 1.5"
    echo ""

    # Limpar dados anteriores
    print_info "Preparando ambiente de teste..."
    docker exec -i bulkupdate-postgres psql -U postgres -d bulkupdate -c "TRUNCATE bulk_update_entity CASCADE;" > /dev/null 2>&1

    # Inserir registros
    print_info "Inserindo $records registros..."
    docker exec -i bulkupdate-postgres psql -U postgres -d bulkupdate > /dev/null 2>&1 <<EOF
INSERT INTO bulk_update_entity (id, valor_inicial, created_at, updated_at)
SELECT
    gen_random_uuid(),
    ROUND((RANDOM() * 1000)::numeric, 2),
    CURRENT_TIMESTAMP,
    CURRENT_TIMESTAMP
FROM generate_series(1, $records);
EOF

    if [ $? -eq 0 ]; then
        print_success "$records registros inseridos"
    else
        print_error "Erro ao inserir registros"
        return 1
    fi

    echo ""
    print_separator
    echo -e "${YELLOW}EXECUTANDO BULK UPDATE...${NC}"
    print_separator
    echo ""

    # Registrar tempo de início
    start_time=$(date +%s)

    # Executar bulk update
    response=$(curl -s -X POST "$APP_URL/api/v1/bulk-update/execute" \
        -H "Content-Type: application/json" \
        -d "{\"multiplier\": 1.5, \"forceStrategy\": \"$strategy\"}")

    # Calcular tempo de execução
    end_time=$(date +%s)
    elapsed=$((end_time - start_time))

    # Extrair métricas
    if command -v jq &> /dev/null; then
        total=$(echo "$response" | jq -r '.totalRecords' 2>/dev/null)
        success=$(echo "$response" | jq -r '.successRecords' 2>/dev/null)
        failed=$(echo "$response" | jq -r '.failedRecords' 2>/dev/null)
        throughput=$(echo "$response" | jq -r '.throughput' 2>/dev/null)
        success_rate=$(echo "$response" | jq -r '.successRate' 2>/dev/null)
        duration=$(echo "$response" | jq -r '.duration' 2>/dev/null)
    else
        # Fallback sem jq
        total=$(echo "$response" | grep -o '"totalRecords":[0-9]*' | cut -d':' -f2)
        success=$(echo "$response" | grep -o '"successRecords":[0-9]*' | cut -d':' -f2)
        throughput=$(echo "$response" | grep -o '"throughput":[0-9.]*' | cut -d':' -f2)
    fi

    # Exibir resultados
    echo ""
    print_separator
    echo -e "${GREEN}RESULTADOS DO TESTE - ESTRATÉGIA $strategy_name${NC}"
    print_separator
    echo ""

    if [ -n "$total" ] && [ "$total" != "null" ]; then
        echo -e "${CYAN}📊 Métricas de Processamento:${NC}"
        echo "   Registros Totais:      $total"
        echo "   Registros Processados: $success"
        echo "   Registros Falhados:    ${failed:-0}"
        echo "   Taxa de Sucesso:       ${success_rate}%"
        echo ""
        echo -e "${CYAN}⚡ Performance:${NC}"
        echo "   Tempo Total:           ${elapsed}s"
        echo "   Duração (API):         ${duration}"
        echo "   Throughput:            ${throughput} rec/s"
        echo ""

        # Avaliar performance
        if [ "$strategy" = "LIGHT" ]; then
            target=800
            target_unit="ms"
            target_throughput=625
        elif [ "$strategy" = "MEDIUM" ]; then
            target=30
            target_unit="s"
            target_throughput=1666
        else
            target=30
            target_unit="s"
            target_throughput=66666
        fi

        echo -e "${CYAN}🎯 Avaliação:${NC}"
        if (( elapsed < target )); then
            print_success "Performance EXCELENTE! (< ${target}${target_unit})"
        elif (( elapsed < target * 2 )); then
            print_warning "Performance ACEITÁVEL (< ${target*2}${target_unit})"
        else
            print_error "Performance ABAIXO DO ESPERADO (> ${target*2}${target_unit})"
        fi

        echo ""
        print_info "URLs para análise detalhada:"
        echo "   • Jaeger (Tracing):     $JAEGER_URL"
        echo "   • Prometheus (Metrics): $PROMETHEUS_URL"
        echo "   • Grafana (Dashboards): $GRAFANA_URL"
    else
        print_error "Erro ao processar resposta da API"
        echo "$response"
    fi

    echo ""
    print_separator
    echo ""
}

# Menu de visualização de serviços
show_services_menu() {
    while true; do
        print_header
        print_separator
        echo -e "${CYAN}VISUALIZAÇÃO DE SERVIÇOS${NC}"
        print_separator
        echo ""
        echo -e "${GREEN}Interfaces Web:${NC}"
        echo "  1) Abrir Swagger UI (Documentação API)"
        echo "  2) Abrir Jaeger (Distributed Tracing)"
        echo "  3) Abrir Prometheus (Metrics)"
        echo "  4) Abrir Grafana (Dashboards)"
        echo ""
        echo -e "${YELLOW}Logs em Tempo Real:${NC}"
        echo "  5) Logs da Aplicação Spring Boot"
        echo "  6) Logs do PostgreSQL"
        echo "  7) Logs do Jaeger"
        echo "  8) Logs de TODOS os serviços"
        echo ""
        echo -e "${BLUE}Shell/Terminal:${NC}"
        echo "  9) Shell no container da aplicação"
        echo " 10) Terminal PostgreSQL (psql)"
        echo ""
        echo -e "${MAGENTA}Status:${NC}"
        echo " 11) Status de todos os containers"
        echo " 12) Verificar health da aplicação"
        echo ""
        echo "  0) Voltar"
        echo ""
        print_separator
        echo -n "Escolha uma opção: "
        read service_choice

        case $service_choice in
            1)
                print_info "Abrindo Swagger UI..."
                open "$APP_URL/swagger-ui.html" 2>/dev/null || xdg-open "$APP_URL/swagger-ui.html" 2>/dev/null || print_info "URL: $APP_URL/swagger-ui.html"
                ;;
            2)
                print_info "Abrindo Jaeger UI..."
                open "$JAEGER_URL" 2>/dev/null || xdg-open "$JAEGER_URL" 2>/dev/null || print_info "URL: $JAEGER_URL"
                ;;
            3)
                print_info "Abrindo Prometheus..."
                open "$PROMETHEUS_URL" 2>/dev/null || xdg-open "$PROMETHEUS_URL" 2>/dev/null || print_info "URL: $PROMETHEUS_URL"
                ;;
            4)
                print_info "Abrindo Grafana..."
                open "$GRAFANA_URL" 2>/dev/null || xdg-open "$GRAFANA_URL" 2>/dev/null || print_info "URL: $GRAFANA_URL (admin/admin)"
                ;;
            5)
                print_info "Exibindo logs da aplicação (Ctrl+C para sair)..."
                sleep 2
                docker-compose logs -f app
                ;;
            6)
                print_info "Exibindo logs do PostgreSQL (Ctrl+C para sair)..."
                sleep 2
                docker-compose logs -f postgres
                ;;
            7)
                print_info "Exibindo logs do Jaeger (Ctrl+C para sair)..."
                sleep 2
                docker-compose logs -f jaeger
                ;;
            8)
                print_info "Exibindo logs de todos os serviços (Ctrl+C para sair)..."
                sleep 2
                docker-compose logs -f
                ;;
            9)
                print_info "Abrindo shell no container da aplicação..."
                docker exec -it bulkupdate-app sh
                ;;
            10)
                print_info "Abrindo psql no PostgreSQL..."
                docker exec -it bulkupdate-postgres psql -U postgres -d bulkupdate
                ;;
            11)
                print_header
                echo -e "${CYAN}Status dos Containers:${NC}"
                echo ""
                docker-compose ps
                echo ""
                ;;
            12)
                print_info "Verificando health da aplicação..."
                echo ""
                curl -s "$APP_URL/actuator/health" | jq '.' 2>/dev/null || curl -s "$APP_URL/actuator/health"
                echo ""
                ;;
            0)
                return
                ;;
            *)
                print_error "Opção inválida"
                ;;
        esac

        if [ "$service_choice" != "11" ] && [ "$service_choice" != "12" ]; then
            echo ""
            echo -n "Pressione ENTER para continuar..."
            read
        fi
    done
}

# Menu pós-teste
post_test_menu() {
    while true; do
        print_header
        print_separator
        echo -e "${CYAN}O QUE DESEJA FAZER AGORA?${NC}"
        print_separator
        echo ""
        echo -e "${GREEN}Executar Testes:${NC}"
        echo "  1) Executar teste LIGHT (500 registros)"
        echo "  2) Executar teste MEDIUM (5.000 registros)"
        echo "  3) Executar teste HEAVY (150.000 registros)"
        echo ""
        echo -e "${BLUE}Visualizar:${NC}"
        echo "  4) Abrir menu de visualização de serviços"
        echo ""
        echo -e "${YELLOW}Gerenciar:${NC}"
        echo "  5) Parar serviços (manter dados)"
        echo "  6) Finalizar e limpar tudo (remover containers e volumes)"
        echo ""
        echo "  0) Sair (manter serviços rodando)"
        echo ""
        print_separator
        echo -n "Escolha uma opção: "
        read post_choice

        case $post_choice in
            1)
                run_test_suite "LIGHT" 500 "LIGHT"
                ;;
            2)
                run_test_suite "MEDIUM" 5000 "MEDIUM"
                ;;
            3)
                run_test_suite "HEAVY" 150000 "HEAVY"
                ;;
            4)
                show_services_menu
                ;;
            5)
                stop_services
                print_success "Serviços parados. Dados preservados."
                echo ""
                echo -n "Pressione ENTER para continuar..."
                read
                return
                ;;
            6)
                echo ""
                print_warning "Isso irá REMOVER todos os containers, volumes e dados!"
                echo -n "Tem certeza? (sim/não): "
                read confirmation

                if [ "$confirmation" = "sim" ]; then
                    cleanup_all
                    print_success "Limpeza completa realizada!"
                    echo ""
                    echo -n "Pressione ENTER para sair..."
                    read
                    exit 0
                else
                    print_info "Operação cancelada"
                fi
                ;;
            0)
                if [ "$SERVICES_RUNNING" = true ]; then
                    print_info "Saindo... (serviços continuam rodando)"
                    print_info "Para parar os serviços execute: docker-compose stop"
                else
                    print_info "Saindo..."
                fi
                exit 0
                ;;
            *)
                print_error "Opção inválida"
                sleep 1
                ;;
        esac
    done
}

# Menu principal de teste
main_menu() {
    print_header
    print_separator
    echo -e "${CYAN}ESCOLHA O TESTE DE CARGA${NC}"
    print_separator
    echo ""
    echo -e "${GREEN}Os testes iniciarão automaticamente todos os serviços necessários:${NC}"
    echo "  • PostgreSQL Database"
    echo "  • Spring Boot Application"
    echo "  • Jaeger (Distributed Tracing)"
    echo "  • Prometheus (Metrics)"
    echo "  • Grafana (Dashboards)"
    echo ""
    print_separator
    echo ""
    echo -e "${CYAN}Estratégias Disponíveis:${NC}"
    echo ""
    echo -e "${GREEN}1) LIGHT Strategy${NC}"
    echo "   • Volume: 500 registros"
    echo "   • Tecnologia: JDBC Batch"
    echo "   • Target: < 800ms"
    echo "   • Throughput esperado: 625 rec/s"
    echo ""
    echo -e "${YELLOW}2) MEDIUM Strategy${NC}"
    echo "   • Volume: 5.000 registros"
    echo "   • Tecnologia: Kotlin Coroutines + Chunking"
    echo "   • Target: < 30s"
    echo "   • Throughput esperado: 1.666 rec/s"
    echo ""
    echo -e "${RED}3) HEAVY Strategy${NC}"
    echo "   • Volume: 150.000 registros"
    echo "   • Tecnologia: Spring Batch"
    echo "   • Target: < 30s"
    echo "   • Throughput esperado: 66.666 rec/s"
    echo ""
    print_separator
    echo ""
    echo -e "${BLUE}Outras Opções:${NC}"
    echo ""
    echo "  4) Verificar requisitos do sistema"
    echo "  5) Apenas iniciar serviços (sem teste)"
    echo ""
    echo "  0) Sair"
    echo ""
    print_separator
    echo -n "Escolha uma opção (0-5): "
    read choice

    case $choice in
        1)
            start_services
            if [ $? -eq 0 ]; then
                sleep 2
                run_test_suite "LIGHT" 500 "LIGHT"
                echo -n "Pressione ENTER para continuar..."
                read
                post_test_menu
            fi
            ;;
        2)
            start_services
            if [ $? -eq 0 ]; then
                sleep 2
                run_test_suite "MEDIUM" 5000 "MEDIUM"
                echo -n "Pressione ENTER para continuar..."
                read
                post_test_menu
            fi
            ;;
        3)
            start_services
            if [ $? -eq 0 ]; then
                sleep 2
                print_warning "O teste HEAVY pode levar vários minutos..."
                sleep 2
                run_test_suite "HEAVY" 150000 "HEAVY"
                echo -n "Pressione ENTER para continuar..."
                read
                post_test_menu
            fi
            ;;
        4)
            print_header
            print_info "Verificando requisitos do sistema..."
            echo ""

            # Docker
            if command -v docker &> /dev/null; then
                print_success "Docker instalado: $(docker --version)"
            else
                print_error "Docker NÃO ENCONTRADO"
            fi

            # Docker Compose
            if command -v docker-compose &> /dev/null; then
                print_success "Docker Compose instalado: $(docker-compose --version)"
            else
                print_error "Docker Compose NÃO ENCONTRADO"
            fi

            # curl
            if command -v curl &> /dev/null; then
                print_success "curl instalado: $(curl --version | head -n1)"
            else
                print_error "curl NÃO ENCONTRADO"
            fi

            # jq
            if command -v jq &> /dev/null; then
                print_success "jq instalado: $(jq --version)"
            else
                print_warning "jq NÃO ENCONTRADO (opcional, mas recomendado)"
            fi

            echo ""
            echo -n "Pressione ENTER para voltar..."
            read
            main_menu
            ;;
        5)
            start_services
            if [ $? -eq 0 ]; then
                echo ""
                print_success "Serviços iniciados com sucesso!"
                echo ""
                print_info "URLs disponíveis:"
                echo "  • API:        $APP_URL"
                echo "  • Swagger:    $APP_URL/swagger-ui.html"
                echo "  • Jaeger:     $JAEGER_URL"
                echo "  • Prometheus: $PROMETHEUS_URL"
                echo "  • Grafana:    $GRAFANA_URL (admin/admin)"
                echo ""
                echo -n "Pressione ENTER para continuar..."
                read
                post_test_menu
            fi
            ;;
        0)
            print_info "Saindo..."
            exit 0
            ;;
        *)
            print_error "Opção inválida"
            sleep 1
            main_menu
            ;;
    esac
}

# Verificar se está na raiz do projeto
if [ ! -f "docker-compose.yml" ]; then
    print_error "Este script deve ser executado na raiz do projeto (onde está o docker-compose.yml)"
    exit 1
fi

# Verificar Docker
check_docker

# Limpar tela e iniciar
clear
main_menu
