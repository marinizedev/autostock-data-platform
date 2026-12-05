import os
from datetime import datetime, timezone
from pathlib import Path

import pymysql
import psycopg2
from dotenv import load_dotenv
from psycopg2.extras import execute_values


ANALYTICS_DIR = Path(__file__).resolve().parents[1]
PROJECT_ROOT = ANALYTICS_DIR.parent
load_dotenv(PROJECT_ROOT / ".env")
load_dotenv(ANALYTICS_DIR / ".env")

# Projeções explícitas para controlar o que atravessa do OLTP para o DW.
# Dados pessoais de cliente, observações livres, usuários e auditoria detalhada
# ficam fora da camada analítica.
TABLE_COLUMNS = {
    "marca": ("id", "nome"),
    "modelo": ("id", "nome", "marca_id"),
    "veiculo": (
        "id", "modelo_id", "tipo", "ano_fabricacao", "cor", "preco",
        "quilometragem", "status", "data_entrada_estoque",
        "entrada_data_estimada",
    ),
    "venda": (
        "id", "veiculo_id", "valor_final", "data_venda", "forma_pagamento",
        "vendedor", "registrado_em_epoch_ms",
    ),
    "movimentacao_estoque": (
        "id", "veiculo_id", "status_anterior", "status_novo",
        "ocorrido_em_epoch_ms",
    ),
}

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

def get_mysql_connection():
    return pymysql.connect(
        host=required_env("MYSQL_HOST"),
        port=required_int_env("MYSQL_PORT"),
        user=required_env("MYSQL_USER"),
        password=required_env("MYSQL_PASSWORD"),
        database=required_env("MYSQL_DATABASE"),
        cursorclass=pymysql.cursors.DictCursor,
    )


def get_postgres_connection():
    return psycopg2.connect(
        host=required_env("PG_HOST"),
        port=required_int_env("PG_PORT"),
        user=required_env("PG_USER"),
        password=required_env("PG_PASSWORD"),
        dbname=required_env("PG_DATABASE"),
    )


def extract_and_load_table(table_name, cursor_mysql, cursor_pg):
    columns = TABLE_COLUMNS[table_name]
    column_sql = ", ".join(columns)
    print(f"📦 Extraindo '{table_name}' do MySQL...")
    cursor_mysql.execute(f"SELECT {column_sql} FROM {table_name}")
    rows = cursor_mysql.fetchall()

    cursor_pg.execute("CREATE SCHEMA IF NOT EXISTS bronze;")
    raw_table = f"raw_{table_name}"
    column_definitions = ", ".join(f"{column} TEXT" for column in columns)
    cursor_pg.execute(f"""
        CREATE TABLE IF NOT EXISTS bronze.{raw_table} (
            {column_definitions},
            _extracted_at TIMESTAMP
        );
    """)

    # Alinha o esquema das tabelas Bronze existentes de forma idempotente.
    for column in columns:
        cursor_pg.execute(
            f"ALTER TABLE bronze.{raw_table} "
            f"ADD COLUMN IF NOT EXISTS {column} TEXT;"
        )
    cursor_pg.execute(
        f"ALTER TABLE bronze.{raw_table} "
        "ADD COLUMN IF NOT EXISTS _extracted_at TIMESTAMP;"
    )

    # É uma extração snapshot: até tabelas vazias precisam limpar linhas antigas.
    cursor_pg.execute(f"TRUNCATE TABLE bronze.{raw_table};")
    if not rows:
        print(f"⚠️ Nenhum registro encontrado em '{table_name}'. Bronze sincronizada vazia.")
        return 0

    extracted_at = datetime.now(timezone.utc).replace(tzinfo=None)
    target_columns = list(columns) + ["_extracted_at"]
    data = [
        [str(row[column]) if row[column] is not None else None for column in columns]
        + [extracted_at]
        for row in rows
    ]
    target_sql = ", ".join(target_columns)
    execute_values(
        cursor_pg,
        f"INSERT INTO bronze.{raw_table} ({target_sql}) VALUES %s",
        data,
    )
    print(f"✅ {len(data)} registros carregados em bronze.{raw_table}.")
    return len(data)


def run_mysql_extraction():
    mysql_conn = get_mysql_connection()
    pg_conn = None
    total_rows = 0

    try:
        pg_conn = get_postgres_connection()
        with mysql_conn.cursor() as mysql_cursor, pg_conn.cursor() as pg_cursor:
            for table in TABLE_COLUMNS:
                total_rows += extract_and_load_table(table, mysql_cursor, pg_cursor)
            pg_conn.commit()
    except Exception:
        if pg_conn is not None:
            pg_conn.rollback()
        raise
    finally:
        mysql_conn.close()
        if pg_conn is not None:
            pg_conn.close()

    return total_rows


if __name__ == "__main__":
    run_mysql_extraction()
