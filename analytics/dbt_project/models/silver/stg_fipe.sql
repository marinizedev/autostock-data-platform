with source as (
    select * from {{ source('bronze', 'raw_fipe_referencia') }}
)

select
    initcap(trim(marca_nome)) as marca_nome,
    initcap(trim(modelo_nome)) as modelo_nome,
    cast(ano_referencia as integer) as ano_referencia,
    cast(valor_fipe as numeric(12,2)) as preco_fipe,
    trim(codigo_fipe) as codigo_fipe,
    trim(mes_referencia) as mes_referencia,
    cast(_extracted_at as timestamp) as extraido_em
from source
