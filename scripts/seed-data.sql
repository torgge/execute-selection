-- Script para popular o banco com dados de teste
-- Execute após a aplicação ter sido iniciada e as migrations aplicadas

-- Inserir 500 registros para testar estratégia LIGHT
INSERT INTO bulk_update_entity (id, valor_inicial, created_at, updated_at)
SELECT
    gen_random_uuid(),
    ROUND((RANDOM() * 1000)::numeric, 2),
    CURRENT_TIMESTAMP,
    CURRENT_TIMESTAMP
FROM generate_series(1, 500);

-- Inserir 5000 registros para testar estratégia MEDIUM
INSERT INTO bulk_update_entity (id, valor_inicial, created_at, updated_at)
SELECT
    gen_random_uuid(),
    ROUND((RANDOM() * 1000)::numeric, 2),
    CURRENT_TIMESTAMP,
    CURRENT_TIMESTAMP
FROM generate_series(1, 5000);

-- Comentar as linhas abaixo se quiser testar apenas LIGHT e MEDIUM
-- Para testar estratégia HEAVY, descomente as linhas abaixo:

-- INSERT INTO bulk_update_entity (id, valor_inicial, created_at, updated_at)
-- SELECT
--     gen_random_uuid(),
--     ROUND((RANDOM() * 1000)::numeric, 2),
--     CURRENT_TIMESTAMP,
--     CURRENT_TIMESTAMP
-- FROM generate_series(1, 150000);

-- Verificar quantos registros foram inseridos
SELECT COUNT(*) as total_records FROM bulk_update_entity;
SELECT COUNT(*) as unprocessed_records FROM bulk_update_entity WHERE valor_final IS NULL;
