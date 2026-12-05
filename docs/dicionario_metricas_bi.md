# AutoStock — Dicionário de Métricas do BI

Versão: BI 1.0
Camada: Gold / Streamlit
Escopo: gestão de estoque, vendas, giro e referência FIPE

## Regras gerais

- Valores monetários são calculados em reais.

- Ausência de cotação FIPE é diferente de preço FIPE igual a zero.

- Datas estimadas são válidas para análise operacional, mas devem permanecer identificadas.

- O dashboard representa a última carga concluída pela pipeline; não é um painel transacional em tempo real.

- Dados pessoais de clientes, senhas, hashes e auditoria operacional não fazem parte das métricas do DW.

---

## Veículos monitorados

**Definição:** quantidade de veículos presentes no fato atual de estoque, respeitando os filtros ativos.

**Fonte:** `public_gold.fato_estoque_fipe`.

**Fórmula:**

```
COUNT(veiculo_id)
```

**Interpretação:** tamanho do conjunto de veículos monitorado no filtro atual.

**Limitação:** representa a última carga analítica, não uma leitura em tempo real do OLTP.

---

## Total anunciado

**Definição:** soma dos preços anunciados dos veículos carregados no fato atual.

**Fonte:** `public_gold.fato_estoque_fipe.preco_anunciado`.

**Fórmula:**

```
SUM(preco_anunciado)
```

**Interpretação:** valor bruto de venda anunciado para os veículos monitorados.

**Limitação:** não representa receita, lucro, custo de aquisição ou valor contábil.

---

## Total FIPE de mercado

**Definição:** soma dos preços FIPE apenas dos veículos com cotação disponível.

**Fonte:** `public_gold.fato_estoque_fipe.preco_fipe`.

**Fórmula:**

```
SUM(preco_fipe)
WHERE preco_fipe IS NOT NULL
```

**Interpretação:** referência de mercado disponível para o conjunto comparável.

**Limitação:** não inclui veículos sem correspondência ou sem resposta da API.

---

## Diferença anunciada versus FIPE

**Definição:** diferença entre o preço anunciado e a referência FIPE nos veículos comparáveis.

**Fonte:** `public_gold.fato_estoque_fipe.diferenca_fipe`.

**Fórmula por veículo:**

```
preco_anunciado - preco_fipe
```

**Interpretação:** valor positivo indica anúncio acima da referência; negativo indica anúncio abaixo.

**Limitação:** não é margem nem lucro.

---

## Cobertura FIPE

**Definição:** proporção de veículos com preço FIPE disponível.

**Fonte:** `public_gold.fato_estoque_fipe.preco_fipe` ou snapshots históricos.

**Fórmula:**

```
COUNT(preco_fipe IS NOT NULL) / COUNT(veiculo_id) * 100
```

**Interpretação:** indica quanto da carteira possui referência externa disponível.

**Limitação:** depende de API, correspondência de marca/modelo/ano e mês de referência.

---

## Vendas realizadas

**Definição:** quantidade de transações de venda carregadas no fato de vendas.

**Fonte:** `public_gold.fato_vendas`.

**Fórmula:**

```
COUNT(venda_id)
```

**Interpretação:** volume de vendas no período e filtros selecionados.

---

## Receita realizada

**Definição:** soma dos valores finais das vendas.

**Fonte:** `public_gold.fato_vendas.valor_final`.

**Fórmula:**

```
SUM(valor_final)
```

**Interpretação:** receita bruta registrada nas vendas filtradas.

**Limitação:** não representa receita líquida, margem ou lucro.

---

## Ticket médio

**Definição:** valor médio das vendas realizadas.

**Fonte:** `public_gold.fato_vendas`.

**Fórmula:**

```
SUM(valor_final) / COUNT(venda_id)
```

**Interpretação:** valor médio por venda no recorte selecionado.

---

## Proporção vendida da carteira

**Definição:** percentual de veículos vendidos dentro da carteira operacional conhecida.

**Fonte:** fato atual de estoque.

**Fórmula:**

```
COUNT(status = 'VENDIDO')
/
(
  COUNT(status = 'VENDIDO') + COUNT(status = 'DISPONIVEL')
)
* 100
```

**Interpretação:** composição atual entre veículos vendidos e disponíveis.

**Limitação:** não é conversão comercial mensal ou por período. Não deve ser interpretada como taxa de conversão de leads.

---

## Valor parado

**Definição:** valor anunciado dos veículos atualmente disponíveis.

**Fonte:** `public_gold.fato_estoque_fipe`.

**Fórmula:**

```
SUM(preco_anunciado)
WHERE status_veiculo = 'DISPONIVEL'
```

**Interpretação:** capital comercial anunciado que ainda permanece no estoque.

**Limitação:** não é custo contábil nem capital investido real.

---

