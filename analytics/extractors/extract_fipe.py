import os
import time
import requests
import psycopg2
from psycopg2.extras import execute_values
from datetime import datetime
from pathlib import Path
from dotenv import load_dotenv

ANALYTICS_DIR = Path(__file__).resolve().parents[1]
PROJECT_ROOT = ANALYTICS_DIR.parent
load_dotenv(PROJECT_ROOT / ".env")
load_dotenv(ANALYTICS_DIR / ".env")

FIPE_BASE_URL = "https://parallelum.com.br/fipe/api/v1/carros"
HEADERS = {"User-Agent": "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AutoStockDW/1.0"}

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


def get_postgres_connection():
    return psycopg2.connect(
        host=required_env("PG_HOST"),
        port=required_int_env("PG_PORT"),
        user=required_env("PG_USER"),
        password=required_env("PG_PASSWORD"),
        dbname=required_env("PG_DATABASE"),
    )


def extract_fipe_reference_data():
    print("🌐 Consultando API pública da Tabela FIPE...")
    pg_conn = get_postgres_connection()
    now = datetime.utcnow()

    try:
        with pg_conn.cursor() as cursor:
            cursor.execute("CREATE SCHEMA IF NOT EXISTS bronze;")
            cursor.execute("""
                CREATE TABLE IF NOT EXISTS bronze.raw_fipe_referencia (
                    marca_nome TEXT,
                    modelo_nome TEXT,
                    ano_referencia INT,
                    valor_fipe NUMERIC(12,2),
                    codigo_fipe TEXT,
                    mes_referencia TEXT,
                    _extracted_at TIMESTAMP
                );
            """)
            cursor.execute("TRUNCATE TABLE bronze.raw_fipe_referencia;")

            # Busca os modelos e anos únicos já presentes no estoque
            cursor.execute("""
                SELECT DISTINCT m.nome AS marca, mo.nome AS modelo, v.ano_fabricacao
                FROM bronze.raw_veiculo v
                JOIN bronze.raw_modelo mo ON v.modelo_id = mo.id
                JOIN bronze.raw_marca m ON mo.marca_id = m.id;
            """)
            veiculos_estoque = cursor.fetchall()

            # Busca lista de marcas com validação de tipo e status
            try:
                resp_marcas = requests.get(f"{FIPE_BASE_URL}/marcas", headers=HEADERS, timeout=15)
                marcas_json = resp_marcas.json() if resp_marcas.status_code == 200 else []
            except Exception as e:
                print(f"⚠️ Erro ao consultar marcas da FIPE: {e}")
                marcas_json = []

            if not isinstance(marcas_json, list):
                print(f"⚠️ Resposta inesperada ao buscar marcas (não é lista): {marcas_json}")
                return 0

            marcas_fipe = {
                m["nome"].lower(): m["codigo"]
                for m in marcas_json
                if isinstance(m, dict) and "nome" in m and "codigo" in m
            }

            cache_fipe = {}
            dados_inserir = []

            for marca, modelo, ano in veiculos_estoque:
                chave_cache = (marca.lower(), modelo.lower(), int(ano))
                if chave_cache in cache_fipe:
                    dados_inserir.append(cache_fipe[chave_cache])
                    continue

                # Identifica código da marca
                cod_marca = marcas_fipe.get(marca.lower())
                if not cod_marca:
                    for nome_fipe, codigo in marcas_fipe.items():
                        if marca.lower() in nome_fipe:
                            cod_marca = codigo
                            break

                if not cod_marca:
                    print(f"  ⚠️ Marca não identificada na FIPE: {marca}")
                    continue

                try:
                    # Pequena pausa para evitar bloqueio por rate-limit da API pública
                    time.sleep(0.2)

                    resp_modelos = requests.get(
                        f"{FIPE_BASE_URL}/marcas/{cod_marca}/modelos",
                        headers=HEADERS,
                        timeout=15
                    )
                    if resp_modelos.status_code != 200:
                        continue

                    dados_modelos = resp_modelos.json()
                    modelos_fipe = dados_modelos.get("modelos", []) if isinstance(dados_modelos, dict) else []
                    candidatos = [
                        m for m in modelos_fipe 
                        if isinstance(m, dict) and modelo.lower() in m.get("nome", "").lower()
                    ]

                    fipe_encontrada = False
                    for cand in candidatos:
                        time.sleep(0.2)
                        resp_anos = requests.get(
                            f"{FIPE_BASE_URL}/marcas/{cod_marca}/modelos/{cand['codigo']}/anos",
                            headers=HEADERS,
                            timeout=15
                        )
                        if resp_anos.status_code != 200:
                            continue

                        dados_anos = resp_anos.json()
                        if not isinstance(dados_anos, list):
                            continue

                        match_ano = next(
                            (a for a in dados_anos if isinstance(a, dict) and str(ano) in a.get("nome", "")),
                            None
                        )

                        if match_ano:
                            time.sleep(0.2)
                            resp_val = requests.get(
                                f"{FIPE_BASE_URL}/marcas/{cod_marca}/modelos/{cand['codigo']}/anos/{match_ano['codigo']}",
                                headers=HEADERS,
                                timeout=15
                            )
                            if resp_val.status_code == 200:
                                item = resp_val.json()
                                if isinstance(item, dict) and "Valor" in item:
                                    valor_num = float(
                                        item["Valor"]
                                        .replace("R$", "")
                                        .replace(".", "")
                                        .replace(",", ".")
                                        .strip()
                                    )
                                    registro = (
                                        marca,
                                        modelo,
                                        int(ano),
                                        valor_num,
                                        item.get("CodigoFipe", ""),
                                        item.get("MesReferencia", ""),
                                        now
                                    )
                                    cache_fipe[chave_cache] = registro
                                    dados_inserir.append(registro)
                                    print(f"  🚗 FIPE encontrada: {marca} {modelo} ({ano}) -> R$ {valor_num:,.2f}")
                                    fipe_encontrada = True
                                    break

                    if not fipe_encontrada:
                        print(f"  ⚠️ Cotação não encontrada na FIPE para: {marca} {modelo} ({ano})")

                except Exception as erro_carro:
                    print(f"  ⚠️ Falha ao consultar {marca} {modelo} ({ano}): {erro_carro}")

            if dados_inserir:
                insert_sql = """
                    INSERT INTO bronze.raw_fipe_referencia 
                    (marca_nome, modelo_nome, ano_referencia, valor_fipe, codigo_fipe, mes_referencia, _extracted_at)
                    VALUES %s
                """
                execute_values(cursor, insert_sql, dados_inserir)
                pg_conn.commit()
                print(f"✅ {len(dados_inserir)} cotações FIPE salvas em 'bronze.raw_fipe_referencia'.")
                return len(dados_inserir)
            return 0
    finally:
        pg_conn.close()


if __name__ == "__main__":
    extract_fipe_reference_data()
