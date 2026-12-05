-- Linha de base do schema OLTP atual para instalações novas.
-- Bancos existentes sem histórico Flyway são marcados na versão 1;
-- esta migração não é reaplicada nesses bancos.

CREATE TABLE IF NOT EXISTS marca (
    id BIGINT NOT NULL AUTO_INCREMENT,
    nome VARCHAR(100) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uq_marca_nome UNIQUE (nome)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS modelo (
    id BIGINT NOT NULL AUTO_INCREMENT,
    nome VARCHAR(100) NOT NULL,
    marca_id BIGINT NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uq_modelo_marca UNIQUE (marca_id, nome),
    CONSTRAINT fk_modelo_marca FOREIGN KEY (marca_id)
        REFERENCES marca (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS veiculo (
    id BIGINT NOT NULL AUTO_INCREMENT,
    modelo_id BIGINT NOT NULL,
    tipo VARCHAR(20) NOT NULL,
    ano_fabricacao INT NOT NULL,
    cor VARCHAR(50) NOT NULL,
    preco DECIMAL(12, 2) NOT NULL,
    quilometragem INT NOT NULL,
    status VARCHAR(20) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_veiculo_modelo FOREIGN KEY (modelo_id)
        REFERENCES modelo (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