## Idade do estoque

**Definição:** dias transcorridos desde a data de entrada do veículo.

**Fonte:** `public_gold.fato_giro_estoque`.

**Fórmula:**

```
CURRENT_DATE - data_entrada_estoque
```

**Interpretação:** tempo de permanência operacional desde a entrada registrada.

**Limitação:** registros legados podem usar data estimada.

---

## Idade média disponível

**Definição:** média da idade dos veículos atualmente disponíveis.

**Fonte:** `public_gold.fato_giro_estoque.idade_estoque_dias`.

**Fórmula:**

```
AVG(idade_estoque_dias)
WHERE status_veiculo = 'DISPONIVEL'
```

**Interpretação:** idade média do estoque atual.

**Limitação:** pode ser influenciada por poucos veículos muito antigos; deve ser lida junto com a mediana.

---

## Idade mediana

**Definição:** valor central da distribuição de idade dos disponíveis.

**Fonte:** `public_gold.fato_giro_estoque`.

**Fórmula:**

```
MEDIAN(idade_estoque_dias)
WHERE status_veiculo = 'DISPONIVEL'
```

**Interpretação:** idade típica do estoque, menos sensível a extremos.

---

## Média até a venda

**Definição:** média de dias entre a entrada e a venda para veículos vendidos.

**Fonte:** `public_gold.fato_giro_estoque.dias_ate_saida_ou_hoje`.

**Fórmula:**

```
AVG(dias_ate_saida_ou_hoje)
WHERE status_veiculo = 'VENDIDO'
```

**Interpretação:** tempo médio de permanência dos veículos vendidos.

**Limitação:** registros com entrada estimada reduzem a precisão histórica.

---

## Valor acima de 90 dias

**Definição:** valor anunciado de veículos disponíveis há mais de 90 dias.

**Fonte:** `public_gold.fato_giro_estoque`.

**Fórmula:**

```
SUM(preco_anunciado)
WHERE status_veiculo = 'DISPONIVEL'
AND idade_estoque_dias > 90
```

**Interpretação:** valor comercial em estoque envelhecido.

**Limitação:** não representa prejuízo, perda ou provisão contábil.

---

## Valor em risco operacional

**Definição:** valor anunciado de veículos em faixa crítica ou urgente.

**Fonte:** `public_gold.fato_giro_estoque` e regra de gestão do Streamlit.

**Fórmula atual:**

```
SUM(preco_anunciado)
WHERE status_veiculo = 'DISPONIVEL'
AND idade_estoque_dias > 90
```

**Faixas atuais:**

```
Crítico: 91–180 dias
Urgente: acima de 180 dias
```

**Interpretação:** valor que merece plano comercial prioritário.

**Limitação:** é uma regra gerencial configurável, não uma classificação contábil.

---

## Prioridade comercial

**Definição:** classificação da permanência do veículo disponível.

**Fonte:** `fato_giro_estoque.idade_estoque_dias`.

**Regras atuais:**

```
até 60 dias       → Estoque saudável
61–90 dias        → Atenção
91–180 dias       → Crítico
acima de 180 dias → Urgente
```

**Interpretação:** sugere a intensidade da ação comercial.

**Limitação:** limites devem ser recalibrados com histórico suficiente.

---

## Data de entrada estimada

**Definição:** indicador de que a data de entrada não foi registrada como evento real no cadastro original.

**Fonte:** `dim_veiculo.entrada_data_estimada` e `fato_giro_estoque`.

**Interpretação:** sinaliza menor confiabilidade temporal para análises de idade e giro.

**Regra:**

```
TRUE  → data estimada ou reconstruída
FALSE → data informada no fluxo real de cadastro
```

---

## Curva ABC

**Definição:** classificação do valor disponível acumulado.

**Fonte:** preço anunciado do estoque disponível.

**Regras atuais:**

```
A → até 80% do valor acumulado
B → acima de 80% até 95%
C → acima de 95%
```

**Interpretação:** identifica quais veículos concentram o valor financeiro do estoque.

**Limitação:** classifica valor, não criticidade, giro ou margem.

---

## Dias monitorados como disponível

**Definição:** quantidade de datas de snapshot em que o veículo apareceu como disponível.

**Fonte:** `public_gold.fato_snapshot_estoque`.

**Fórmula:**

```
COUNT(DISTINCT data_snapshot)
WHERE status_veiculo = 'DISPONIVEL'
```

**Interpretação:** tempo observado nas fotografias históricas.

**Limitação:** não substitui o giro real calculado pela data de entrada.

---

## Última carga analítica

**Definição:** data e hora da última execução bem-sucedida da pipeline.

**Fonte:** `audit.pipeline_execution_log`.

**Interpretação:** informa até quando os dados do dashboard foram atualizados.

**Limitação:** não indica atualização em tempo real.
