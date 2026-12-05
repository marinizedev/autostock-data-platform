with source as (
    select * from {{ source('bronze', 'raw_veiculo') }}
)

select
    cast(id as bigint) as veiculo_id,
    cast(modelo_id as bigint) as modelo_id,
    upper(trim(tipo)) as tipo_veiculo,
    cast(ano_fabricacao as integer) as ano_fabricacao,
    initcap(trim(cor)) as cor,
    cast(preco as numeric(12,2)) as preco_anunciado,
    cast(quilometragem as integer) as quilometragem,
    upper(trim(status)) as status_veiculo,
    cast(data_entrada_estoque as date) as data_entrada_estoque,
    cast(entrada_data_estimada as boolean) as entrada_data_estimada,
    cast(_extracted_at as timestamp) as extraido_em
from source