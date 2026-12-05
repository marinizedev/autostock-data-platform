ALTER TABLE modelo DROP CONSTRAINT fk_modelo_marca;

ALTER TABLE modelo
    ADD CONSTRAINT fk_modelo_marca
    FOREIGN KEY (marca_id) REFERENCES marca (id) ON DELETE RESTRICT;
