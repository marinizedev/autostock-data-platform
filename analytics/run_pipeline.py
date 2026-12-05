import os
import sys
import time
from datetime import datetime
from pathlib import Path

from dotenv import load_dotenv


# Define caminhos absolutos para evitar dependência do diretório atual.
ANALYTICS_DIR = Path(__file__).resolve().parent
PROJECT_ROOT = ANALYTICS_DIR.parent


# Garante que a raiz do projeto esteja disponível para os imports
# mesmo quando o script for executado a partir de outro diretório.
if str(PROJECT_ROOT) not in sys.path:
    sys.path.insert(0, str(PROJECT_ROOT))

if str(ANALYTICS_DIR) not in sys.path:
    sys.path.insert(0, str(ANALYTICS_DIR))


# Carrega as configurações antes de executar a pipeline.
load_dotenv(PROJECT_ROOT / ".env")
load_dotenv(ANALYTICS_DIR / ".env")


# Imports internos do projeto devem vir depois da preparação do caminho.
from analytics.extractors.extract_mysql import run_mysql_extraction
from analytics.extractors.extract_fipe import extract_fipe_reference_data
from analytics.pipeline.dbt_runner import run_dbt_command
from analytics.pipeline.pipeline_log import (
    log_execution_finish,
    log_execution_start,
    setup_audit_table,
)


def main():
    print("=" * 65)
    print("🚀 INICIANDO ORQUESTRADOR DE DADOS - AUTOSTOCK DW")
    print(f"⏰ Horário de início: {datetime.now().strftime('%Y-%m-%d %H:%M:%S')}")
    print("=" * 65)

    start_total = time.time()
    setup_audit_table()
    exec_id = log_execution_start("autostock_daily_pipeline")

    mysql_count = 0
    fipe_count = 0
    dbt_run_ok = False
    dbt_test_ok = False

    try:
        # 1. Extração MySQL -> Bronze
        print("\n[Etapa 1/4] Extraindo dados do MySQL (OLTP) para Bronze...")
        t0 = time.time()
        mysql_count = run_mysql_extraction()
        print(f"✅ Etapa 1 finalizada em {time.time() - t0:.2f}s")

        # 2. Enriquecimento FIPE -> Bronze
        print("\n[Etapa 2/4] Enriquecendo estoque com a API da Tabela FIPE...")
        t0 = time.time()
        fipe_count = extract_fipe_reference_data()
        print(f"✅ Etapa 2 finalizada em {time.time() - t0:.2f}s")

        # 3. Transformação dbt (Silver + Gold)
        print("\n[Etapa 3/4] Executando modelos dbt (Silver & Gold)...")
        t0 = time.time()
        dbt_run_ok = run_dbt_command(["run"])
        if not dbt_run_ok:
            raise RuntimeError("Falha na execução do 'dbt run'!")
        print(f"✅ Etapa 3 finalizada em {time.time() - t0:.2f}s")

        # 4. Testes de Qualidade dbt
        print("\n[Etapa 4/4] Executando testes de qualidade de dados do dbt...")
        t0 = time.time()
        dbt_test_ok = run_dbt_command(["test"])
        if not dbt_test_ok:
            raise RuntimeError("Falha nos testes de dados do 'dbt test'!")
        print(f"✅ Etapa 4 finalizada em {time.time() - t0:.2f}s")

        # Sucesso
        total_duration = time.time() - start_total
        log_execution_finish(
            execution_id=exec_id,
            status="SUCCESS",
            duration=total_duration,
            mysql_count=mysql_count or 0,
            fipe_count=fipe_count or 0,
            dbt_run="SUCCESS",
            dbt_test="SUCCESS"
        )

        print("\n" + "=" * 65)
        print(f"✨ PIPELINE EXECUTADA COM SUCESSO EM {total_duration:.2f}s! (Log de Auditoria #{exec_id})")
        print("=" * 65)

    except Exception as e:
        total_duration = time.time() - start_total
        print(f"\n❌ ERRO NA PIPELINE: {e}")
        log_execution_finish(
            execution_id=exec_id,
            status="FAILED",
            duration=total_duration,
            mysql_count=mysql_count or 0,
            fipe_count=fipe_count or 0,
            dbt_run="SUCCESS" if dbt_run_ok else "FAILED",
            dbt_test="SUCCESS" if dbt_test_ok else "FAILED",
            error_msg=str(e)
        )
        sys.exit(1)


if __name__ == "__main__":
    main()
