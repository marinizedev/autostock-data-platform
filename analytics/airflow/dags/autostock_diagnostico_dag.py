from datetime import datetime

from airflow import DAG
from airflow.operators.bash import BashOperator
from airflow.operators.python import PythonOperator


DBT_PROJECT_DIR = "/opt/airflow/analytics/dbt_project"
DBT_PROFILES_DIR = "/opt/airflow/analytics/dbt_project"


def verificar_ambiente():
    import os
    import platform
    import sys

    print("=== Diagnóstico do ambiente AutoStock ===")
    print(f"Python: {sys.version}")
    print(f"Sistema: {platform.platform()}")
    print(f"Diretório atual: {os.getcwd()}")
    print("Variáveis sensíveis não serão exibidas.")

    arquivos_esperados = [
        f"{DBT_PROJECT_DIR}/dbt_project.yml",
        f"{DBT_PROFILES_DIR}/profiles.yml",
    ]

    for arquivo in arquivos_esperados:
        existe = os.path.exists(arquivo)
        print(f"{arquivo}: {'OK' if existe else 'AUSENTE'}")

        if not existe:
            raise FileNotFoundError(
                f"Arquivo obrigatório não encontrado: {arquivo}"
            )

    print("Ambiente Python e arquivos do dbt validados.")


with DAG(
    dag_id="autostock_diagnostico",
    description="Validação inicial do ambiente Airflow, Python e dbt do AutoStock",
    start_date=datetime(2026, 1, 1),
    schedule=None,
    catchup=False,
    max_active_runs=1,
    tags=["autostock", "diagnostico", "fase-8"],
) as dag:

    verificar_python_e_arquivos = PythonOperator(
        task_id="verificar_python_e_arquivos",
        python_callable=verificar_ambiente,
    )

    verificar_dbt_e_postgres = BashOperator(
        task_id="verificar_dbt_e_postgres",
        bash_command=f"""
            set -e

            echo "=== Versão do dbt ==="
            dbt --version

            echo "=== Diagnóstico de conexão do dbt ==="
            dbt debug \
              --project-dir "{DBT_PROJECT_DIR}" \
              --profiles-dir "{DBT_PROFILES_DIR}"

            echo "=== Diagnóstico concluído com sucesso ==="
        """,
    )

    verificar_python_e_arquivos >> verificar_dbt_e_postgres