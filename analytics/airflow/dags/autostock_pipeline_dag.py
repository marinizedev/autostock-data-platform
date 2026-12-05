from datetime import datetime, timedelta

from airflow import DAG
from airflow.operators.bash import BashOperator


AIRFLOW_HOME = "/opt/airflow"


with DAG(
    dag_id="autostock_pipeline",
    description=(
        "Executa a pipeline analítica do AutoStock usando o orquestrador existente"
    ),
    start_date=datetime(2026, 1, 1),
    schedule=None,
    catchup=False,
    max_active_runs=1,
    dagrun_timeout=timedelta(hours=2),
    tags=["autostock", "oltp", "olap", "medallion", "dbt"],
) as dag:

    executar_pipeline_completa = BashOperator(
        task_id="executar_pipeline_completa",
        bash_command=f"""
            set -euo pipefail

            echo "=== AutoStock — início da pipeline ==="
            echo "Data UTC: $(date -u '+%Y-%m-%dT%H:%M:%SZ')"

            cd "{AIRFLOW_HOME}"
            export PYTHONPATH="{AIRFLOW_HOME}:$PYTHONPATH"

            python -u analytics/run_pipeline.py

            echo "=== AutoStock — pipeline concluída ==="
        """,
    )