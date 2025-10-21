# Guia de Uso - Spring Bulk Operations

## Script Interativo de Testes Automatizados

Este projeto inclui um script bash interativo totalmente automatizado para executar testes de carga das três estratégias de bulk update.

### Como Usar

```bash
./manage-services.sh
```

## 🎯 Fluxo Principal

O script segue um fluxo simples e automatizado:

### 1️⃣ Menu Principal - Escolha o Teste

Ao iniciar, você escolhe qual teste executar:

```
╔════════════════════════════════════════════════════════════════════╗
║      Spring Bulk Operations - Automated Testing Suite             ║
╚════════════════════════════════════════════════════════════════════╝

ESCOLHA O TESTE DE CARGA

Os testes iniciarão automaticamente todos os serviços necessários:
  • PostgreSQL Database
  • Spring Boot Application
  • Jaeger (Distributed Tracing)
  • Prometheus (Metrics)
  • Grafana (Dashboards)

Estratégias Disponíveis:

1) LIGHT Strategy
   • Volume: 500 registros
   • Tecnologia: JDBC Batch
   • Target: < 800ms
   • Throughput esperado: 625 rec/s

2) MEDIUM Strategy
   • Volume: 5.000 registros
   • Tecnologia: Kotlin Coroutines + Chunking
   • Target: < 30s
   • Throughput esperado: 1.666 rec/s

3) HEAVY Strategy
   • Volume: 150.000 registros
   • Tecnologia: Spring Batch
   • Target: < 30s
   • Throughput esperado: 66.666 rec/s

Outras Opções:

  4) Verificar requisitos do sistema
  5) Apenas iniciar serviços (sem teste)

  0) Sair

Escolha uma opção (0-5):
```

### 2️⃣ Execução Automática

Ao escolher uma opção (1, 2 ou 3), o script:

1. **Inicia todos os serviços** automaticamente
   - PostgreSQL
   - Spring Boot Application
   - Jaeger, Prometheus, Grafana
   - Aguarda todos estarem disponíveis

2. **Prepara o ambiente**
   - Limpa dados anteriores
   - Insere quantidade específica de registros

3. **Executa o teste**
   - Força a estratégia escolhida
   - Mede tempo de execução
   - Captura todas as métricas

4. **Exibe resultados completos**
   ```
   ═══════════════════════════════════════════════════════════════════
   RESULTADOS DO TESTE - ESTRATÉGIA MEDIUM
   ═══════════════════════════════════════════════════════════════════

   📊 Métricas de Processamento:
      Registros Totais:      5000
      Registros Processados: 5000
      Registros Falhados:    0
      Taxa de Sucesso:       100.0%

   ⚡ Performance:
      Tempo Total:           12s
      Duração (API):         PT12.345S
      Throughput:            416.67 rec/s

   🎯 Avaliação:
   ✓ Performance EXCELENTE! (< 30s)

   ℹ URLs para análise detalhada:
      • Jaeger (Tracing):     http://localhost:16686
      • Prometheus (Metrics): http://localhost:9090
      • Grafana (Dashboards): http://localhost:3000
   ```

### 3️⃣ Menu Pós-Teste

Após cada teste, você tem várias opções:

```
═══════════════════════════════════════════════════════════════════
O QUE DESEJA FAZER AGORA?
═══════════════════════════════════════════════════════════════════

Executar Testes:
  1) Executar teste LIGHT (500 registros)
  2) Executar teste MEDIUM (5.000 registros)
  3) Executar teste HEAVY (150.000 registros)

Visualizar:
  4) Abrir menu de visualização de serviços

Gerenciar:
  5) Parar serviços (manter dados)
  6) Finalizar e limpar tudo (remover containers e volumes)

  0) Sair (manter serviços rodando)
```

**Opções disponíveis:**

- **1, 2, 3**: Executar outro teste (LIGHT, MEDIUM ou HEAVY)
- **4**: Abrir menu de visualização
- **5**: Parar serviços mas manter dados
- **6**: Limpar completamente (remove tudo)
- **0**: Sair mantendo serviços rodando

### 4️⃣ Menu de Visualização

Ao escolher opção 4 no menu pós-teste:

