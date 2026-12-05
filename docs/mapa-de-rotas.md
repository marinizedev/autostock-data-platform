# Mapa de rotas do AutoStock

## Experiência pública

| Rota | Acesso | Uso |
| --- | --- | --- |
| `/` e `/index.html` | Público | Página inicial e catálogo de veículos disponíveis |
| `/api/vitrine/veiculos` | Público | Dados necessários ao anúncio; lista apenas veículos `DISPONIVEL` |
| `/login.html` | Público | Entrada da equipe; autenticação direciona para `/gestao.html` |

A vitrine não chama as APIs internas de marca, modelo, inventário, auditoria ou venda. O endpoint público tem um DTO próprio com campos de anúncio e não retorna veículos vendidos ou descontinuados.

## Área autenticada

| Rota | Acesso | Uso |
| --- | --- | --- |
| `/gestao.html` | ADMIN, VENDEDOR ou ANALISTA | Aplicação interna após login |
| `/gestao.html#overview` | ADMIN ou VENDEDOR | Resumo operacional |
| `/gestao.html#showroom` | ADMIN ou VENDEDOR | Prévia interna da vitrine |
| `/gestao.html#inventory` | ADMIN ou VENDEDOR | Gestão do estoque |
| `/api/veiculos/**` | ADMIN ou VENDEDOR | Consulta e operação do estoque |
| `/api/marcas/**` e `/api/modelos/**` | ADMIN ou VENDEDOR para leitura; ADMIN para escrita | Cadastros de apoio |
| `/api/veiculos/{id}/movimentacoes` | ADMIN ou VENDEDOR | Histórico do estoque |
| `/api/veiculos/{id}/venda` | ADMIN ou VENDEDOR | Registro e consulta da venda |
| `/api/auditoria/**` | ADMIN | Trilha de auditoria |
| `/api/me`, `/api/csrf`, `/api/health` | Público, com retorno limitado à sessão atual, token CSRF ou disponibilidade | Inicialização segura da interface |

O ANALISTA entra na área interna e recebe somente o atalho para o painel analítico, sem carregar dados operacionais do MySQL. O painel Streamlit continua sendo um serviço local separado na porta `8501`; não o exponha à internet até integrar sua autenticação à mesma política de acesso.

## Regras de navegação

- A raiz `/` é sempre a experiência pública.
- O envio de login bem-sucedido redireciona para `/gestao.html`.
- A interface pode ocultar ações conforme o perfil, mas a autorização real é aplicada pelo Spring Security nas rotas da API.
- O catálogo público recebe somente veículos disponíveis por `/api/vitrine/veiculos`; os endpoints operacionais exigem a sessão e o perfil apropriado.
