with veiculos as (
    select * from {{ ref('stg_veiculos') }}
),
modelos as (
    select * from {{ ref('stg_modelos') }}
),
marcas as (
    select * from {{ ref('stg_marcas') }}
)

select
    v.veiculo_id,
    m.marca_nome,
    mo.modelo_nome,
    v.tipo_veiculo,
    v.ano_fabricacao,
    v.cor,
    v.quilometragem,
    case
        when v.quilometragem < 20000 then '0 - 20k km (Baixa KM)'
        when v.quilometragem between 20000 and 50000 then '20k - 50k km (Média KM)'
        else '50k+ km (Alta KM)'
    end as faixa_quilometragem,
    v.status_veiculo,
    v.data_entrada_estoque,
    v.entrada_data_estimada
from veiculos v
join modelos mo on v.modelo_id = mo.modelo_id
join marcas m on mo.marca_id = m.marca_id
