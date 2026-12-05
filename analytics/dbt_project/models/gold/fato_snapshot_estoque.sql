{{ config(
    materialized='incremental',
    unique_key=['data_snapshot', 'veiculo_id'],
    on_schema_change='sync_all_columns'
) }}

with estoque_atual as (
    select
        current_date as data_snapshot,
        f.veiculo_id,
        f.marca_nome,
        f.modelo_nome,
        d.tipo_veiculo,
        d.ano_fabricacao,
        d.cor,
        d.quilometragem,
        d.data_entrada_estoque,
        d.entrada_data_estimada,
        f.status_veiculo,
        f.preco_anunciado,
        f.preco_fipe,
        f.diferenca_fipe,
        f.percentual_fipe,
        f.classificacao_mercado
    from {{ ref('fato_estoque_fipe') }} f
    join {{ ref('dim_veiculo') }} d
        on f.veiculo_id = d.veiculo_id
)

select *
from estoque_atual