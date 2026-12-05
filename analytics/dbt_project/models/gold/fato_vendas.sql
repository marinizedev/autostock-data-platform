with vendas as (
    select * from {{ ref('stg_vendas') }}
),
veiculos as (
    select * from {{ ref('stg_veiculos') }}
),
modelos as (
    select * from {{ ref('stg_modelos') }}
),
marcas as (
    select * from {{ ref('stg_marcas') }}
)

select
    venda.venda_id,
    venda.veiculo_id,
    marca.marca_id,
    marca.marca_nome,
    modelo.modelo_id,
    modelo.modelo_nome,
    veiculo.tipo_veiculo,
    veiculo.ano_fabricacao,
    veiculo.cor,
    veiculo.quilometragem,
    venda.data_venda,
    venda.valor_final,
    venda.forma_pagamento,
    venda.vendedor,
    venda.registrado_em_epoch_ms,
    venda.registrado_em,
    venda.extraido_em
from vendas venda
join veiculos veiculo
    on venda.veiculo_id = veiculo.veiculo_id
join modelos modelo
    on veiculo.modelo_id = modelo.modelo_id
join marcas marca
    on modelo.marca_id = marca.marca_id