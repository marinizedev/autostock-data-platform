with source as (
    select * from {{ source('bronze', 'raw_venda') }}
),
normalizado as (
    select
        cast(id as bigint) as venda_id,
        cast(veiculo_id as bigint) as veiculo_id,
        cast(valor_final as numeric(12, 2)) as valor_final,
        cast(data_venda as date) as data_venda,
        upper(trim(forma_pagamento)) as forma_pagamento,
        nullif(trim(vendedor), '') as vendedor,
        cast(registrado_em_epoch_ms as bigint) as registrado_em_epoch_ms,
        cast(_extracted_at as timestamp) as extraido_em
    from source
)

select
    venda_id,
    veiculo_id,
    valor_final,
    data_venda,
    forma_pagamento,
    vendedor,
    registrado_em_epoch_ms,
    to_timestamp(registrado_em_epoch_ms / 1000.0) as registrado_em,
    extraido_em
from normalizado