with veiculos as (
    select * from {{ ref('stg_veiculos') }}
),
modelos as (
    select * from {{ ref('stg_modelos') }}
),
marcas as (
    select * from {{ ref('stg_marcas') }}
),
fipe as (
    select * from {{ ref('stg_fipe') }}
)

select
    v.veiculo_id,
    m.marca_nome,
    mo.modelo_nome,
    v.tipo_veiculo,
    v.ano_fabricacao,
    v.preco_anunciado,
    f.preco_fipe,
    v.preco_anunciado - f.preco_fipe as diferenca_fipe,
    round(
        cast((v.preco_anunciado / nullif(f.preco_fipe, 0)) * 100 as numeric), 
        2
    ) as percentual_fipe,
    case
        when f.preco_fipe is null then 'Sem Cotação FIPE'
        when (v.preco_anunciado - f.preco_fipe) < -3000 then 'Abaixo da FIPE (Oportunidade)'
        when (v.preco_anunciado - f.preco_fipe) > 3000 then 'Acima da FIPE (Margem Alta)'
        else 'Na Média da FIPE'
    end as classificacao_mercado,
    v.status_veiculo,
    v.data_entrada_estoque,
    v.entrada_data_estimada,
    f.codigo_fipe,
    f.mes_referencia
from veiculos v
join modelos mo on v.modelo_id = mo.modelo_id
join marcas m on mo.marca_id = m.marca_id
left join fipe f on m.marca_nome = f.marca_nome 
                and mo.modelo_nome = f.modelo_nome 
                and v.ano_fabricacao = f.ano_referencia
