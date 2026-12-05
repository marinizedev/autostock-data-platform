from __future__ import annotations

import os
from datetime import datetime
from pathlib import Path
from typing import Optional

import psycopg2
from dotenv import load_dotenv


ANALYTICS_DIR = Path(__file__).resolve().parents[1]
PROJECT_ROOT = ANALYTICS_DIR.parent

# Mantém o modo manual compatível com a configuração atual.
# Futuramente, em Docker/Airflow, as mesmas variáveis poderão vir
# diretamente do ambiente do container.
load_dotenv(PROJECT_ROOT / ".env")
load_dotenv(ANALYTICS_DIR / ".env")


CREATE_AUDIT_TABLE_SQL = """
CREATE SCHEMA IF NOT EXISTS audit;

CREATE TABLE IF NOT EXISTS audit.pipeline_execution_log (
    execution_id SERIAL PRIMARY KEY,
    pipeline_name VARCHAR(100) NOT NULL,
    started_at TIMESTAMP NOT NULL,
    finished_at TIMESTAMP,
    status VARCHAR(20) NOT NULL,
    duration_seconds NUMERIC(10, 2),
    mysql_extracted_count INT,
    fipe_enriched_count INT,
    dbt_run_status VARCHAR(20),
    dbt_test_status VARCHAR(20),
    error_message TEXT
);
"""


UPDATE_EXECUTION_SQL = """
UPDATE audit.pipeline_execution_log
SET finished_at = %s,
    status = %s,
    duration_seconds = %s,
    mysql_extracted_count = %s,
    fipe_enriched_count = %s,
    dbt_run_status = %s,
    dbt_test_status = %s,
    error_message = %s
WHERE execution_id = %s;
"""

def required_env(name: str) -> str:
    value = os.getenv(name)

    if value is None or not value.strip():
        raise RuntimeError(
            f"A variável obrigatória {name} não foi configurada."
        )

    return value


def required_int_env(name: str) -> int:
    value = required_env(name)

    try:
        return int(value)
    except ValueError as erro:
        raise RuntimeError(
            f"A variável {name} precisa conter um número inteiro válido."
        ) from erro


def get_dw_connection():
    """Abre uma conexão com o PostgreSQL analítico do AutoStock."""
    return psycopg2.connect(
        host=required_env("PG_HOST"),
        port=required_int_env("PG_PORT"),
        user=required_env("PG_USER"),
        password=required_env("PG_PASSWORD"),
        dbname=required_env("PG_DATABASE"),
    )


def setup_audit_table() -> None:
    """Garante que o schema e a tabela de auditoria existam."""
    with get_dw_connection() as conn:
        with conn.cursor() as cursor:
            cursor.execute(CREATE_AUDIT_TABLE_SQL)
        conn.commit()


def log_execution_start(pipeline_name: str) -> int:
    """Registra o início de uma execução e retorna seu identificador."""
    with get_dw_connection() as conn:
        with conn.cursor() as cursor:
            cursor.execute(
                """
                INSERT INTO audit.pipeline_execution_log
                    (pipeline_name, started_at, status)
                VALUES (%s, %s, 'RUNNING')
                RETURNING execution_id;
                """,
                (pipeline_name, datetime.now()),
            )
            execution_id = cursor.fetchone()[0]
        conn.commit()

    return execution_id


def log_execution_finish(
    execution_id: int,
    status: str,
    duration: float,
    mysql_count: int,
    fipe_count: int,
    dbt_run: str,
    dbt_test: str,
    error_msg: Optional[str] = None,
) -> None:
    """Atualiza a execução com o resultado final da pipeline."""
    with get_dw_connection() as conn:
        with conn.cursor() as cursor:
            cursor.execute(
                UPDATE_EXECUTION_SQL,
                (
                    datetime.now(),
                    status,
                    round(duration, 2),
                    mysql_count,
                    fipe_count,
                    dbt_run,
                    dbt_test,
                    error_msg,
                    execution_id,
                ),
            )
        conn.commit()