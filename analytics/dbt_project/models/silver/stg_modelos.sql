with source as (
    select * from {{ source('bronze', 'raw_modelo') }}
)

select
    cast(id as bigint) as modelo_id,
    cast(marca_id as bigint) as marca_id,
    initcap(trim(nome)) as modelo_nome,
    cast(_extracted_at as timestamp) as extraido_em
from source
