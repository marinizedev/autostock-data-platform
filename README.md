# AutoStock

## Plataforma de gestão de estoque de veículos e Engenharia de Dados

> **Resumo:** O AutoStock é uma plataforma de gestão de estoque com backend Java/Spring Boot, MySQL OLTP e PostgreSQL OLAP. A camada de Engenharia de Dados utiliza Python, arquitetura medallion, API FIPE, dbt, Apache Airflow, Docker, Streamlit e Plotly.
> O projeto demonstra um fluxo completo de OLTP para OLAP, com segurança por perfis, auditoria operacional, auditoria de pipeline e indicadores para estoque, vendas, giro e tomada de decisão.
> A validação atual reúne **61 testes automatizados no backend Java** e **44 testes de qualidade no dbt**.
> Para executar localmente, suba os serviços com Docker Compose, inicie a aplicação Spring Boot e execute o dashboard conforme as instruções deste README.

![Página pública inicial do AutoStock](docs/images/public-home.png)

*Página inicial pública do AutoStock, com acesso à vitrine de veículos e à área da equipe.*

![Dashboard de inteligência de mercado](docs/images/dashboard-market-overview.png)

*Dashboard analítico alimentado pela camada Gold do Data Warehouse.*

O **AutoStock** é uma plataforma de gestão de estoque de veículos desenvolvida com backend transacional em Java e uma plataforma analítica containerizada, construída para transformar dados operacionais em informações úteis para acompanhamento de estoque, vendas, giro, preços e apoio à tomada de decisão.

O projeto combina uma aplicação OLTP completa com uma camada OLAP estruturada em arquitetura medallion, integração com uma fonte pública de dados FIPE, transformações com dbt, orquestração com Apache Airflow, execução com Docker e visualização analítica com Streamlit e Plotly.

O objetivo do projeto é demonstrar, de ponta a ponta, como uma aplicação operacional pode alimentar uma plataforma de dados organizada, auditável e preparada para análises gerenciais.

---

## Sumário