```
═══════════════════════════════════════════════════════════════════
VISUALIZAÇÃO DE SERVIÇOS
═══════════════════════════════════════════════════════════════════

Interfaces Web:
  1) Abrir Swagger UI (Documentação API)
  2) Abrir Jaeger (Distributed Tracing)
  3) Abrir Prometheus (Metrics)
  4) Abrir Grafana (Dashboards)

Logs em Tempo Real:
  5) Logs da Aplicação Spring Boot
  6) Logs do PostgreSQL
  7) Logs do Jaeger
  8) Logs de TODOS os serviços

Shell/Terminal:
  9) Shell no container da aplicação
 10) Terminal PostgreSQL (psql)

Status:
 11) Status de todos os containers
 12) Verificar health da aplicação

  0) Voltar
```

## 📋 Cenários de Uso

### Cenário 1: Teste Rápido - LIGHT

```bash
./manage-services.sh

# Escolha: 1 (LIGHT)
# Aguarde ~2 minutos (build + start + teste)
# Veja resultados
# Escolha: 0 (sair)
```

**Resultado esperado:**
- Serviços iniciam
- 500 registros processados
- Performance < 800ms
- Throughput > 625 rec/s

### Cenário 2: Teste Completo - Todas Estratégias

```bash
./manage-services.sh

# Escolha: 1 (LIGHT)
# Veja resultados
# Escolha: 2 (MEDIUM)
# Veja resultados
# Escolha: 3 (HEAVY)
# Veja resultados
# Escolha: 6 (limpar tudo)
```

**Resultado esperado:**
- Todos os testes executados em sequência
- Métricas comparativas disponíveis
- Limpeza completa ao final

### Cenário 3: Análise Detalhada

```bash
./manage-services.sh

# Escolha: 2 (MEDIUM)
# Veja resultados
# Escolha: 4 (visualização)
# Escolha: 2 (Jaeger) - analise traces
# Escolha: 3 (Prometheus) - veja métricas
# Escolha: 4 (Grafana) - visualize dashboards
# Escolha: 0 (voltar)
# Escolha: 5 (logs app) - veja logs detalhados
```

**Resultado esperado:**
- Teste executado
- Análise completa em Jaeger/Prometheus/Grafana
- Logs disponíveis para debugging

### Cenário 4: Debug e Investigação

```bash
./manage-services.sh

# Escolha: 5 (apenas iniciar serviços)
# Escolha: 4 (visualização)
# Escolha: 10 (psql) - investigue dados
# Execute queries SQL
# Escolha: 9 (shell app) - investigue container
# Escolha: 5 (logs) - monitore em tempo real
```

**Resultado esperado:**
- Ambiente completo disponível
- Acesso direto aos dados
- Debugging facilitado

## 🎨 Recursos Visuais

### Cores e Formatação

O script usa cores para facilitar a leitura:

- **Verde (✓)**: Sucesso, confirmações
- **Vermelho (✗)**: Erros, problemas
- **Amarelo (⚠)**: Avisos, atenção necessária
- **Azul (ℹ)**: Informações gerais
- **Ciano**: Títulos, separadores
- **Magenta**: Opções especiais

### Indicadores Visuais

```
✓ Containers iniciados
⚠ O teste HEAVY pode levar vários minutos...
✗ Docker não está rodando
ℹ Aguardando Spring Boot Application estar disponível...
```

### Progress Indicators

Durante a espera por serviços:
```
Aguardando Spring Boot Application estar disponível...
..........
✓ Spring Boot Application está disponível!
```

## 🚀 Dicas e Melhores Práticas

### Performance

1. **Primeira execução é mais lenta**: Build de imagens Docker
2. **Execuções subsequentes são rápidas**: Cache de imagens
3. **HEAVY demora mais**: 150k registros levam tempo

### Recursos

1. **Memória**: Garanta 4GB+ disponíveis
2. **CPU**: Testes HEAVY se beneficiam de múltiplos cores
3. **Disco**: ~2GB para imagens e volumes

### Workflow Recomendado

**Para desenvolvimento:**
```bash
./manage-services.sh
# Escolha: 5 (iniciar serviços)
# Desenvolva/teste manualmente
# Use opção 4 para visualizar logs
# Quando terminar: 6 (limpar)
```

**Para validação:**
```bash
./manage-services.sh
# Escolha: 1 (LIGHT)
# Escolha: 2 (MEDIUM)
# Compare resultados
# Escolha: 6 (limpar)
```

**Para benchmark:**
```bash
./manage-services.sh
# Escolha: 3 (HEAVY)
# Analise com opção 4 (Jaeger/Prometheus)
# Escolha: 6 (limpar)
```

## ⚙️ Requisitos

### Obrigatórios

