with source as (
    select * from {{ source('bronze', 'raw_movimentacao_estoque') }}
)

select
    cast(id as bigint) as movimentacao_id,
    cast(veiculo_id as bigint) as veiculo_id,
    nullif(upper(trim(status_anterior)), '') as status_anterior,
    upper(trim(status_novo)) as status_novo,
    cast(ocorrido_em_epoch_ms as bigint) as ocorrido_em_epoch_ms,
    to_timestamp(cast(ocorrido_em_epoch_ms as numeric) / 1000.0) as ocorrido_em,
    cast(_extracted_at as timestamp) as extraido_em
from source