- [Visão geral](#visão-geral)
- [Destaques técnicos](#destaques-técnicos)
- [Demonstração visual](#demonstração-visual)
- [Arquitetura da solução](#arquitetura-da-solução)
- [Plataforma de Engenharia de Dados](#plataforma-de-engenharia-de-dados)
- [Apache Airflow](#apache-airflow)
- [Dashboard analítico](#dashboard-analítico)
- [Backend Java e segurança](#backend-java-e-segurança)
- [Testes automatizados da aplicação](#testes-automatizados-da-aplicação)
- [Docker e serviços](#docker-e-serviços)
- [Como executar o ambiente](#como-executar-o-ambiente)
- [Limitações conhecidas](#limitações-conhecidas)
- [Estrutura de diretórios analítica](#estrutura-de-diretórios-analítica)

---

## Visão geral

O AutoStock possui duas perspectivas complementares:

1. **Operação:** gestão de veículos, movimentações de estoque, vendas, usuários, perfis de acesso e auditoria operacional.
2. **Engenharia de Dados e BI:** extração do OLTP, carga analítica, enriquecimento externo, transformação dimensional, testes de qualidade, auditoria de execução e dashboard.

Existe também uma terceira perspectiva importante: a **experiência pública**, que funciona como a porta de entrada visual do produto e apresenta a vitrine de veículos sem exigir autenticação.

A solução foi construída preservando a separação entre:

- dados transacionais;
- dados analíticos;
- dados pessoais e de autenticação;
- auditoria operacional;
- auditoria da pipeline;
- camada de apresentação.

---

## Destaques técnicos

- Backend em Java 17 com Spring Boot.
- Spring Security e controle de acesso por perfil.
- MySQL como banco OLTP.
- PostgreSQL como Data Warehouse analítico.
- Arquitetura medallion com camadas Bronze, Silver e Gold.
- Pipeline de dados desenvolvida em Python.
- Enriquecimento com API pública FIPE.
- Transformações e testes com dbt.
- Orquestração com Apache Airflow.
- Docker Compose para isolamento dos serviços de dados e orquestração.
- Streamlit e Plotly para BI e visualização.
- Auditoria append-only da aplicação.
- Auditoria de execução da pipeline no Data Warehouse.
- Modo manual preservado durante a adoção do Airflow.
- Separação de responsabilidades entre OLTP, OLAP, orquestração e apresentação.

---

## Demonstração visual

As imagens abaixo apresentam as principais experiências do AutoStock: a vitrine pública, a operação autenticada, o dashboard analítico e a orquestração da pipeline.

### Vitrine pública

![Vitrine pública de veículos](docs/images/public-showcase.png)

*Vitrine pública com os veículos disponíveis para consulta, separada da operação interna autenticada.*

### Aplicação operacional

![Aplicação operacional do AutoStock](docs/images/operational-application.png)

*Interface autenticada da aplicação para gestão operacional, com navegação e responsabilidades de acordo com o perfil de acesso.*

### Dashboard analítico

![Dashboard de vendas e giro](docs/images/dashboard-sales-and-turnover.png)

*Análise de vendas, receita, ticket médio, modelos com maior receita, formas de pagamento e evolução comercial.*

![Dashboard de giro real](docs/images/dashboard-real-turnover.png)

*Análise de permanência no estoque, prioridades comerciais, cobertura FIPE e plano de ação recomendado.*

### Orquestração da plataforma de dados

![DAGs do Airflow com execuções bem-sucedidas](docs/images/airflow-dags-success.png)

*Interface do Airflow exibindo as DAGs **`autostock_diagnostico`** e **`autostock_pipeline`**, com histórico de execuções e validação operacional.*

As imagens são demonstrações da experiência e da arquitetura implementadas. Elas não substituem as regras de autorização do backend nem representam promessa de compra, reserva ou pagamento online.

---

## Arquitetura da solução

```mermaid
flowchart LR
    U[Usuários] --> APP[Aplicação AutoStock]
    APP --> API[Backend Java / Spring Boot]
    API --> OLTP[(MySQL OLTP)]

    OLTP --> EXT[Extração Python]
    EXT --> BRONZE[(PostgreSQL Bronze)]
    EXT --> FIPE[API pública FIPE]
    FIPE --> BRONZE

    BRONZE --> DBT[dbt]
    DBT --> SILVER[(PostgreSQL Silver)]
    SILVER --> GOLD[(PostgreSQL Gold)]
    DBT --> TESTS[Testes de qualidade]

    AIRFLOW[Apache Airflow] --> PIPE[run_pipeline.py]
    PIPE --> EXT
    PIPE --> DBT
    PIPE --> AUDIT[(Audit pipeline_execution_log)]

    GOLD --> DASH[Streamlit / Plotly]
    AUDIT --> DASH
```

Fluxo resumido:

```
MySQL OLTP
    ↓
Extração Python
    ↓
PostgreSQL Bronze
    ↓
Enriquecimento FIPE
    ↓
dbt run
    ↓
Silver e Gold
    ↓
dbt test
    ↓
Streamlit / Plotly
```

---

## Camada OLTP

O MySQL representa o sistema operacional da aplicação. É nele que ficam os dados necessários para a operação do AutoStock, como:

- veículos;
- marcas e modelos;
- status operacional;
- data de entrada no estoque;
- movimentações;
- vendas;
- usuários;
- perfis de acesso;
- auditoria operacional.

O OLTP é a fonte operacional da verdade para o funcionamento da aplicação. A camada analítica não substitui o banco transacional e não deve ser usada para operações de estoque.

---

## Plataforma de Engenharia de Dados

A camada analítica foi organizada para demonstrar um fluxo completo de dados:

```
fonte operacional
    → extração
    → armazenamento Bronze
    → enriquecimento externo
    → transformação dbt
    → modelos Silver/Gold
    → testes
    → dashboard
```

### Bronze

A camada Bronze preserva os dados extraídos do OLTP e os dados obtidos no enriquecimento externo, mantendo uma representação próxima das fontes de origem.

A carga da Bronze é feita pelos extratores Python (`analytics/extractors/`). No dbt, a pasta `models/bronze/` contém apenas o `sources.yml`, que declara essas tabelas como **fontes** para os modelos Silver. Ou seja, o dbt lê a Bronze, mas não a materializa.

### Silver

A camada Silver aplica padronizações e transformações intermediárias necessárias para a construção dos modelos analíticos.

### Gold

A camada Gold disponibiliza modelos orientados ao consumo analítico, incluindo a dimensão de veículos e fatos de estoque, vendas, movimentações, giro, snapshots e FIPE.

Os modelos Gold atuais são:

```
dim_veiculo
fato_estoque_fipe
fato_vendas
fato_movimentacao_estoque
fato_giro_estoque
fato_snapshot_estoque
```

Cada modelo possui uma responsabilidade analítica específica:

- `dim_veiculo`: estado cadastral atual dos veículos;
- `fato_estoque_fipe`: fotografia atual do estoque e comparação com a referência FIPE;
- `fato_vendas`: eventos de venda registrados no OLTP;
- `fato_movimentacao_estoque`: mudanças de situação do estoque;
- `fato_giro_estoque`: permanência baseada na data de entrada e na saída ou situação atual;
- `fato_snapshot_estoque`: fotografias históricas do estado do estoque.

A separação entre as camadas facilita:

- rastreabilidade;
- manutenção;
- validação dos dados;
- reprocessamento;
- explicação do fluxo em um contexto profissional de Engenharia de Dados.

---

## Enriquecimento com FIPE

A pipeline consulta uma API pública FIPE para enriquecer veículos com referências de preço quando há correspondência e disponibilidade da fonte externa.

A API FIPE é uma dependência externa e sua disponibilidade pode variar. Por isso, a pipeline registra a quantidade de enriquecimentos realizados em cada execução:

```
fipe_enriched_count
```

Uma execução pode ser concluída com sucesso mesmo quando a API não retorna novos dados, desde que as demais etapas sejam concluídas corretamente. Nesse caso:

- a ocorrência fica registrada no log da pipeline;
- o valor de `fipe_enriched_count` pode ser zero;
- o DW mantém os dados analíticos já disponíveis conforme a lógica de carga;
- o dashboard continua permitindo a análise do estoque e das vendas.

A aplicação não trata a API externa como se fosse uma fonte garantidamente disponível ou em tempo real.

---

## dbt

O dbt é responsável por executar os modelos analíticos e os testes de qualidade:

```bash
dbt run
dbt test
```

O projeto utiliza um componente Python separado (`analytics/pipeline/dbt_runner.py`) para localizar o executável, o diretório do projeto e o diretório de profiles conforme o ambiente de execução.

Isso permite que a mesma lógica funcione em:

- ambiente local Windows;
- container Airflow;
- execução manual;
- execução orquestrada.

A versão atualmente fixada no container Airflow é:

```
dbt-core 1.8.2
dbt-postgres 1.8.2
```

A fixação evita incompatibilidades entre versões do dbt e mantém o ambiente reprodutível.

### Testes de qualidade dos dados

O `dbt test` funciona como uma camada de contrato dos dados analíticos. Ele valida os modelos depois da transformação e impede que uma execução seja considerada concluída quando os dados violam regras esperadas.

Entre as regras cobertas estão:

- valores obrigatórios que não podem ser nulos;
- chaves que devem ser únicas;
- relacionamentos entre dimensões e fatos;
- valores permitidos para domínios controlados, como status e tipo de veículo;
- consistência estrutural dos modelos Gold.

Na validação atual do projeto, o `dbt test` registrou:

```
44 testes executados
44 aprovados
0 erros
```

Esse número representa a versão validada do projeto e pode crescer quando novos modelos ou contratos analíticos forem adicionados.

Esses testes são diferentes dos testes Java. Os testes Java verificam o comportamento do sistema e das APIs; os testes dbt verificam se os dados produzidos pela pipeline continuam obedecendo aos contratos analíticos.

Quando um teste dbt falha, a DAG fica vermelha e o resultado pode ser investigado no log do Airflow antes que uma execução inválida seja tratada como sucesso.

---

## Apache Airflow

O Apache Airflow é utilizado como plataforma de orquestração da camada analítica. O projeto possui duas DAGs distintas, ambas disponíveis na interface do Airflow e validadas com execução bem-sucedida:

```
autostock_diagnostico
autostock_pipeline
```

A DAG operacional principal, `autostock_pipeline`, executa o orquestrador existente:

```
analytics/run_pipeline.py
```

Essa decisão preserva a lógica já validada e evita duplicar as etapas de extração, enriquecimento, transformação e testes dentro da DAG.

Os arquivos das DAGs são distintos:

```
analytics/airflow/dags/autostock_diagnostico_dag.py
analytics/airflow/dags/autostock_pipeline_dag.py
```

O primeiro arquivo define a DAG `autostock_diagnostico`, enquanto o segundo define a DAG `autostock_pipeline`. São duas definições independentes carregadas pelo Airflow.

Na auditoria da execução, o campo `pipeline_name` utiliza o nome lógico `autostock_daily_pipeline`. Esse identificador representa o processo auditado pelo `run_pipeline.py`, enquanto `autostock_pipeline` é o `dag_id` do Airflow. Ambos se referem à mesma pipeline operacional e cumprem papéis diferentes.

O fluxo atual é:

```
Airflow
    ↓
run_pipeline.py
    ↓
extração MySQL
    ↓
carga Bronze
    ↓
enriquecimento FIPE
    ↓
dbt run
    ↓
dbt test
    ↓
auditoria da execução
```

A DAG operacional foi configurada com:

- execução manual durante a fase de validação;
- `catchup=False`;
- `max_active_runs=1`;
- limite máximo de duração;
- retries automáticos desabilitados enquanto a política de reprocessamento é definida;
- logs operacionais consultáveis pela interface do Airflow.

A DAG `autostock_diagnostico` permanece disponível para as validações e verificações específicas do ambiente. As duas aparecem separadamente na interface do Airflow, com execução manual e histórico próprio.

O modo manual da pipeline continua disponível. Isso permite comparar o comportamento local com o comportamento containerizado sem remover o fluxo anterior.

---

## Auditoria da pipeline

Cada execução registra informações no Data Warehouse, incluindo:

- identificador da execução;
- nome da pipeline;
- início e fim;
- duração;
- quantidade extraída do MySQL;
- quantidade enriquecida pela FIPE;
- status do dbt run;
- status do dbt test;
- mensagem de erro, quando aplicável.

Consulta de exemplo:

```sql
SELECT
    execution_id,
    pipeline_name,
    status,
    started_at,
    finished_at,
    duration_seconds,
    mysql_extracted_count,
    fipe_enriched_count,
    dbt_run_status,
    dbt_test_status,
    error_message
FROM audit.pipeline_execution_log
ORDER BY execution_id DESC
LIMIT 10;
```

### Evidência operacional validada

Uma execução real validada pelo Airflow apresentou:

```
execution_id          | 37
pipeline_name         | autostock_daily_pipeline
status                | SUCCESS
mysql_extracted_count | 79
fipe_enriched_count   | 0
dbt_run_status        | SUCCESS
dbt_test_status       | SUCCESS
finished_at           | 2026-12-01 21:06:13
```

Esse registro demonstra que a pipeline concluiu o processamento e os testes dbt mesmo em uma execução na qual a API FIPE não retornou novos enriquecimentos.

---

## Dashboard analítico

O dashboard desenvolvido em Streamlit e Plotly apresenta informações para análise de:

- estoque disponível;
- veículos vendidos;
- distribuição por status;
- giro de estoque;
- idade do estoque;
- vendas;
- receita;
- formas de pagamento;
- modelos com maior receita;
- relação entre preço de venda e referência FIPE;
- indicadores de cobertura do enriquecimento externo.

### Organização das análises

O dashboard está organizado em abas com responsabilidades analíticas distintas:

- **Inteligência de Mercado**: consolida o estoque atual, compara preço anunciado e FIPE, apresenta a distribuição por status e disponibiliza a tabela Gold de veículos;
- **Vendas & Giro**: apresenta quantidade de vendas, receita realizada, ticket médio, vendedores envolvidos, maior venda, evolução mensal da receita, ranking de vendedores, receita por marca, modelos com maior receita, receita por forma de pagamento e histórico de movimentações;
- **Performance do Estoque**: calcula veículos disponíveis, valor parado, oportunidades abaixo da FIPE, veículos sem cotação, proporção vendida da carteira, curva ABC e datas registradas nos snapshots;
- **Giro Real**: analisa idade média e mediana, veículo disponível mais antigo, tempo médio até a venda, valor acima de 90 dias, prioridades comerciais, cobertura FIPE, distribuição de idade e plano de ação recomendado;
- **Evolução do Estoque**: acompanha as fotografias registradas no DW, veículos disponíveis, valor disponível, cobertura FIPE e quantidade de datas fotografadas;
- **Observabilidade & Auditoria DW**: exibe os metadados das execuções da pipeline registrados em `audit.pipeline_execution_log`.

### Filtros e semântica dos indicadores

Os filtros de estoque da sidebar permitem selecionar marca e status do veículo. Eles são aplicados às análises de estoque, performance, giro, movimentações e evolução histórica, respeitando a semântica de cada fato.

Os filtros comerciais de vendas (período, vendedor e forma de pagamento) são específicos da análise de vendas. A marca também pode ser aplicada às vendas. O status do estoque não é aplicado diretamente ao fato histórico de vendas, porque uma venda representa um evento comercial realizado, e não uma situação atual do veículo. Essa decisão evita produzir interpretações artificiais ou resultados vazios por aplicar um filtro incompatível com o grão do fato.

Na evolução histórica, marca e status representam o recorte dos veículos observados nos snapshots. Em movimentações, o status é interpretado como `status_novo`, isto é, a situação resultante da transição registrada.

### Robustez da camada de consumo

O dashboard verifica a existência dos modelos Gold opcionais antes de consultá-los. Os fatos `fato_vendas` e `fato_movimentacao_estoque` são detectados por `table_exists`, permitindo que o dashboard abra mesmo durante uma implantação em que esses modelos ainda não tenham sido materializados.

O cálculo do veículo mais antigo também considera se existe uma idade de estoque válida antes de executar `idxmax()`. Quando há veículos disponíveis, mas nenhuma idade calculável, o dashboard apresenta uma mensagem explicativa em vez de fabricar um resultado ou interromper a aplicação.

O indicador de snapshots é apresentado como **datas registradas como disponível**. Ele conta datas distintas em que o veículo apareceu como disponível nas fotografias carregadas; não é apresentado como quantidade de dias corridos quando existem lacunas entre as execuções da pipeline.

### Identidade visual e experiência analítica

O dashboard utiliza a identidade visual alinhada à aplicação principal, com design system em tons de petróleo, superfícies escuras, verde-lime, azul e âmbar. A interface usa cards de KPI, abas, tabelas formatadas, tooltips com valores exatos, gráficos Plotly e mensagens de contexto para situações como ausência de cotação FIPE, fatos ainda não materializados ou histórico insuficiente.

As análises exibem valores monetários em formato compacto nos cards, preservando o valor exato em tooltip. A camada visual é responsiva ao recorte selecionado e foi validada após as correções de filtros, detecção de modelos, proteção de cálculos nulos e nomenclatura dos snapshots.

Os dados disponibilizados para demonstração são sintéticos. As datas de entrada no estoque foram ajustadas intencionalmente para exercitar as faixas de permanência, prioridades comerciais e recomendações da aba **Giro Real**. Quando a data de entrada não é confirmada, o campo `entrada_data_estimada` identifica a aproximação, e o dashboard exibe um aviso visual para que uma estimativa não seja interpretada como uma data operacional confirmada.

As faixas de permanência e as ações exibidas no plano de ação são **heurísticas de apoio à decisão**, não um modelo estatístico ou preditivo. Elas foram definidas como regras de demonstração ajustáveis conforme a política comercial da operação:

| Faixa de idade do estoque | Classificação | Ação-base |
| --- | --- | --- |
| Até 60 dias | Estoque saudável | Acompanhar normalmente |
| 61 a 90 dias | Atenção | Revisar divulgação e preço |
| 91 a 180 dias | Crítico | Revisar preço, divulgação e estratégia conforme a referência FIPE |
| Acima de 180 dias | Urgente | Avaliar desconto, campanha ou saída estratégica conforme a referência FIPE |

Quando existe cotação FIPE, a recomendação também considera se o preço anunciado está acima ou abaixo da referência. Quando a cotação não está disponível, o dashboard sinaliza a necessidade de avaliação ou cotação manual. Os limites e as ações podem ser ajustados futuramente sem alterar o conceito do fato de giro.

O dashboard é uma camada de consumo. Ele não substitui as regras de segurança do backend nem deve ser usado para alterar o estoque.

Quando executado fora do Docker, o dashboard utiliza o PostgreSQL publicado pelo Compose por meio das variáveis de `analytics/.env`. A porta externa pode ser diferente da porta interna do container para evitar conflitos locais; o Airflow continua usando o host interno `postgres_dw` e a porta interna `5432` dentro da rede Docker.

---

## Experiência pública e vitrine

A aplicação possui uma área pública pensada para ser a primeira experiência de quem acessa o AutoStock. Ela apresenta uma vitrine de veículos e uma jornada introdutória antes da área autenticada da equipe.

Essa camada é importante porque um sistema real não começa apenas no login. A primeira impressão precisa explicar o propósito do produto, orientar a navegação e deixar claro o que o visitante pode consultar.

### Jornada do visitante

A experiência pública foi organizada em três caminhos principais:

```
Explorar veículos
    → consulta à vitrine pública

Como funciona
    → jornada explicativa sobre o serviço e a operação

Área da equipe
    → acesso à autenticação da aplicação interna
```

### O que a vitrine comunica

A vitrine permite apresentar informações públicas dos veículos disponíveis de forma visual e organizada, funcionando como uma camada de exposição do produto sem misturar a experiência externa com a operação interna do estoque.

Ela também comunica limites importantes:

- imagens podem ser ilustrativas;
- disponibilidade deve ser confirmada pela equipe;
- documentação e condições comerciais precisam ser verificadas;
- a aplicação não promete compra online;
- não há promessa de reserva online;
- não há promessa de pagamento online.

Essa comunicação evita criar expectativas incorretas e demonstra cuidado com transparência na experiência do usuário.

### Separação entre área pública e área interna

A vitrine pública é complementar ao sistema operacional. Ela não concede acesso à gestão de estoque, vendas, movimentações, usuários ou auditoria.

```
visitante
    → vitrine e informações públicas

equipe autenticada
    → operações autorizadas conforme o perfil

analista
    → leitura, vitrine e análise
```

A experiência visual pode apresentar atalhos diferentes para cada perfil, mas a autorização efetiva continua sendo aplicada no backend.

---

## Backend Java e segurança

A aplicação Java possui uma camada operacional completa, com:

- autenticação;
- autorização no backend;
- perfis `ROLE_ADMIN`, `ROLE_VENDEDOR` e `ROLE_ANALISTA`;
- gestão administrativa de usuários;
- ativação e desativação de contas;
- redefinição de senha;
- proteção de contas iniciais gerenciadas por `.env`;
- regra de preservação do último administrador;
- auditoria operacional append-only;
- restrição de endpoints por perfil.

### Responsabilidades dos perfis

#### Administrador

Possui acesso administrativo, gestão de usuários, auditoria e operações autorizadas do sistema.

#### Vendedor

Possui acesso às funcionalidades comerciais e operacionais permitidas para vendas e estoque.

#### Analista

Possui foco em leitura, vitrine e análise. Não possui permissões de operação do estoque, movimentação ou venda detalhada.

A segurança real está implementada no backend. O frontend apenas reflete a experiência esperada para cada perfil.

### Segurança no backend, não no frontend

Os menus exibidos na interface são uma conveniência de experiência do usuário, mas não constituem a barreira de segurança. Um usuário não autorizado pode tentar chamar um endpoint diretamente, alterar a URL ou ignorar o JavaScript; por isso, cada regra importante é aplicada no backend por meio do Spring Security, das regras de autorização e das validações da camada de serviço.

Na prática, isso significa que:

- esconder um botão não concede nem remove uma permissão;
- endpoints operacionais continuam protegidos mesmo que sejam chamados diretamente;
- o analista não recebe autorização operacional apenas porque consegue visualizar a aplicação;
- visitante não autenticado recebe bloqueio nos recursos protegidos;
- a administração de usuários é restrita ao perfil administrativo;
- contas iniciais gerenciadas pelo `.env` permanecem protegidas;
- senhas e hashes não são enviados para respostas nem para a auditoria.

Essa separação demonstra uma preocupação com segurança real de aplicação, e não apenas com controle visual da interface.

---

## Testes automatizados da aplicação

O backend Java possui uma suíte automatizada com **61 testes verdes**, consolidada durante a validação das fases de segurança, gestão de usuários, auditoria e isolamento de perfis.

A composição registrada nos relatórios Surefire é:

| Suíte | Testes |
| --- | --- |
| `AuditoriaControllerSecurityTest` | 11 |
| `UsuarioControllerSecurityTest` | 12 |
| `AuditoriaEventoRepositoryFilterTest` | 7 |
| `VeiculoRepositoryFilterTest` | 7 |
| `AnalistaAcessoOperacionalTest` | 8 |
| `SecurityConfigTest` | 6 |
| `UsuarioServiceTest` | 10 |
| **Total** | **61** |

Os testes cobrem principalmente:

### Autenticação, perfis e autorização

- acesso de usuário autenticado;
- rejeição de visitante não autenticado;
- permissões específicas de administrador, vendedor e analista;
- bloqueio de operações incompatíveis com o perfil analítico;
- proteção dos endpoints mesmo quando chamados diretamente, sem depender dos menus do frontend.

### Gestão de usuários

- criação de usuários;
- atualização de perfis;
- ativação e desativação;
- redefinição de senha;
- preservação da regra do último administrador;
- proteção das contas iniciais gerenciadas pelo `.env`;
- prevenção de exposição de senha e hash.

### Auditoria operacional

- registro append-only;
- filtros por entidade, ação e ator;
- filtros por período;
- paginação;
- ordenação;
- acesso administrativo ao endpoint;
- retorno seguro de detalhes antes/depois;
- ausência de informações sensíveis nos registros.

### Por que esses testes são importantes

Os testes automatizados protegem regras que não podem depender de uma validação visual manual. Eles ajudam a garantir que uma alteração futura no frontend, no controller, na camada de serviço ou na configuração de segurança não abra acidentalmente uma permissão indevida.

Os testes manuais continuam importantes para validar a experiência completa de cada perfil, mas a suíte automatizada oferece uma rede de segurança repetível para o comportamento do backend.

```
frontend: experiência e navegação
backend: autenticação, autorização e regras de negócio
testes: proteção repetível contra regressões
```

---

## Duas camadas complementares de qualidade

O AutoStock utiliza duas estratégias de testes que se complementam:

```
Testes Java
    → comportamento da aplicação, APIs, segurança e regras de negócio

Testes dbt
    → qualidade, integridade e contratos dos dados analíticos
```

Uma aplicação pode estar respondendo corretamente e ainda produzir dados analíticos inconsistentes. Da mesma forma, os modelos dbt podem estar íntegros enquanto uma regra de autorização da aplicação está incorreta. Por isso, as duas camadas são necessárias para uma plataforma confiável de ponta a ponta.

Durante uma execução operacional, o Airflow registra separadamente:

```
dbt_run_status
dbt_test_status
```

Assim, a auditoria permite diferenciar uma falha de transformação de uma falha nos testes de qualidade dos dados.

---

## Dados que não entram no Data Warehouse

Para manter uma separação adequada entre operação e análise, não são enviados para o DW:

- senhas;
- hashes de senha;
- dados pessoais desnecessários;
- observações livres;
- auditoria operacional detalhada da aplicação.

A auditoria da pipeline é mantida separadamente para permitir observabilidade técnica sem expor dados sensíveis.

---

## Docker e serviços

O projeto utiliza Docker Compose para a infraestrutura de dados e para a orquestração. A aplicação Java e o dashboard são executados fora dos containers.

| Componente | Onde executa |
| --- | --- |
| MySQL OLTP (`mysql-oltp`) | Compose principal |
| PostgreSQL DW (`postgres-dw`) | Compose principal |
| Banco de metadados do Airflow (`airflow-db`) | Compose do Airflow |
| Inicialização do Airflow (`airflow-init`) | Compose do Airflow |
| Airflow scheduler (`airflow-scheduler`) | Compose do Airflow |
| Airflow webserver (`airflow-webserver`) | Compose do Airflow |
| Aplicação Java / Spring Boot | Execução local com Maven |
| Dashboard Streamlit | Execução local com Python (`.venv`) |


### Compose principal

O `docker-compose.yml` define os serviços de dados `mysql-oltp` e `postgres-dw`. O MySQL representa o OLTP e o PostgreSQL representa o Data Warehouse analítico.

Na criação do volume, o MySQL executa os scripts de `analytics/sql/` montados em `/docker-entrypoint-initdb.d/` (criação do banco, das tabelas e dos dados de exemplo). Esses scripts rodam apenas quando o volume é criado pela primeira vez.

### Compose do Airflow

O `docker-compose.airflow.yml` define a plataforma de orquestração: `airflow-db`, `airflow-init`, `airflow-scheduler` e `airflow-webserver`.

O banco `airflow-db` é o banco de metadados do Airflow e é separado do PostgreSQL do Data Warehouse.

A pasta de DAGs permanece montada a partir do projeto para permitir edição durante o desenvolvimento. Os logs do Airflow são mantidos em volume Docker persistente para evitar problemas de I/O em bind mounts do Windows/WSL2.

O Airflow utiliza a rede compartilhada dos serviços de dados para acessar `mysql_oltp` e `postgres_dw` pelos nomes internos dos containers.

---

## Como executar o ambiente

### Subir os serviços principais

Na raiz do projeto:

```
docker compose up -d
docker compose ps
```

O Compose principal deve estar ativo antes do Compose do Airflow, pois ele cria os bancos OLTP e DW e a rede compartilhada utilizada pela plataforma de orquestração.

### Subir o Airflow

```
docker compose -f docker-compose.airflow.yml up -d
docker compose -f docker-compose.airflow.yml ps
```

### Executar o backend Java e os testes

O backend Java e a suíte automatizada são executados com Maven. Quando o Maven está disponível no `PATH`:

```
mvn clean test
mvn spring-boot:run
```

No Windows, quando o Maven é instalado em uma pasta local e não está no `PATH`, use o caminho completo do executável `mvn.cmd`:

```
& "C:\caminho\para\apache-maven\bin\mvn.cmd" clean test
& "C:\caminho\para\apache-maven\bin\mvn.cmd" spring-boot:run
```

O caminho absoluto deve ser ajustado ao ambiente de cada pessoa e não deve ser gravado no código. A execução de `clean test` valida a suíte Java; `spring-boot:run` inicia a aplicação e executa o Flyway contra o MySQL OLTP configurado no ambiente local.

### Executar o dashboard

```
.\.venv\Scripts\python.exe -m streamlit run analytics\app_dashboard.py
```

O dashboard utiliza as variáveis `PG_HOST`, `PG_PORT`, `PG_DATABASE`, `PG_USER` e `PG_PASSWORD` do ambiente local analítico.

### Acessos principais

| Serviço | Endereço |
| --- | --- |
| Aplicação Java | `http://localhost:8080` |
| Airflow | `http://localhost:8081` |
| Dashboard Streamlit | `http://localhost:8501` |

---

## Configuração por ambiente

O AutoStock separa as configurações conforme o processo executado:

```text
.env
    → Spring Boot
    → variáveis dos bancos usadas pelo Docker Compose
    → variáveis necessárias para a interpolação do Compose do Airflow

analytics/.env
    → pipeline executada manualmente no Windows
    → dashboard Streamlit executado localmente

.env.airflow
    → credenciais administrativas do Airflow
    → variáveis disponibilizadas aos containers do Airflow
```

Os arquivos reais de ambiente são locais e não devem ser versionados. O repositório contém apenas os templates:

```text
.env.example
analytics/.env.example
.env.airflow.example
```

Os templates documentam os nomes das variáveis sem armazenar credenciais reais.

### Criar os arquivos locais de ambiente

A partir da raiz do projeto, copie os templates:

```powershell
Copy-Item .env.example .env
Copy-Item analytics\.env.example analytics\.env
Copy-Item .env.airflow.example .env.airflow
```

Depois, substitua os valores de exemplo por credenciais locais. Os arquivos `.env`, `analytics/.env` e `.env.airflow` não devem ser versionados.

### Execução local fora do Docker

Quando a pipeline manual ou o dashboard Streamlit são executados diretamente no Windows, os processos ficam fora dos containers. Nesse cenário, eles acessam os serviços Docker pelas portas publicadas no computador:

```text
Pipeline e Streamlit locais
    → MySQL:      localhost:13306
    → PostgreSQL: 127.0.0.1:15432
```

Por isso, o arquivo `analytics/.env` utilizado na execução local deve usar:

```dotenv
MYSQL_HOST=localhost
MYSQL_PORT=13306

PG_HOST=127.0.0.1
PG_PORT=15432
```

Essas configurações estão documentadas em `analytics/.env.example`.

A porta `13306` é a porta externa publicada pelo Compose para o MySQL. A porta `15432` é a porta externa publicada para o PostgreSQL do Data Warehouse.

### Execução interna do Airflow

Quando a pipeline é executada pelo Airflow, ela roda dentro da rede Docker compartilhada. Nesse contexto, os serviços são acessados pelos nomes dos containers e pelas portas internas:

```text
Airflow dentro do Docker
    → MySQL:      mysql_oltp:3306
    → PostgreSQL:  postgres_dw:5432
```

O `docker-compose.airflow.yml` injeta esses valores nos containers do Airflow:

```yaml
MYSQL_HOST: mysql_oltp
MYSQL_PORT: "3306"

PG_HOST: postgres_dw
PG_PORT: "5432"
```

As portas `13306` e `15432` são destinadas aos processos executados fora do Docker. O Airflow não deve utilizá-las para acessar os bancos, pois já está conectado à rede interna dos containers.

### Variáveis usadas pelos arquivos Compose

O `.env` da raiz também fornece as variáveis usadas na interpolação dos arquivos Docker Compose, incluindo:

- credenciais e nome do banco MySQL OLTP;
- credenciais e nome do PostgreSQL DW;
- credenciais e nome do banco de metadados do Airflow.

Entre essas variáveis estão:

```text
MYSQL_ROOT_PASSWORD
MYSQL_DATABASE
MYSQL_USER
MYSQL_PASSWORD

PG_DATABASE
PG_USER
PG_PASSWORD

AIRFLOW_DB_USER
AIRFLOW_DB_PASSWORD
AIRFLOW_DB_NAME
```

As variáveis `AIRFLOW_DB_USER`, `AIRFLOW_DB_PASSWORD` e `AIRFLOW_DB_NAME` precisam estar disponíveis no `.env` da raiz ou no ambiente do PowerShell quando o Compose do Airflow for executado.

O `.env.airflow` é carregado pelos serviços do Airflow e contém as variáveis administrativas utilizadas na criação e no acesso à interface web, como:

```text
AIRFLOW_ADMIN_USERNAME
AIRFLOW_ADMIN_PASSWORD
AIRFLOW_ADMIN_FIRSTNAME
AIRFLOW_ADMIN_LASTNAME
AIRFLOW_ADMIN_EMAIL
```

O `.env.airflow` também pode conter as variáveis `AIRFLOW_DB_*`, conforme o template do projeto. Entretanto, para que expressões como `${AIRFLOW_DB_PASSWORD:?}` sejam resolvidas antes da criação dos containers, essas variáveis precisam estar disponíveis no `.env` da raiz ou no ambiente do terminal.

### Resumo dos contextos de conexão

| Processo | Host MySQL | Porta MySQL | Host PostgreSQL | Porta PostgreSQL |
| --- | --- | ---: | --- | ---: |
| Pipeline manual no Windows | `localhost` | `13306` | `127.0.0.1` | `15432` |
| Dashboard Streamlit no Windows | — | — | `127.0.0.1` | `15432` |
| Airflow dentro do Docker | `mysql_oltp` | `3306` | `postgres_dw` | `5432` |

Essa diferença entre portas externas e internas é esperada:

```text
Processos locais
    → acessam o computador por localhost ou 127.0.0.1
    → utilizam as portas publicadas pelo Docker

Processos dentro do Docker
    → acessam os serviços pelos nomes da rede Docker
    → utilizam as portas internas dos containers
```

Nenhuma senha real deve ser adicionada ao repositório. Os arquivos de ambiente reais são utilizados apenas localmente e permanecem protegidos pelo `.gitignore`.

---

## Como executar a pipeline manualmente

```
.\.venv\Scripts\python.exe analytics\run_pipeline.py
```

Quando executada localmente, a pipeline utiliza a configuração de `analytics/.env`.

---

## Como executar pela DAG

1. Suba o ambiente Airflow.
2. Acesse `http://localhost:8081`.
3. Localize a DAG `autostock_pipeline`.
4. Despause a DAG, se necessário.
5. Execute manualmente pelo botão de play.
6. Abra a tarefa `executar_pipeline_completa`.
7. Consulte os logs.
8. Valide a auditoria no PostgreSQL.
9. Atualize o dashboard.

Uma execução concluída com sucesso deve apresentar o status `SUCCESS`.

A disponibilidade da FIPE pode mudar entre execuções. Por isso, a quantidade de enriquecimentos deve ser analisada no log, e não presumida.

---

## Diagnóstico de falhas

### Consultar logs do scheduler

```
docker compose -f docker-compose.airflow.yml logs --tail=200 airflow-scheduler
```

### Consultar erros de importação de DAGs

```
docker compose -f docker-compose.airflow.yml exec airflow-scheduler airflow dags list-import-errors
```

### Listar DAGs reconhecidas

```
docker compose -f docker-compose.airflow.yml exec airflow-scheduler airflow dags list
```

### Validar o dbt dentro do container

```
docker compose -f docker-compose.airflow.yml run --rm --entrypoint dbt airflow-scheduler debug --project-dir /opt/airflow/analytics/dbt_project --profiles-dir /opt/airflow/analytics/dbt_project
```

### Consultar execuções da pipeline

```sql
SELECT
    execution_id,
    status,
    mysql_extracted_count,
    fipe_enriched_count,
    dbt_run_status,
    dbt_test_status,
    error_message,
    finished_at
FROM audit.pipeline_execution_log
ORDER BY execution_id DESC
LIMIT 10;
```

> **Atenção:** não utilize `docker compose down -v` sem uma decisão explícita, pois o comando remove os volumes persistentes (incluindo os dados do OLTP e do DW).

---

## Limitações conhecidas

- A API FIPE é uma dependência externa e pode ficar indisponível.
- A quantidade de enriquecimentos FIPE pode variar entre execuções.
- A pipeline não é apresentada como processamento em tempo real.
- A data de entrada no estoque é utilizada conforme a qualidade e a origem do dado disponível.
- Margem e lucro não são calculados porque o processo de aquisição e custo ainda não foi definido.
- O Airflow atualmente executa o orquestrador completo em uma tarefa principal.
- Retries automáticos da pipeline completa estão desabilitados enquanto a política de idempotência e reprocessamento é amadurecida.
- O agendamento automático ainda não é tratado como requisito obrigatório.
- Os filtros da sidebar não são aplicados de forma cega a todos os fatos: o status do estoque não filtra diretamente eventos históricos de venda, pois os grãos são semanticamente diferentes.
- O indicador de datas registradas como disponível representa datas distintas com fotografia disponível, não necessariamente dias corridos quando existem lacunas entre as cargas.

Essas limitações são decisões conscientes de escopo e governança, não funcionalidades ocultas ou promessas não comprovadas.

---

## Próximas evoluções

- documentar a política de reprocessamento;
- avaliar idempotência por etapa;
- estudar decomposição da DAG em tarefas independentes;
- adicionar observabilidade mais granular;
- definir política de agendamento;
- avaliar alertas operacionais;
- evoluir a qualidade dos dados FIPE;
- adicionar documentação visual dos modelos dbt (`dbt docs`);
- adicionar CI para testes Java, Python e dbt.

---

## Estrutura de diretórios analítica

```
analytics/
├── .streamlit/                  # configuração do Streamlit
├── airflow/
│   ├── dags/
│   │   ├── autostock_diagnostico_dag.py
│   │   └── autostock_pipeline_dag.py
│   ├── config/
│   ├── logs/
│   ├── plugins/
│   ├── Dockerfile
│   └── requirements-airflow.txt
├── dbt_project/
│   ├── models/
│   │   ├── bronze/
│   │   │   └── sources.yml      # declara as tabelas Bronze como fontes (carga feita pelo Python)
│   │   ├── silver/
│   │   └── gold/
│   ├── dbt_project.yml
│   └── profiles.yml
├── extractors/
│   ├── extract_mysql.py         # extração do OLTP e carga Bronze
│   └── extract_fipe.py          # enriquecimento com a API FIPE
├── pipeline/
│   ├── dbt_runner.py            # execução de dbt run / dbt test por ambiente
│   └── pipeline_log.py          # auditoria em audit.pipeline_execution_log
├── sql/                         # scripts de inicialização do MySQL (banco, tabelas e dados de exemplo)
├── .env.example
├── run_pipeline.py              # orquestrador da pipeline
└── app_dashboard.py             # dashboard Streamlit / Plotly
```

As pastas `dbt_project/logs/` e `dbt_project/target/`, os diretórios `__pycache__/` e o arquivo `analytics/.env` são gerados localmente e não são versionados.

A estrutura pode evoluir conforme a decomposição dos componentes, mas a separação de responsabilidades deve ser preservada.

---

## Tecnologias

### Backend

- Java 17
- Spring Boot
- Spring Security
- Spring Data JPA
- Hibernate
- Flyway
- MySQL 8

### Engenharia de Dados

- Python
- PyMySQL
- psycopg2
- Requests
- pandas
- dbt Core
- dbt PostgreSQL
- Apache Airflow
- PostgreSQL 15

### BI e visualização

- Streamlit
- Plotly

### Infraestrutura

- Docker
- Docker Compose
- Docker Desktop
- WSL2

---

## Conclusão

O AutoStock demonstra uma solução integrada que conecta operação, engenharia de dados e análise:

```
aplicação operacional
    → dados transacionais
    → pipeline de dados
    → arquitetura medallion
    → modelos analíticos
    → qualidade e auditoria
    → dashboard para decisão
```

O projeto não se limita à criação de telas ou gráficos. Ele apresenta uma plataforma com separação de responsabilidades, segurança no backend, rastreabilidade operacional, integração com fonte externa, transformação analítica, orquestração e observabilidade.

A execução real validada pelo Airflow e registrada no Data Warehouse comprova que o fluxo foi exercitado em ambiente containerizado, inclusive em cenários nos quais a API FIPE não retornou novos dados.

---

## Autora

**Marinize Santana**: estudante de Análise e Desenvolvimento de Sistemas (ADS) e **Engenheira de Dados em formação**.

[![LinkedIn — Marinize Santana](https://img.shields.io/badge/LinkedIn-Marinize%20Santana-0A66C2?logo=linkedin&logoColor=white)](https://linkedin.com/in/marinize-santana-47bb2b372)
[![Portfólio — Marinize Santana](https://img.shields.io/badge/Portf%C3%B3lio-marinizesantana.com.br-5B4B8A?logo=googlechrome&logoColor=white)](https://marinizesantana.com.br)
