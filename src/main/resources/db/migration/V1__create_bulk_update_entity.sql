-- Create bulk_update_entity table
CREATE TABLE bulk_update_entity (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    valor_inicial DECIMAL(19, 4) NOT NULL,
    valor_final DECIMAL(19, 4),
    processed_at TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Create indexes for performance
CREATE INDEX idx_bulk_update_valor_final ON bulk_update_entity(valor_final) WHERE valor_final IS NULL;
CREATE INDEX idx_bulk_update_processed_at ON bulk_update_entity(processed_at);
CREATE INDEX idx_bulk_update_created_at ON bulk_update_entity(created_at);

-- Add comments for documentation
COMMENT ON TABLE bulk_update_entity IS 'Entidade principal para operações de bulk update';
COMMENT ON COLUMN bulk_update_entity.id IS 'Identificador único UUID';
COMMENT ON COLUMN bulk_update_entity.valor_inicial IS 'Valor inicial antes do processamento';
COMMENT ON COLUMN bulk_update_entity.valor_final IS 'Valor final após aplicação do multiplicador';
COMMENT ON COLUMN bulk_update_entity.processed_at IS 'Timestamp de quando o registro foi processado';
COMMENT ON COLUMN bulk_update_entity.created_at IS 'Timestamp de criação do registro';
COMMENT ON COLUMN bulk_update_entity.updated_at IS 'Timestamp da última atualização';