- ✅ Docker
- ✅ Docker Compose
- ✅ curl
- ✅ Bash

### Opcionais (mas recomendados)

- ⭐ jq (para JSON formatado e colorido)

### Instalação do jq

```bash
# macOS
brew install jq

# Ubuntu/Debian
sudo apt-get install jq

# CentOS/RHEL
sudo yum install jq
```

## 🔧 Opções Avançadas

### Opção 4: Verificar Requisitos

Verifica se todas as dependências estão instaladas:

```
✓ Docker instalado: Docker version 24.0.0
✓ Docker Compose instalado: docker-compose version 1.29.2
✓ curl instalado: curl 7.88.1
⚠ jq NÃO ENCONTRADO (opcional, mas recomendado)
```

### Opção 5: Apenas Iniciar Serviços

Inicia todos os serviços sem executar testes:
- Útil para desenvolvimento
- Permite testes manuais via curl ou Swagger
- Acesso direto aos logs e containers

## 🐛 Troubleshooting

### Script não executa

```bash
chmod +x manage-services.sh
./manage-services.sh
```

### Docker não está rodando

```
✗ Docker não está rodando. Por favor, inicie o Docker primeiro.
```

**Solução:**
- macOS: Inicie Docker Desktop
- Linux: `sudo systemctl start docker`

### Serviço não responde

O script aguarda até 2 minutos por cada serviço. Se falhar:

1. Verifique logs: Opção 4 → Opção 5/6/7/8
2. Verifique status: Opção 4 → Opção 11
3. Reconstrua: Opção 6 (limpar) e tente novamente

### Teste falha

```
✗ Erro ao processar resposta da API
```

**Solução:**
1. Verifique health: Opção 4 → Opção 12
2. Veja logs da app: Opção 4 → Opção 5
3. Verifique PostgreSQL: Opção 4 → Opção 6

### Performance ruim

Se o teste reportar performance abaixo do esperado:

1. **Verifique recursos**: CPU, RAM, Disco
2. **Veja métricas**: Opção 4 → Opção 3 (Prometheus)
3. **Analise traces**: Opção 4 → Opção 2 (Jaeger)
4. **Compare**: Execute múltiplas vezes para média

## 📊 Interpretando Resultados

### Métricas de Processamento

- **Registros Totais**: Quantos foram enviados
- **Registros Processados**: Quantos foram atualizados com sucesso
- **Taxa de Sucesso**: % de sucesso (esperado: 100%)

### Performance

- **Tempo Total**: Medido pelo script (wall clock)
- **Duração (API)**: Reportado pela aplicação
- **Throughput**: Registros por segundo

### Avaliação

- ✅ **EXCELENTE**: Dentro do target
- ⚠️ **ACEITÁVEL**: Até 2x o target
- ❌ **ABAIXO**: Maior que 2x o target

## 🎯 Targets de Performance

| Estratégia | Registros | Target | Throughput |
|-----------|-----------|---------|-----------|
| LIGHT | 500 | < 800ms | > 625 rec/s |
| MEDIUM | 5.000 | < 30s | > 1.666 rec/s |
| HEAVY | 150.000 | < 30s | > 66.666 rec/s |

## 💡 Comandos Úteis

### Durante a execução

- **Ctrl+C**: Interrompe logs (não para serviços)
- **Enter**: Continua após pausas
- **0**: Volta ao menu anterior

### URLs Importantes

Todos os serviços ficam disponíveis após iniciar:

- **API**: http://localhost:8080
- **Swagger**: http://localhost:8080/swagger-ui.html
- **Actuator**: http://localhost:8080/actuator/health
- **Jaeger**: http://localhost:16686
- **Prometheus**: http://localhost:9090
- **Grafana**: http://localhost:3000 (admin/admin)

## 📝 Logs e Debugging

### Ver logs específicos

Use opção 4 (visualização) → 5/6/7 para logs individuais

### Ver todos os logs

Use opção 4 (visualização) → 8 para todos juntos

### Pesquisar nos logs

```bash
# Após escolher ver logs, em outro terminal:
docker-compose logs app | grep ERROR
docker-compose logs postgres | grep FATAL
```

### Exportar logs

```bash
docker-compose logs app > app-logs.txt
docker-compose logs postgres > postgres-logs.txt
```

---

**Versão do Script**: 2.0.0
**Última Atualização**: Outubro 2025
**Compatibilidade**: macOS, Linux (Bash 4+)
