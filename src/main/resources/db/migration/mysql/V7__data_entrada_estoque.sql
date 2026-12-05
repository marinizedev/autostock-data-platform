ALTER TABLE veiculo
    ADD COLUMN data_entrada_estoque DATE NULL AFTER status,
    ADD COLUMN entrada_data_estimada BOOLEAN NOT NULL DEFAULT TRUE AFTER data_entrada_estoque;

UPDATE veiculo v
LEFT JOIN (
    SELECT
        veiculo_id,
        MIN(ocorrido_em_epoch_ms) AS primeira_movimentacao
    FROM movimentacao_estoque
    GROUP BY veiculo_id
) m ON m.veiculo_id = v.id
SET
    v.data_entrada_estoque = COALESCE(
        DATE(FROM_UNIXTIME(m.primeira_movimentacao / 1000)),
        CURRENT_DATE
    ),
    v.entrada_data_estimada = TRUE
WHERE v.data_entrada_estoque IS NULL;

ALTER TABLE veiculo
    MODIFY COLUMN data_entrada_estoque DATE NOT NULL;