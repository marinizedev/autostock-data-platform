from __future__ import annotations

import os
import shutil
import subprocess
import sys
from pathlib import Path

from dotenv import load_dotenv


ANALYTICS_DIR = Path(__file__).resolve().parents[1]
PROJECT_ROOT = ANALYTICS_DIR.parent

load_dotenv(PROJECT_ROOT / ".env")
load_dotenv(ANALYTICS_DIR / ".env")


def _resolve_path(value: str | None, default: Path) -> Path:
    """Resolve um caminho configurado ou usa o padrão do projeto."""
    if not value:
        return default

    configured = Path(value)
    if configured.is_absolute():
        return configured

    return PROJECT_ROOT / configured


def get_dbt_project_dir() -> Path:
    """Retorna o diretório do projeto dbt."""
    return _resolve_path(
        os.getenv("DBT_PROJECT_DIR"),
        ANALYTICS_DIR / "dbt_project",
    )


def get_dbt_profiles_dir(project_dir: Path) -> Path:
    """Retorna o diretório que contém o profiles.yml."""
    return _resolve_path(
        os.getenv("DBT_PROFILES_DIR"),
        project_dir,
    )


def get_dbt_executable() -> str:
    """Localiza o executável dbt no ambiente atual."""
    configured = os.getenv("DBT_EXECUTABLE")
    if configured:
        return configured

    executable_name = "dbt.exe" if os.name == "nt" else "dbt"
    venv_dbt = Path(sys.executable).resolve().parent / executable_name

    if venv_dbt.exists():
        return str(venv_dbt)

    system_dbt = shutil.which("dbt")
    if system_dbt:
        return system_dbt

    raise FileNotFoundError(
        "dbt não foi encontrado. Instale as dependências ou configure DBT_EXECUTABLE."
    )


def run_dbt_command(command: list[str]) -> bool:
    """Executa um comando dbt e retorna True quando ele termina com sucesso."""
    project_dir = get_dbt_project_dir()
    profiles_dir = get_dbt_profiles_dir(project_dir)
    dbt_executable = get_dbt_executable()

    if not project_dir.is_dir():
        raise FileNotFoundError(
            f"Diretório do projeto dbt não encontrado: {project_dir}"
        )

    if not profiles_dir.is_dir():
        raise FileNotFoundError(
            f"Diretório de profiles do dbt não encontrado: {profiles_dir}"
        )

    full_command = [
        dbt_executable,
        *command,
        "--project-dir",
        str(project_dir),
        "--profiles-dir",
        str(profiles_dir),
    ]

    print(
        f"\n⚙️  Executando: {' '.join(full_command)}"
        f"\n    Projeto dbt: {project_dir}"
        f"\n    Profiles: {profiles_dir}"
    )

    result = subprocess.run(
        full_command,
        cwd=project_dir,
        check=False,
    )

    return result.returncode == 0