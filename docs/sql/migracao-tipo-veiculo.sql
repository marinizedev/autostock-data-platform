-- Migração não destrutiva para bancos criados antes do atributo tipo.
-- Pode ser executada novamente: preserva valores válidos já existentes.
USE gestao_estoque_veiculos;

DROP PROCEDURE IF EXISTS migrar_tipo_veiculo;
DELIMITER //
CREATE PROCEDURE migrar_tipo_veiculo()
BEGIN
    DECLARE tipos_invalidos INT DEFAULT 0;

    IF NOT EXISTS (
        SELECT 1
        FROM information_schema.columns
        WHERE table_schema = DATABASE()
          AND table_name = 'veiculo'
          AND column_name = 'tipo'
    ) THEN
        ALTER TABLE veiculo ADD COLUMN tipo VARCHAR(20) NULL AFTER modelo_id;
    END IF;

    UPDATE veiculo v
    JOIN modelo m ON m.id = v.modelo_id
    SET v.tipo = CASE REPLACE(UPPER(TRIM(m.nome)), '-', '')
        WHEN 'COROLLA' THEN 'SEDA'
        WHEN 'CIVIC' THEN 'SEDA'
        WHEN 'YARIS' THEN 'HATCH'
        WHEN 'HB20' THEN 'HATCH'
        WHEN 'ONIX' THEN 'HATCH'
        WHEN 'GOL' THEN 'HATCH'
        WHEN 'HRV' THEN 'SUV'
        WHEN 'CRETA' THEN 'SUV'
        WHEN 'TRACKER' THEN 'SUV'
        WHEN 'TCROSS' THEN 'SUV'
        ELSE v.tipo
    END
    WHERE v.tipo IS NULL OR TRIM(v.tipo) = '';

    SELECT COUNT(*) INTO tipos_invalidos
    FROM veiculo
    WHERE tipo IS NULL
       OR tipo NOT IN ('HATCH', 'SEDA', 'SUV', 'PICAPE', 'COUPE', 'MOTO');

    IF tipos_invalidos > 0 THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'Existem veículos sem tipo mapeado. Revise o modelo antes de concluir a migração.';
    END IF;

    ALTER TABLE veiculo MODIFY COLUMN tipo VARCHAR(20) NOT NULL;
END//
DELIMITER ;

CALL migrar_tipo_veiculo();
DROP PROCEDURE migrar_tipo_veiculo;

-- Conferência final: devem aparecer zero registros com tipo ausente ou inválido.
SELECT COUNT(*) AS tipos_pendentes
FROM veiculo
WHERE tipo IS NULL
   OR tipo NOT IN ('HATCH', 'SEDA', 'SUV', 'PICAPE', 'COUPE', 'MOTO');
