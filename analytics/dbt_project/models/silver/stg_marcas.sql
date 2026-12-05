with source as (
    select * from {{ source('bronze', 'raw_marca') }}
)

select
    cast(id as bigint) as marca_id,
    initcap(trim(nome)) as marca_nome,
    cast(_extracted_at as timestamp) as extraido_em
from source
