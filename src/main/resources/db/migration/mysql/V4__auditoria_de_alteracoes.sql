-- Trilha append-only das alterações feitas pelos serviços da aplicação.

CREATE TABLE auditoria_evento (
    id BIGINT NOT NULL AUTO_INCREMENT,
    entidade VARCHAR(20) NOT NULL,
    registro_id BIGINT NOT NULL,
    acao VARCHAR(20) NOT NULL,
    ator VARCHAR(80) NOT NULL,
    antes_json VARCHAR(4000) NULL,
    depois_json VARCHAR(4000) NULL,
    ocorrido_em_epoch_ms BIGINT NOT NULL,
    PRIMARY KEY (id),
    KEY ix_auditoria_registro (entidade, registro_id),
    KEY ix_auditoria_data (ocorrido_em_epoch_ms)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
