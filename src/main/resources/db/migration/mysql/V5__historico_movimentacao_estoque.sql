-- Preserva a sequência de mudanças de situação mesmo quando um cadastro é removido.

CREATE TABLE movimentacao_estoque (
    id BIGINT NOT NULL AUTO_INCREMENT,
    veiculo_id BIGINT NOT NULL,
    status_anterior VARCHAR(20) NULL,
    status_novo VARCHAR(20) NOT NULL,
    motivo VARCHAR(250) NOT NULL,
    ator VARCHAR(80) NOT NULL,
    ocorrido_em_epoch_ms BIGINT NOT NULL,
    PRIMARY KEY (id),
    KEY ix_movimentacao_veiculo_data (veiculo_id, ocorrido_em_epoch_ms)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Registra o estado existente no momento da implantação, sem inventar eventos passados.
INSERT INTO movimentacao_estoque
    (veiculo_id, status_anterior, status_novo, motivo, ator, ocorrido_em_epoch_ms)
SELECT id, NULL, status, 'Situação inicial registrada na implantação do histórico', 'flyway',
       CAST(UNIX_TIMESTAMP(CURRENT_TIMESTAMP(3)) * 1000 AS UNSIGNED)
FROM veiculo;
