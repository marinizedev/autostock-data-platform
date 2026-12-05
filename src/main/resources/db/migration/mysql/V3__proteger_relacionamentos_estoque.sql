-- Impede que a remoção de uma marca apague seus modelos em cascata.
-- Registros existentes são preservados; exclusões relacionadas passam a ser bloqueadas.

ALTER TABLE modelo DROP FOREIGN KEY fk_modelo_marca;

ALTER TABLE modelo
    ADD CONSTRAINT fk_modelo_marca
    FOREIGN KEY (marca_id) REFERENCES marca (id) ON DELETE RESTRICT;
