with veiculos as (
    select * from {{ ref('dim_veiculo') }}
),
precos as (
    select
        veiculo_id,
        preco_anunciado
    from {{ ref('fato_estoque_fipe') }}
),
vendas as (
    select
        veiculo_id,
        data_venda,
        valor_final,
        vendedor
    from {{ ref('fato_vendas') }}
),
movimentacoes as (
    select
        veiculo_id,
        min(ocorrido_em) filter (where status_novo = 'DISPONIVEL')
            as primeira_disponibilidade_registrada,
        max(ocorrido_em) filter (where status_novo = 'VENDIDO')
            as momento_venda_historico
    from {{ ref('fato_movimentacao_estoque') }}
    group by veiculo_id
)

select
    v.veiculo_id,
    v.marca_nome,
    v.modelo_nome,
    v.tipo_veiculo,
    v.ano_fabricacao,
    v.cor,
    v.quilometragem,
    v.status_veiculo,
    v.data_entrada_estoque,
    v.entrada_data_estimada,
    current_date - v.data_entrada_estoque as idade_estoque_dias,
    venda.data_venda,
    venda.valor_final,
    venda.vendedor,
    p.preco_anunciado,
    case
        when venda.data_venda is not null
            then venda.data_venda - v.data_entrada_estoque
        when v.status_veiculo = 'DISPONIVEL'
            then current_date - v.data_entrada_estoque
        else null
    end as dias_ate_saida_ou_hoje,
    mov.primeira_disponibilidade_registrada,
    mov.momento_venda_historico
from veiculos v
left join precos p
    on p.veiculo_id = v.veiculo_id
left join vendas venda
    on venda.veiculo_id = v.veiculo_id
left join movimentacoes mov
    on mov.veiculo_id = v.veiculo_id