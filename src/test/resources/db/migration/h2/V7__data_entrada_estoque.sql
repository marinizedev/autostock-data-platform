ALTER TABLE veiculo
    ADD COLUMN data_entrada_estoque DATE;

ALTER TABLE veiculo
    ADD COLUMN entrada_data_estimada BOOLEAN NOT NULL DEFAULT TRUE;

UPDATE veiculo
SET data_entrada_estoque = CURRENT_DATE
WHERE data_entrada_estoque IS NULL;

ALTER TABLE veiculo
    ALTER COLUMN data_entrada_estoque SET NOT NULL;