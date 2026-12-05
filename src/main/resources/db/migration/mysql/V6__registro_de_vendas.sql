CREATE TABLE venda (
    id BIGINT NOT NULL AUTO_INCREMENT,
    veiculo_id BIGINT NOT NULL,
    cliente_nome VARCHAR(120) NOT NULL,
    valor_final DECIMAL(12, 2) NOT NULL,
    data_venda DATE NOT NULL,
    forma_pagamento VARCHAR(30) NOT NULL,
    vendedor VARCHAR(80) NOT NULL,
    observacao VARCHAR(500) NULL,
    registrado_em_epoch_ms BIGINT NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uq_venda_veiculo UNIQUE (veiculo_id),
    CONSTRAINT fk_venda_veiculo FOREIGN KEY (veiculo_id)
        REFERENCES veiculo (id) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
