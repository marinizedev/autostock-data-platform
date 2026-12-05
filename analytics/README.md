# AutoStock Analytics

## Fluxo de dados

`MySQL OLTP → PostgreSQL Bronze → dbt Silver → dbt Gold → Streamlit`

- **Bronze** recebe snapshots de marcas, modelos, veículos, vendas e movimentações de estoque.
- **FIPE** é consultada para os pares marca, modelo e ano existentes no estoque e guardada em `bronze.raw_fipe_referencia`.
- **Silver** normaliza tipos, datas, valores, status e timestamps.
- **Gold** publica `dim_veiculo`, `fato_estoque_fipe`, `fato_vendas` e `fato_movimentacao_estoque` no schema `public_gold`.
- **Auditoria da pipeline** registra as execuções em `audit.pipeline_execution_log`.

A extração de vendas não copia nome do cliente nem observações livres. A extração do histórico não copia motivo nem ator. Usuários, hashes de senha e JSON de auditoria operacional não entram no DW.

## Contratos Gold

- `dim_veiculo` representa o estado cadastral atual do veículo.
- `fato_estoque_fipe` representa a fotografia atual do estoque e sua comparação com a referência FIPE.
- `fato_vendas` representa cada venda registrada no OLTP, incluindo vendedor responsável, mas sem nome do cliente ou observações livres.
- `fato_movimentacao_estoque` representa cada mudança de situação e preserva o histórico mesmo quando o veículo deixa de existir no cadastro operacional.

Os modelos Gold são contratos consumidos pelo dashboard. Alterações de coluna devem ser feitas de forma aditiva ou acompanhadas de atualização do dashboard e dos testes dbt na mesma entrega.

## Atualizar o Data Warehouse

Com MySQL e PostgreSQL do Docker ativos, execute na raiz do projeto:

```powershell
.\.venv\Scripts\python.exe analytics\run_pipeline.py
```

O orquestrador atualiza Bronze, coleta a referência FIPE, executa `dbt run` e `dbt test`, e registra o resultado. A extração Bronze é um **snapshot completo**: cada execução reflete o estado atual das tabelas de origem. O histórico de alterações permanece disponível pela tabela operacional `movimentacao_estoque`.

## Abrir o painel

```powershell
.\.venv\Scripts\python.exe -m streamlit run analytics\app_dashboard.py
```

O painel usa as variáveis `PG_HOST`, `PG_PORT`, `PG_DATABASE`, `PG_USER` e `PG_PASSWORD` do `.env` do projeto ou de `analytics/.env`.
