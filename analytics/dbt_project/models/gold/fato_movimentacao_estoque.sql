select
    movimento.movimentacao_id,
    movimento.veiculo_id,
    veiculo.marca_nome,
    veiculo.modelo_nome,
    movimento.status_anterior,
    movimento.status_novo,
    movimento.ocorrido_em_epoch_ms,
    movimento.ocorrido_em
from {{ ref('stg_movimentacoes_estoque') }} movimento
left join {{ ref('dim_veiculo') }} veiculo
    on movimento.veiculo_id = veiculo.veiculo_id
