import os
from pathlib import Path
import streamlit as st
import pandas as pd
import psycopg2
import plotly.express as px
import plotly.graph_objects as go
from dotenv import load_dotenv

def formatar_brl_compacto(valor):
    """Formata valores grandes para caberem nos cards do dashboard."""
    valor = float(valor or 0)
    valor_abs = abs(valor)
    sinal = "-" if valor < 0 else ""

    if valor_abs >= 1_000_000:
        return f"{sinal}R$ {valor_abs / 1_000_000:.1f} mi"
    if valor_abs >= 1_000:
        return f"{sinal}R$ {valor_abs / 1_000:.0f} mil"
    return f"{sinal}R$ {valor_abs:,.0f}"

# Configuração da página
st.set_page_config(
    page_title="AutoStock Analytics | DW & FIPE",
    page_icon="🚗",
    layout="wide",
    initial_sidebar_state="expanded"
)

# Carrega variáveis de ambiente
ANALYTICS_DIR = Path(__file__).resolve().parent
load_dotenv(ANALYTICS_DIR / ".env")

# ==========================================
# DESIGN SYSTEM AUTOSTOCK (PETRÓLEO & LIME)
# ==========================================
st.markdown("""
<style>
@import url('https://fonts.googleapis.com/css2?family=DM+Sans:wght@400;500;600;700&family=Manrope:wght@400;500;600;700;800&display=swap');

:root {
    --bg-canvas: #0c1519;        /* Fundo petróleo profundo da aplicação web */
    --bg-card: #142127;          /* Superfície dos cards e tabelas */
    --border-card: rgba(255, 255, 255, 0.08);
    --text-primary: #ffffff;
    --text-muted: #89949a;       /* Cinza suave da web */
    --green-accent: #a6d95b;     /* Verde cítrico / lime oficial */
    --green-dark: #177d68;       /* Verde floresta */
    --orange-accent: #ed9c54;    /* Âmbar de alerta */
    --blue-accent: #38bdf8;
}

html, body, [class*="css"], .stApp {
    font-family: 'DM Sans', sans-serif !important;
    background-color: var(--bg-canvas) !important;
    color: #cbd5e1 !important;
}

h1, h2, h3, h4, .manrope {
    font-family: 'Manrope', sans-serif !important;
    font-weight: 700;
    color: var(--text-primary) !important;
}

/* Hero Banner AutoStock Petróleo */
.hero-card {
    background: linear-gradient(135deg, #0e171c 0%, #142228 50%, #1a2a32 100%);
    border: 1px solid rgba(166, 217, 91, 0.15);
    border-radius: 12px;
    padding: 24px 30px;
    margin-bottom: 24px;
    box-shadow: 0 10px 30px rgba(0, 0, 0, 0.45);
}

.hero-kicker {
    display: inline-flex;
    align-items: center;
    gap: 7px;
    color: var(--green-accent);
    font-size: 10px;
    letter-spacing: 1.5px;
    font-weight: 700;
    text-transform: uppercase;
    margin-bottom: 6px;
}

.hero-kicker i {
    height: 7px;
    width: 7px;
    border-radius: 2px;
    background: var(--green-accent);
    transform: rotate(45deg);
    display: inline-block;
}

.hero-card h1 {
    font-size: 28px;
    letter-spacing: -0.8px;
    margin: 4px 0 6px 0;
    color: #ffffff !important;
}

.hero-card h1 em {
    color: var(--green-accent);
    font-style: normal;
}

.hero-card p {
    color: var(--text-muted);
    font-size: 13px;
    margin: 0;
}

/* Cards de KPIs Customizados (HTML) */
.kpi-container {
    background: var(--bg-card);
    border: 1px solid var(--border-card);
    border-radius: 10px;
    padding: 16px 20px;
    box-shadow: 0 6px 20px rgba(0, 0, 0, 0.25);
    transition: transform 0.15s ease, border-color 0.15s ease;
}

.kpi-container:hover {
    border-color: rgba(166, 217, 91, 0.35);
    transform: translateY(-2px);
}

.kpi-label {
    font-size: 10px;
    font-weight: 700;
    letter-spacing: 1px;
    color: var(--text-muted);
    text-transform: uppercase;
    margin-bottom: 6px;
}

.kpi-value {
    font-family: 'Manrope', sans-serif;
    font-size: 26px;
    font-weight: 800;
    color: #ffffff;
    letter-spacing: -0.6px;
    line-height: 1.1;
}

.kpi-sub {
    font-size: 11px;
    color: #64748b;
    margin-top: 6px;
    display: flex;
    align-items: center;
    gap: 5px;
}

/* Cards automáticos para Métricas Nativas do Streamlit (st.metric) */
[data-testid="stMetric"] {
    background-color: var(--bg-card);
    border: 1px solid var(--border-card);
    border-radius: 10px;
    padding: 14px 18px;
    box-shadow: 0 4px 16px rgba(0, 0, 0, 0.25);
    transition: border-color 0.15s ease, transform 0.15s ease;
}

[data-testid="stMetric"]:hover {
    border-color: rgba(166, 217, 91, 0.35);
    transform: translateY(-2px);
}

[data-testid="stMetricLabel"] p {
    font-size: 10.5px !important;
    font-weight: 700 !important;
    letter-spacing: 0.8px !important;
    color: var(--text-muted) !important;
    text-transform: uppercase !important;
}

[data-testid="stMetricValue"] {
    font-family: 'Manrope', sans-serif !important;
    font-size: 24px !important;
    font-weight: 800 !important;
    color: #ffffff !important;
    letter-spacing: -0.5px !important;
}

/* Sidebar Petróleo */
[data-testid="stSidebar"] {
    background-color: #0c1519 !important;
    border-right: 1px solid var(--border-card);
}

/* Abas com destaque Verde-Limão ativo */
.stTabs [data-baseweb="tab-list"] {
    gap: 8px;
}

.stTabs [data-baseweb="tab"] {
    font-family: 'Manrope', sans-serif;
    font-weight: 600;
    font-size: 13px;
    color: var(--text-muted);
    background: var(--bg-card);
    border-radius: 8px;
    padding: 8px 16px;
    border: 1px solid var(--border-card);
    transition: all 0.2s ease;
}

.stTabs [aria-selected="true"] {
    background: #192a32 !important;
    border-color: var(--green-accent) !important;
    color: #ffffff !important;
}

/* Banners e Alertas com fundo escuro e borda sutil */
[data-testid="stAlert"] {
    background-color: rgba(20, 33, 39, 0.75) !important;
    border-radius: 8px !important;
    border: 1px solid rgba(255, 255, 255, 0.08) !important;
    color: #e2e8f0 !important;
}
</style>
""", unsafe_allow_html=True)

@st.cache_data(ttl=60)
def load_dw_data():
    pg_host = os.getenv("PG_HOST")
    pg_port = os.getenv("PG_PORT")
    pg_database = os.getenv("PG_DATABASE")
    pg_user = os.getenv("PG_USER")
    pg_password = os.getenv("PG_PASSWORD")

    configuracao_pg = {
        "PG_HOST": pg_host,
        "PG_PORT": pg_port,
        "PG_DATABASE": pg_database,
        "PG_USER": pg_user,
        "PG_PASSWORD": pg_password,
    }

    variaveis_ausentes = [
        nome
        for nome, valor in configuracao_pg.items()
        if valor is None or not str(valor).strip()
    ]

    if variaveis_ausentes:
        raise RuntimeError(
            "Variáveis obrigatórias do Data Warehouse não configuradas: "
            + ", ".join(variaveis_ausentes)
        )

    try:
        pg_port_numero = int(pg_port)
    except ValueError as erro:
        raise RuntimeError(
            "A variável PG_PORT precisa conter um número inteiro válido."
        ) from erro

    conn = psycopg2.connect(
        host=pg_host,
        port=pg_port_numero,
        user=pg_user,
        password=pg_password,
        dbname=pg_database,
    )
    
    def table_exists(qualified_name):
        with conn.cursor() as cursor:
            cursor.execute("SELECT to_regclass(%s)", (qualified_name,))
            return cursor.fetchone()[0] is not None

    try:
        with conn.cursor() as cursor:
            cursor.execute("""
                SELECT EXISTS (
                    SELECT 1
                    FROM information_schema.columns
                    WHERE table_schema = 'public_gold'
                      AND table_name = 'dim_veiculo'
                      AND column_name = 'tipo_veiculo'
                )
            """)
            has_vehicle_type = cursor.fetchone()[0]

        vehicle_type_expression = (
            "v.tipo_veiculo" if has_vehicle_type else "NULL::text AS tipo_veiculo"
        )
        query_estoque = f"""
        SELECT 
            v.veiculo_id,
            v.marca_nome,
            v.modelo_nome,
            {vehicle_type_expression},
            v.ano_fabricacao,
            v.cor,
            v.quilometragem,
            v.faixa_quilometragem,
            v.status_veiculo,
            f.preco_anunciado,
            f.preco_fipe,
            f.diferenca_fipe,
            f.percentual_fipe,
            f.classificacao_mercado
        FROM public_gold.fato_estoque_fipe f
        JOIN public_gold.dim_veiculo v ON f.veiculo_id = v.veiculo_id
        ORDER BY f.percentual_fipe ASC;
        """
        df_estoque = pd.read_sql(query_estoque, conn)

        empty_sales = pd.DataFrame(columns=[
            "venda_id", "veiculo_id", "marca_id", "marca_nome", "modelo_id",
            "modelo_nome", "tipo_veiculo", "ano_fabricacao", "cor", "quilometragem",
            "data_venda", "valor_final", "forma_pagamento", "vendedor",
            "registrado_em_epoch_ms", "registrado_em", "extraido_em",
        ])
        sales_model_ready = table_exists("public_gold.fato_vendas")

        if sales_model_ready:
            df_vendas = pd.read_sql("""
                SELECT venda_id, veiculo_id, marca_id, marca_nome, modelo_id,
                    modelo_nome, tipo_veiculo, ano_fabricacao, cor, quilometragem,
                    data_venda, valor_final, forma_pagamento, vendedor,
                    registrado_em_epoch_ms, registrado_em, extraido_em
                FROM public_gold.fato_vendas
                ORDER BY data_venda DESC, venda_id DESC
            """, conn)
        else:
            df_vendas = empty_sales

        empty_movements = pd.DataFrame(columns=[
            "movimentacao_id", "veiculo_id", "marca_nome", "modelo_nome",
            "status_anterior", "status_novo", "ocorrido_em_epoch_ms", "ocorrido_em",
        ])
        movements_model_ready = table_exists(
            "public_gold.fato_movimentacao_estoque"
        )

        if movements_model_ready:
            df_movements = pd.read_sql("""
                SELECT movimentacao_id, veiculo_id, marca_nome, modelo_nome,
                    status_anterior, status_novo, ocorrido_em_epoch_ms, ocorrido_em
                FROM public_gold.fato_movimentacao_estoque
                ORDER BY ocorrido_em DESC
            """, conn)
        else:
            df_movements = empty_movements

        query_audit = """
        SELECT 
            execution_id,
            pipeline_name,
            started_at,
            finished_at,
            status,
            duration_seconds,
            mysql_extracted_count,
            fipe_enriched_count,
            dbt_run_status,
            dbt_test_status
        FROM audit.pipeline_execution_log
        ORDER BY execution_id DESC
        LIMIT 5;
        """
        if table_exists("audit.pipeline_execution_log"):
            df_audit = pd.read_sql(query_audit, conn)
        else:
            df_audit = pd.DataFrame(columns=[
                "execution_id", "pipeline_name", "started_at", "finished_at",
                "status", "duration_seconds", "mysql_extracted_count",
                "fipe_enriched_count", "dbt_run_status", "dbt_test_status",
            ])

        snapshot_model_ready = table_exists("public_gold.fato_snapshot_estoque")
        if snapshot_model_ready:
            df_snapshots = pd.read_sql("""
                SELECT
                    data_snapshot,
                    veiculo_id,
                    marca_nome,
                    modelo_nome,
                    tipo_veiculo,
                    ano_fabricacao,
                    cor,
                    quilometragem,
                    status_veiculo,
                    preco_anunciado,
                    preco_fipe,
                    diferenca_fipe,
                    percentual_fipe,
                    classificacao_mercado
                FROM public_gold.fato_snapshot_estoque
                ORDER BY data_snapshot, veiculo_id
            """, conn)
        else:
            df_snapshots = pd.DataFrame(columns=[
                "data_snapshot", "veiculo_id", "marca_nome", "modelo_nome",
                "tipo_veiculo", "ano_fabricacao", "cor", "quilometragem",
                "status_veiculo", "preco_anunciado", "preco_fipe",
                "diferenca_fipe", "percentual_fipe", "classificacao_mercado",
            ])

        giro_model_ready = table_exists("public_gold.fato_giro_estoque")

        if giro_model_ready:
            df_giro = pd.read_sql("""
                SELECT
                    veiculo_id,
                    marca_nome,
                    modelo_nome,
                    tipo_veiculo,
                    ano_fabricacao,
                    cor,
                    quilometragem,
                    status_veiculo,
                    data_entrada_estoque,
                    entrada_data_estimada,
                    idade_estoque_dias,
                    data_venda,
                    valor_final,
                    preco_anunciado,
                    vendedor,
                    dias_ate_saida_ou_hoje,
                    primeira_disponibilidade_registrada,
                    momento_venda_historico
                FROM public_gold.fato_giro_estoque
                ORDER BY idade_estoque_dias DESC NULLS LAST
            """, conn)
        else:
            df_giro = pd.DataFrame(columns=[
                "veiculo_id", "marca_nome", "modelo_nome", "tipo_veiculo",
                "ano_fabricacao", "cor", "quilometragem", "status_veiculo",
                "data_entrada_estoque", "entrada_data_estimada",
                "idade_estoque_dias", "data_venda", "valor_final",
                "preco_anunciado", "vendedor", "dias_ate_saida_ou_hoje",
                "primeira_disponibilidade_registrada", "momento_venda_historico",
            ])
        
    finally:
        conn.close()
    
    return (
        df_estoque, df_vendas, df_movements, df_audit,
        df_snapshots, df_giro, sales_model_ready,
        movements_model_ready, snapshot_model_ready, giro_model_ready,
    )


# Carregamento dos dados
try:
    (
        df_estoque, df_vendas, df_movements, df_audit,
        df_snapshots, df_giro, sales_model_ready,
        movements_model_ready, snapshot_model_ready, giro_model_ready,
    ) = load_dw_data()
except Exception as e:
    st.error(f"Erro ao conectar com o Data Warehouse: {e}")
    st.stop()

if not df_estoque.empty and df_estoque["tipo_veiculo"].isna().all():
    st.info(
        "O Data Warehouse ainda não recebeu a coluna de tipo de veículo. "
        "Execute a pipeline analítica para atualizar a camada Bronze e os modelos dbt."
    )


# ==========================================
# SIDEBAR
# ==========================================
with st.sidebar:
    st.markdown("""
        <div style="display: flex; align-items: center; gap: 10px; margin-bottom: 25px;">
            <div style="background: #a6d95b; width: 34px; height: 34px; border-radius: 9px; display: grid; place-items: center; font-size: 18px;">
                🚗
            </div>
            <div>
                <h3 style="font-size: 16px; margin: 0; color: #fff;">AutoStock</h3>
                <span style="font-size: 10px; color: #8a9691; text-transform: uppercase; letter-spacing: 1px;">Analytics DW</span>
            </div>
        </div>
    """, unsafe_allow_html=True)
    
    st.markdown("<p style='font-size: 11px; text-transform: uppercase; letter-spacing: 1px; color: #8fa099; font-weight: 700;'>Filtros Globais</p>", unsafe_allow_html=True)
    
    marcas = ["Todas"] + sorted(df_estoque["marca_nome"].unique().tolist())
    marca_selecionada = st.selectbox("Marca", marcas)
    
    status_list = ["Todos"] + sorted(df_estoque["status_veiculo"].unique().tolist())
    status_selecionado = st.selectbox("Status do Veículo", status_list)
    
    if marca_selecionada != "Todas":
        df_filtrado = df_estoque[df_estoque["marca_nome"] == marca_selecionada]
    else:
        df_filtrado = df_estoque.copy()
        
    if status_selecionado != "Todos":
        df_filtrado = df_filtrado[df_filtrado["status_veiculo"] == status_selecionado]
        
    st.markdown("---")
    st.markdown(f"<p style='font-size: 12px; color: #8fa099;'>Registros carregados: <strong>{len(df_filtrado)}</strong></p>", unsafe_allow_html=True)

    st.markdown("<p style='font-size: 11px; text-transform: uppercase; letter-spacing: 1px; color: #8fa099; font-weight: 700;'>Filtros Comerciais</p>", unsafe_allow_html=True)

    if not df_vendas.empty:
        datas_vendas = pd.to_datetime(df_vendas["data_venda"], errors="coerce").dropna()
        data_min_venda = datas_vendas.min().date()
        data_max_venda = datas_vendas.max().date()

        periodo_vendas = st.date_input(
            "Período das vendas",
            value=(data_min_venda, data_max_venda),
            min_value=data_min_venda,
            max_value=data_max_venda,
        )

        vendedores = ["Todos"] + sorted(
            df_vendas["vendedor"].dropna().astype(str).unique().tolist()
        )
        vendedor_selecionado = st.selectbox("Vendedor", vendedores)

        pagamentos = ["Todos"] + sorted(
            df_vendas["forma_pagamento"].dropna().astype(str).unique().tolist()
        )
        pagamento_selecionado = st.selectbox("Forma de pagamento", pagamentos)
    else:
        periodo_vendas = ()
        vendedor_selecionado = "Todos"
        pagamento_selecionado = "Todos"

# ==========================================
# HERO BANNER
# ==========================================
st.markdown("""
    <div class="hero-card">
        <div class="hero-kicker">
            <i></i> Inteligência de Estoque & FIPE
        </div>
        <h1>AutoStock<em>Analytics</em></h1>
        <p>Visão estratégica do estoque, comparação com a Tabela FIPE e acompanhamento de vendas e giro.</p>
    </div>
""", unsafe_allow_html=True)

if not df_audit.empty:
    successful_runs = df_audit[df_audit["status"] == "SUCCESS"]
    if not successful_runs.empty:
        last_update = pd.to_datetime(successful_runs.iloc[0]["finished_at"]).strftime("%d/%m/%Y %H:%M")
        st.caption(f"Última carga analítica concluída: {last_update}")
    else:
        st.caption("Ainda não há uma carga analítica concluída com sucesso registrada no DW.")
else:
    st.caption("Ainda não há execução da pipeline registrada no DW.")


# ==========================================
# CARDS DE MÉTRICAS (KPIs)
# ==========================================
total_veiculos = len(df_filtrado)
total_anunciado = df_filtrado["preco_anunciado"].sum()
df_comparavel = df_filtrado.dropna(subset=["preco_fipe"])
total_fipe = df_comparavel["preco_fipe"].sum()
total_anunciado_comparavel = df_comparavel["preco_anunciado"].sum()
diff_total = total_anunciado_comparavel - total_fipe
pct_diff = (diff_total / total_fipe * 100) if total_fipe > 0 else 0
oportunidades_count = len(df_comparavel[df_comparavel["diferenca_fipe"] < 0])

c1, c2, c3, c4 = st.columns(4)

with c1:
    st.markdown(f"""
        <div class="kpi-container">
            <div class="kpi-label">Veículos Monitorados</div>
            <div class="kpi-value">{total_veiculos}</div>
            <div class="kpi-sub">Total no filtro ativo</div>
        </div>
    """, unsafe_allow_html=True)

with c2:
    st.markdown(f"""
        <div class="kpi-container">
            <div class="kpi-label">Total Anunciado</div>
            <div
                class="kpi-value"
                title="Valor exato: R$ {total_anunciado:,.2f}"
            >
                {formatar_brl_compacto(total_anunciado)}
            </div>
            <div class="kpi-sub">Valor de venda em pátio</div>
        </div>
    """, unsafe_allow_html=True)

with c3:
    st.markdown(f"""
        <div class="kpi-container">
            <div class="kpi-label">Total FIPE Mercado</div>
            <div
                class="kpi-value"
                title="Valor exato: R$ {total_fipe:,.2f}"
            >
                {formatar_brl_compacto(total_fipe)}
            </div>
            <div class="kpi-sub">Benchmark oficial FIPE</div>
        </div>
    """, unsafe_allow_html=True)

with c4:
    cor_diff = "#a6d95b" if diff_total <= 0 else "#f59e0b"
    st.markdown(f"""
        <div class="kpi-container">
            <div class="kpi-label">Diferença anunciada vs. FIPE</div>
            <div class="kpi-value" style="color: {cor_diff};">
                {'+' if diff_total > 0 else ''}{pct_diff:.1f}%
            </div>
            <div class="kpi-sub">
                <strong style="color: #fff;">{oportunidades_count}</strong> abaixo da FIPE · {len(df_comparavel)} com cotação
            </div>
        </div>
    """, unsafe_allow_html=True)

st.write("")


# ==========================================
# ABAS ANALÍTICAS
# ==========================================
aba_mercado, aba_vendas, aba_performance, aba_giro_real, aba_historico, aba_auditoria = st.tabs([
    "📊 Inteligência de Mercado",
    "🚘 Vendas & Giro",
    "🎯 Performance do Estoque",
    "⏱️ Giro Real",
    "📈 Evolução do Estoque",
    "⚙️ Observabilidade & Auditoria DW",
])

with aba_mercado:
    col_g1, col_g2 = st.columns([1.4, 1])

    with col_g1:
        st.markdown("<h4 style='font-size: 14px; margin-bottom: 8px;'>Média por Modelo: Anunciado vs. FIPE</h4>", unsafe_allow_html=True)
        
        df_modelo = (
            df_filtrado.dropna(subset=["preco_fipe"])
            .groupby("modelo_nome")[["preco_anunciado", "preco_fipe"]]
            .mean()
            .reset_index()
            .sort_values(by="preco_anunciado", ascending=False)
        )

        fig_bar = go.Figure()
        fig_bar.add_trace(go.Bar(
            name='Preço Anunciado (Médio)',
            x=df_modelo['modelo_nome'],
            y=df_modelo['preco_anunciado'],
            marker_color='#38bdf8'
        ))
        fig_bar.add_trace(go.Bar(
            name='Preço FIPE (Médio)',
            x=df_modelo['modelo_nome'],
            y=df_modelo['preco_fipe'],
            marker_color='#a6d95b'
        ))
        fig_bar.update_layout(
            barmode='group',
            plot_bgcolor='rgba(0,0,0,0)',
            paper_bgcolor='rgba(0,0,0,0)',
            margin=dict(l=10, r=10, t=10, b=50),
            legend=dict(orientation="h", yanchor="top", y=-0.25, xanchor="center", x=0.5, font=dict(color="#cdd7d2")),
            font=dict(family="DM Sans", size=11, color="#8fa099"),
            yaxis=dict(gridcolor='rgba(255,255,255,0.06)', title="Valor Médio (R$)", title_font=dict(color="#cdd7d2")),
            xaxis=dict(tickangle=-25, tickfont=dict(color="#cdd7d2", size=11))
        )
        col_g1.plotly_chart(fig_bar, use_container_width=True)

    with col_g2:
        st.markdown("<h4 style='font-size: 14px; margin-bottom: 8px;'>Distribuição por Status de Estoque</h4>", unsafe_allow_html=True)
        status_counts = df_filtrado["status_veiculo"].value_counts().reset_index()
        status_counts.columns = ["Status", "Qtd"]
        
        fig_donut = px.pie(
            status_counts,
            names="Status",
            values="Qtd",
            hole=0.6,
            color="Status",
            color_discrete_map={
                "DISPONIVEL": "#a6d95b",
                "VENDIDO": "#f59e0b",
                "DESCONTINUADO": "#475569"
            }
        )
        fig_donut.update_traces(
            marker=dict(line=dict(color='#0b0f19', width=3))
        )
        fig_donut.update_layout(
            plot_bgcolor='rgba(0,0,0,0)',
            paper_bgcolor='rgba(0,0,0,0)',
            margin=dict(l=10, r=10, t=10, b=25),
            legend=dict(orientation="h", yanchor="top", y=-0.15, xanchor="center", x=0.5, font=dict(color="#cdd7d2")),
            font=dict(family="DM Sans", size=11, color="#8fa099")
        )
        col_g2.plotly_chart(fig_donut, use_container_width=True)

    # Tabela detalhada
    st.markdown("<h4 style='font-size: 15px; margin-top: 15px;'>📋 Tabela Consolidada (Camada Gold)</h4>", unsafe_allow_html=True)
    
    df_view = df_filtrado[[
        "marca_nome", "modelo_nome", "tipo_veiculo", "ano_fabricacao", "cor", "faixa_quilometragem",
        "status_veiculo", "preco_anunciado", "preco_fipe", "diferenca_fipe", "percentual_fipe"
    ]].copy()
    
    df_view.columns = [
        "Marca", "Modelo", "Tipo", "Ano", "Cor", "Faixa KM", "Status",
        "Preço Anunciado", "Preço FIPE", "Dif. FIPE", "% FIPE"
    ]
    
    st.dataframe(
        df_view.style.format({
            "Preço Anunciado": "R$ {:,.2f}",
            "Preço FIPE": "R$ {:,.2f}",
            "Dif. FIPE": "R$ {:,.2f}",
            "% FIPE": "{:.1f}%",
        }),
        use_container_width=True,
        height=320
    )

with aba_vendas:
    st.markdown("<h3>Vendas realizadas e movimentação do pátio</h3>", unsafe_allow_html=True)
    st.caption("Indicadores calculados com registros operacionais do OLTP, sem dados pessoais de clientes.")
    st.caption(
        "O filtro de status da sidebar não é aplicado às vendas, pois esta aba representa "
        "eventos históricos de venda; os filtros comerciais abaixo são específicos desta análise."
    )

    if not sales_model_ready or not movements_model_ready:
        st.warning("Os fatos analíticos de vendas e movimentações ainda não foram materializados. Execute a pipeline para atualizar Bronze, Silver e Gold.")

    df_vendas_filtradas = df_vendas.copy()

    if marca_selecionada != "Todas" and not df_vendas_filtradas.empty:
        df_vendas_filtradas = df_vendas_filtradas[
            df_vendas_filtradas["marca_nome"] == marca_selecionada
        ]

    if vendedor_selecionado != "Todos" and not df_vendas_filtradas.empty:
        df_vendas_filtradas = df_vendas_filtradas[
            df_vendas_filtradas["vendedor"] == vendedor_selecionado
        ]

    if pagamento_selecionado != "Todos" and not df_vendas_filtradas.empty:
        df_vendas_filtradas = df_vendas_filtradas[
            df_vendas_filtradas["forma_pagamento"] == pagamento_selecionado
        ]

    if periodo_vendas and not df_vendas_filtradas.empty:
        df_vendas_filtradas["data_venda"] = pd.to_datetime(
            df_vendas_filtradas["data_venda"], errors="coerce"
        )

        if isinstance(periodo_vendas, (tuple, list)) and len(periodo_vendas) == 2:
            data_inicio, data_fim = periodo_vendas
        else:
            data_inicio = data_fim = periodo_vendas

        df_vendas_filtradas = df_vendas_filtradas[
            (df_vendas_filtradas["data_venda"].dt.date >= data_inicio)
            & (df_vendas_filtradas["data_venda"].dt.date <= data_fim)
        ].copy()

    sale_count = len(df_vendas_filtradas)

    sale_revenue = (
        float(df_vendas_filtradas["valor_final"].sum())
        if sale_count else 0
    )

    sale_average = sale_revenue / sale_count if sale_count else 0

    seller_count = (
        df_vendas_filtradas["vendedor"].nunique()
        if sale_count else 0
    )

    highest_sale = (
        float(df_vendas_filtradas["valor_final"].max())
        if sale_count else 0
    )

    sale_kpis = st.columns(5)

    sale_kpis[0].metric(
        "Vendas realizadas",
        f"{sale_count:,}"
    )

    sale_kpis[1].metric(
        "Receita realizada",
        formatar_brl_compacto(sale_revenue),
        help=f"Valor exato: R$ {sale_revenue:,.2f}",
    )

    sale_kpis[2].metric(
        "Ticket médio",
        formatar_brl_compacto(sale_average),
        help=f"Valor exato: R$ {sale_average:,.2f}",
    )

    sale_kpis[3].metric(
        "Vendedores envolvidos",
        f"{seller_count:,}"
    )

    sale_kpis[4].metric(
        "Maior venda",
        formatar_brl_compacto(highest_sale),
        help=f"Valor exato: R$ {highest_sale:,.2f}",
    )

    if df_vendas_filtradas.empty:
        st.info("Nenhuma venda registrada para os filtros selecionados.")
    else:
        df_vendas_filtradas["mes_venda"] = (
            pd.to_datetime(df_vendas_filtradas["data_venda"])
            .dt.to_period("M")
            .astype(str)
        )

        receita_mensal = (
            df_vendas_filtradas
            .groupby("mes_venda", as_index=False)
            .agg(
                receita=("valor_final", "sum"),
                quantidade=("venda_id", "count"),
            )
            .sort_values("mes_venda")
        )

        st.markdown("#### Evolução mensal da receita")

        col_revenue, col_quantity = st.columns([1.5, 1])

        with col_revenue:
            revenue_figure = px.bar(
                receita_mensal,
                x="mes_venda",
                y="receita",
                labels={
                    "mes_venda": "Mês",
                    "receita": "Receita realizada (R$)",
                },
                color_discrete_sequence=["#a6d95b"],
            )

            revenue_figure.update_layout(
                plot_bgcolor="rgba(0,0,0,0)",
                paper_bgcolor="rgba(0,0,0,0)",
                font=dict(color="#8fa099"),
                yaxis=dict(gridcolor="rgba(255,255,255,.07)"),
            )

            st.plotly_chart(
                revenue_figure,
                use_container_width=True,
            )

        with col_quantity:
            quantity_figure = px.bar(
                receita_mensal,
                x="mes_venda",
                y="quantidade",
                labels={
                    "mes_venda": "Mês",
                    "quantidade": "Veículos vendidos",
                },
                color_discrete_sequence=["#38bdf8"],
            )

            quantity_figure.update_layout(
                plot_bgcolor="rgba(0,0,0,0)",
                paper_bgcolor="rgba(0,0,0,0)",
                font=dict(color="#8fa099"),
                yaxis=dict(gridcolor="rgba(255,255,255,.07)"),
            )

            st.plotly_chart(
                quantity_figure,
                use_container_width=True,
            )

        col_sellers, col_brands = st.columns(2)

        ranking_vendedores = (
            df_vendas_filtradas
            .groupby("vendedor", as_index=False)
            .agg(
                vendas=("venda_id", "count"),
                receita=("valor_final", "sum"),
            )
            .sort_values("receita", ascending=False)
        )

        with col_sellers:
            st.markdown("#### Ranking de vendedores")

            seller_figure = px.bar(
                ranking_vendedores,
                x="receita",
                y="vendedor",
                orientation="h",
                text="vendas",
                labels={
                    "receita": "Receita realizada (R$)",
                    "vendedor": "Vendedor",
                    "vendas": "Vendas",
                },
                color_discrete_sequence=["#a6d95b"],
            )

            seller_figure.update_layout(
                plot_bgcolor="rgba(0,0,0,0)",
                paper_bgcolor="rgba(0,0,0,0)",
                font=dict(color="#8fa099"),
                yaxis=dict(gridcolor="rgba(255,255,255,.07)"),
            )

            st.plotly_chart(
                seller_figure,
                use_container_width=True,
            )

        ranking_marcas = (
            df_vendas_filtradas
            .groupby("marca_nome", as_index=False)
            .agg(
                vendas=("venda_id", "count"),
                receita=("valor_final", "sum"),
            )
            .sort_values("receita", ascending=False)
        )

        ranking_modelos = (
            df_vendas_filtradas
            .groupby(["marca_nome", "modelo_nome"], as_index=False)
            .agg(
                vendas=("venda_id", "count"),
                receita=("valor_final", "sum"),
            )
            .sort_values("receita", ascending=False)
            .head(10)
        )
        ranking_modelos["modelo_label"] = (
            ranking_modelos["marca_nome"] + " " + ranking_modelos["modelo_nome"]
        )

        col_models, col_payments = st.columns(2)

        with col_models:
            st.markdown("#### Modelos com maior receita")
            model_figure = px.bar(
                ranking_modelos.sort_values("receita"),
                x="receita",
                y="modelo_label",
                orientation="h",
                text="vendas",
                labels={
                    "receita": "Receita realizada (R$)",
                    "modelo_label": "Modelo",
                    "vendas": "Vendas",
                },
                color_discrete_sequence=["#818cf8"],
            )
            model_figure.update_layout(
                plot_bgcolor="rgba(0,0,0,0)",
                paper_bgcolor="rgba(0,0,0,0)",
                font=dict(color="#8fa099"),
                yaxis=dict(gridcolor="rgba(255,255,255,.07)"),
            )
            st.plotly_chart(model_figure, use_container_width=True)

        pagamentos_resumo = (
            df_vendas_filtradas
            .groupby("forma_pagamento", as_index=False)
            .agg(
                vendas=("venda_id", "count"),
                receita=("valor_final", "sum"),
            )
            .sort_values("receita", ascending=False)
        )

        with col_payments:
            st.markdown("#### Receita por forma de pagamento")
            payment_figure = px.pie(
                pagamentos_resumo,
                names="forma_pagamento",
                values="receita",
                hole=0.58,
                color_discrete_sequence=["#a6d95b", "#38bdf8", "#818cf8", "#f59e0b", "#f472b6"],
            )
            payment_figure.update_traces(
                marker=dict(line=dict(color="#0b0f19", width=3))
            )
            payment_figure.update_layout(
                plot_bgcolor="rgba(0,0,0,0)",
                paper_bgcolor="rgba(0,0,0,0)",
                font=dict(color="#8fa099"),
            )
            st.plotly_chart(payment_figure, use_container_width=True)

        with col_brands:
            st.markdown("#### Receita por marca")

            brand_figure = px.bar(
                ranking_marcas,
                x="marca_nome",
                y="receita",
                text="vendas",
                labels={
                    "marca_nome": "Marca",
                    "receita": "Receita realizada (R$)",
                    "vendas": "Vendas",
                },
                color_discrete_sequence=["#38bdf8"],
            )

            brand_figure.update_layout(
                plot_bgcolor="rgba(0,0,0,0)",
                paper_bgcolor="rgba(0,0,0,0)",
                font=dict(color="#8fa099"),
                yaxis=dict(gridcolor="rgba(255,255,255,.07)"),
            )

            st.plotly_chart(
                brand_figure,
                use_container_width=True,
            )

        st.markdown("#### Vendas realizadas")

        sales_view = df_vendas_filtradas[
            [
                "data_venda",
                "marca_nome",
                "modelo_nome",
                "tipo_veiculo",
                "ano_fabricacao",
                "valor_final",
                "forma_pagamento",
                "vendedor",
            ]
        ].copy()

        sales_view.columns = [
            "Data",
            "Marca",
            "Modelo",
            "Tipo",
            "Ano",
            "Valor realizado",
            "Pagamento",
            "Vendedor",
        ]

        st.dataframe(
            sales_view.style.format(
                {"Valor realizado": "R$ {:,.2f}"}
            ),
            use_container_width=True,
            hide_index=True,
        )
        
    st.markdown("#### Histórico de movimentações de estoque")
    df_movements_filtradas = df_movements.copy()

    if marca_selecionada != "Todas" and not df_movements_filtradas.empty:
        df_movements_filtradas = df_movements_filtradas[
            df_movements_filtradas["marca_nome"] == marca_selecionada
        ]

    if status_selecionado != "Todos" and not df_movements_filtradas.empty:
        df_movements_filtradas = df_movements_filtradas[
            df_movements_filtradas["status_novo"] == status_selecionado
        ]

    if df_movements_filtradas.empty:
        st.info("Nenhuma movimentação encontrada para os filtros selecionados.")
    else:
        movement_summary = (
            df_movements_filtradas.assign(
                transicao=df_movements["status_anterior"].fillna("CADASTRO INICIAL")
                + " → " + df_movements["status_novo"]
            )
            .groupby("transicao", as_index=False)
            .agg(quantidade=("movimentacao_id", "count"))
            .sort_values("quantidade", ascending=False)
        )
        movement_figure = px.bar(
            movement_summary, x="transicao", y="quantidade",
            labels={"transicao": "Mudança de situação", "quantidade": "Movimentações"},
            color_discrete_sequence=["#a6d95b"],
        )
        movement_figure.update_layout(
            plot_bgcolor="rgba(0,0,0,0)", paper_bgcolor="rgba(0,0,0,0)",
            font=dict(color="#8fa099"), yaxis=dict(gridcolor="rgba(255,255,255,.07)"),
        )
        st.plotly_chart(movement_figure, use_container_width=True)
        movement_view = df_movements_filtradas[[
            "ocorrido_em", "marca_nome", "modelo_nome", "status_anterior", "status_novo",
        ]].copy()
        movement_view["status_anterior"] = movement_view["status_anterior"].fillna("Cadastro inicial")
        movement_view.columns = ["Data e hora", "Marca", "Modelo", "Situação anterior", "Situação nova"]
        st.dataframe(movement_view, use_container_width=True, hide_index=True)

with aba_performance:
    st.markdown("<h3>Performance e oportunidades do estoque</h3>", unsafe_allow_html=True)
    st.caption(
        "Indicadores calculados sobre o estoque atual, a referência FIPE e as fotografias históricas."
    )

    if df_estoque.empty:
        st.info("Nenhum veículo disponível para análise.")
    else:
        df_performance = df_filtrado.copy()

        df_performance["disponivel"] = (
            df_performance["status_veiculo"] == "DISPONIVEL"
        )
        df_performance["com_fipe"] = df_performance["preco_fipe"].notna()
        df_performance["abaixo_fipe"] = (
            df_performance["com_fipe"]
            & (df_performance["diferenca_fipe"] < 0)
        )
        df_performance["valor_disponivel"] = df_performance[
            "preco_anunciado"
        ].where(df_performance["disponivel"], 0)
        df_performance["oportunidade_valor"] = df_performance[
            "diferenca_fipe"
        ].where(df_performance["abaixo_fipe"], 0).abs()

        disponiveis = df_performance[df_performance["disponivel"]].copy()
        vendidos = df_performance[
            df_performance["status_veiculo"] == "VENDIDO"
        ].copy()

        total_operacional = len(disponiveis) + len(vendidos)
        taxa_conversao = (
            len(vendidos) / total_operacional * 100
            if total_operacional else 0
        )
        valor_parado = float(disponiveis["preco_anunciado"].sum())
        abaixo_fipe_count = int(disponiveis["abaixo_fipe"].sum())
        sem_fipe_count = int(
            (disponiveis["preco_fipe"].isna()).sum()
        )

        p1, p2, p3, p4, p5 = st.columns(5)
        p1.metric("Disponíveis", f"{len(disponiveis):,}")
        p2.metric(
            "Valor parado",
            formatar_brl_compacto(valor_parado),
            help=f"Valor exato: R$ {valor_parado:,.2f}",
        )
        p3.metric("Abaixo da FIPE", f"{abaixo_fipe_count:,}")
        p4.metric("Sem cotação FIPE", f"{sem_fipe_count:,}")
        p5.metric(
            "Proporção vendida da carteira",
            f"{taxa_conversao:.1f}%",
            help=(
                "Percentual de veículos vendidos sobre a carteira operacional "
                "conhecida: vendidos / (vendidos + disponíveis). "
                "Não representa conversão comercial por período."
            ),
        )

        st.markdown("#### Oportunidades abaixo da FIPE")

        oportunidades = disponiveis[
            disponiveis["abaixo_fipe"]
        ][[
            "veiculo_id",
            "marca_nome",
            "modelo_nome",
            "tipo_veiculo",
            "ano_fabricacao",
            "quilometragem",
            "preco_anunciado",
            "preco_fipe",
            "diferenca_fipe",
            "percentual_fipe",
        ]].copy()

        if oportunidades.empty:
            st.info("Nenhum veículo disponível está abaixo da FIPE.")
        else:
            oportunidades = oportunidades.sort_values(
                "diferenca_fipe", ascending=True
            )
            oportunidades.columns = [
                "ID",
                "Marca",
                "Modelo",
                "Tipo",
                "Ano",
                "Quilometragem",
                "Preço anunciado",
                "Preço FIPE",
                "Diferença FIPE",
                "% FIPE",
            ]
            st.dataframe(
                oportunidades.style.format({
                    "Preço anunciado": "R$ {:,.2f}",
                    "Preço FIPE": "R$ {:,.2f}",
                    "Diferença FIPE": "R$ {:,.2f}",
                    "% FIPE": "{:.1f}%",
                }),
                use_container_width=True,
                hide_index=True,
            )

        st.markdown("#### Curva ABC do valor disponível")

        abc = disponiveis[[
            "veiculo_id",
            "marca_nome",
            "modelo_nome",
            "preco_anunciado",
        ]].copy()

        if abc.empty:
            st.info("Não há veículos disponíveis para classificar.")
        else:
            abc = abc.sort_values(
                "preco_anunciado", ascending=False
            ).reset_index(drop=True)
            abc["valor_acumulado"] = abc["preco_anunciado"].cumsum()
            total_abc = abc["preco_anunciado"].sum()
            abc["percentual_acumulado"] = (
                abc["valor_acumulado"] / total_abc * 100
                if total_abc else 0
            )
            abc["classe_abc"] = pd.cut(
                abc["percentual_acumulado"],
                bins=[0, 80, 95, 100.01],
                labels=["A", "B", "C"],
                include_lowest=True,
            )

            col_abc_chart, col_abc_table = st.columns([1.2, 1])

            with col_abc_chart:
                abc_resumo = (
                    abc.groupby("classe_abc", observed=False, as_index=False)
                    .agg(valor=("preco_anunciado", "sum"), itens=("veiculo_id", "count"))
                )
                abc_resumo["classe_abc"] = abc_resumo["classe_abc"].astype(str)
                abc_figure = px.bar(
                    abc_resumo,
                    x="classe_abc",
                    y="valor",
                    text="itens",
                    labels={
                        "classe_abc": "Classe",
                        "valor": "Valor disponível (R$)",
                        "itens": "Veículos",
                    },
                    color="classe_abc",
                    color_discrete_map={
                        "A": "#a6d95b",
                        "B": "#38bdf8",
                        "C": "#818cf8",
                    },
                )
                abc_figure.update_layout(
                    plot_bgcolor="rgba(0,0,0,0)",
                    paper_bgcolor="rgba(0,0,0,0)",
                    font=dict(color="#8fa099"),
                    showlegend=False,
                    yaxis=dict(gridcolor="rgba(255,255,255,.07)"),
                )
                st.plotly_chart(abc_figure, use_container_width=True)

            with col_abc_table:
                abc_view = abc[[
                    "marca_nome",
                    "modelo_nome",
                    "preco_anunciado",
                    "percentual_acumulado",
                    "classe_abc",
                ]].copy()
                abc_view.columns = [
                    "Marca",
                    "Modelo",
                    "Preço anunciado",
                    "% acumulado",
                    "Classe",
                ]
                st.dataframe(
                    abc_view.style.format({
                        "Preço anunciado": "R$ {:,.2f}",
                        "% acumulado": "{:.1f}%",
                    }),
                    use_container_width=True,
                    hide_index=True,
                )

        st.markdown("#### Datas registradas como disponível")
        st.caption(
            "A quantidade representa datas distintas com snapshot em que o veículo apareceu como disponível. "
            "Não equivale necessariamente a dias corridos quando existem lacunas entre as cargas."
        )

        if df_snapshots.empty:
            st.info("Ainda não há histórico suficiente para calcular este indicador.")
        else:
            dias_monitorados = (
                df_snapshots[df_snapshots["status_veiculo"] == "DISPONIVEL"]
                .groupby(
                    ["veiculo_id", "marca_nome", "modelo_nome"],
                    as_index=False,
                )
                .agg(
                    dias_monitorados=("data_snapshot", "nunique"),
                    ultima_fotografia=("data_snapshot", "max"),
                )
                .sort_values(
                    ["dias_monitorados", "ultima_fotografia"],
                    ascending=[False, True],
                )
                .head(15)
            )

            if dias_monitorados.empty:
                st.info("Nenhum veículo disponível encontrado no histórico.")
            else:
                dias_monitorados.columns = [
                    "ID",
                    "Marca",
                    "Modelo",
                    "Datas registradas disponível",
                    "Última fotografia",
                ]
                st.dataframe(
                    dias_monitorados,
                    use_container_width=True,
                    hide_index=True,
                )

with aba_giro_real:
    st.markdown("<h3>Giro real e permanência no estoque</h3>", unsafe_allow_html=True)
    st.caption(
        "Tempo calculado a partir da data de entrada registrada no OLTP."
    )

    if not giro_model_ready or df_giro.empty:
        st.info("O fato de giro ainda não está disponível. Execute a pipeline analítica.")
    else:
        df_giro_view = df_giro.copy()

        # Enriquecimento visual com a camada FIPE.
        # O giro continua funcionando mesmo quando a FIPE está indisponível.
        colunas_fipe = [
            "veiculo_id",
            "preco_fipe",
            "diferenca_fipe",
            "percentual_fipe",
            "classificacao_mercado",
        ]

        df_giro_view = df_giro_view.merge(
            df_estoque[colunas_fipe],
            on="veiculo_id",
            how="left",
        )
        
        # Respeita o filtro global de marca já existente no dashboard.
        if marca_selecionada != "Todas":
            df_giro_view = df_giro_view[
                df_giro_view["marca_nome"] == marca_selecionada
            ].copy()

        if status_selecionado != "Todos":
            df_giro_view = df_giro_view[
                df_giro_view["status_veiculo"] == status_selecionado
            ].copy()

        somente_vendidos = status_selecionado == "VENDIDO"

        disponiveis_giro = df_giro_view[
            df_giro_view["status_veiculo"] == "DISPONIVEL"
        ].copy()
        vendidos_giro = df_giro_view[
            df_giro_view["status_veiculo"] == "VENDIDO"
        ].copy()

        if disponiveis_giro.empty:
            st.info(
                "Nenhum veículo disponível para o filtro selecionado. "
                "Escolha “Todos” ou “DISPONIVEL” em Status do Veículo "
                "para ver a análise de idade, permanência e prioridade do estoque."
            )

        disponiveis_giro["idade_estoque_dias"] = pd.to_numeric(
            disponiveis_giro["idade_estoque_dias"],
            errors="coerce",
        )

        def classificar_urgencia(dias):
            if pd.isna(dias):
                return "Sem classificação"
            if dias <= 60:
                return "Estoque saudável"
            if dias <= 90:
                return "Atenção"
            if dias <= 180:
                return "Crítico"
            return "Urgente"

        def recomendar_acao(linha):
            faixa = linha["faixa_urgencia"]
            possui_fipe = pd.notna(linha.get("preco_fipe"))
            abaixo_fipe = (
                possui_fipe
                and pd.notna(linha.get("diferenca_fipe"))
                and linha["diferenca_fipe"] < 0
            )
            acima_fipe = (
                possui_fipe
                and pd.notna(linha.get("diferenca_fipe"))
                and linha["diferenca_fipe"] > 0
            )

            if faixa == "Estoque saudável":
                return "Acompanhar normalmente"
            if faixa == "Atenção":
                return "Revisar divulgação e preço"
            if faixa == "Crítico" and not possui_fipe:
                return "Plano comercial e cotação FIPE manual"
            if faixa == "Crítico" and acima_fipe:
                return "Revisar preço e criar campanha"
            if faixa == "Crítico" and abaixo_fipe:
                return "Reforçar divulgação e negociação"
            if faixa == "Urgente" and not possui_fipe:
                return "Ação imediata e cotação FIPE manual"
            if faixa == "Urgente" and acima_fipe:
                return "Avaliar desconto ou saída estratégica"
            if faixa == "Urgente" and abaixo_fipe:
                return "Campanha imediata e negociação"
            return "Revisar comercialmente"

        disponiveis_giro["faixa_urgencia"] = disponiveis_giro[
            "idade_estoque_dias"
        ].apply(classificar_urgencia)

        disponiveis_giro["acao_recomendada"] = disponiveis_giro.apply(
            recomendar_acao,
            axis=1,
        )

        ordem_urgencia = [
            "Urgente",
            "Crítico",
            "Atenção",
            "Estoque saudável",
        ]

        idades_disponiveis = pd.to_numeric(
            disponiveis_giro["idade_estoque_dias"],
            errors="coerce",
        ).dropna()
        tempos_venda = pd.to_numeric(
            vendidos_giro["dias_ate_saida_ou_hoje"],
            errors="coerce",
        ).dropna()

        idade_media = float(idades_disponiveis.mean()) if not idades_disponiveis.empty else 0
        idade_mediana = float(idades_disponiveis.median()) if not idades_disponiveis.empty else 0
        maior_idade = int(idades_disponiveis.max()) if not idades_disponiveis.empty else 0
        media_ate_venda = float(tempos_venda.mean()) if not tempos_venda.empty else 0

        disponiveis_giro["preco_anunciado"] = pd.to_numeric(
            disponiveis_giro["preco_anunciado"],
            errors="coerce",
        ).fillna(0)

        valor_90_plus = float(
            disponiveis_giro.loc[
                disponiveis_giro["idade_estoque_dias"] > 90,
                "preco_anunciado",
            ].sum()
        )

        datas_estimadas_disponiveis = int(
            disponiveis_giro["entrada_data_estimada"].fillna(False).sum()
        )

        veiculos_criticos = int(
            disponiveis_giro["faixa_urgencia"].isin(["Crítico", "Urgente"]).sum()
        )

        valor_critico = float(
            disponiveis_giro.loc[
                disponiveis_giro["faixa_urgencia"].isin(["Crítico", "Urgente"]),
                "preco_anunciado",
            ].sum()
        )

        veiculos_urgentes = int(
            (disponiveis_giro["faixa_urgencia"] == "Urgente").sum()
        )

        datas_estimadas_criticas = int(
            disponiveis_giro.loc[
                disponiveis_giro["faixa_urgencia"].isin(["Crítico", "Urgente"]),
                "entrada_data_estimada",
            ].fillna(False).sum()
        )

        g1, g2, g3, g4, g5 = st.columns(5)
        g1.metric("Idade média disponível", f"{idade_media:.0f} dias")
        g2.metric("Idade mediana", f"{idade_mediana:.0f} dias")
        g3.metric("Mais antigo disponível", f"{maior_idade:,} dias")
        g4.metric("Média até a venda", f"{media_ate_venda:.0f} dias")
        g5.metric(
            "Valor acima de 90 dias",
            formatar_brl_compacto(valor_90_plus),
            help=f"Valor exato: R$ {valor_90_plus:,.2f}",
        )

        st.markdown("#### Prioridade comercial")

        q1, q2, q3, q4 = st.columns(4)
        q1.metric("Críticos + urgentes", f"{veiculos_criticos:,}")
        q2.metric(
            "Valor em risco operacional",
            formatar_brl_compacto(valor_critico),
            help=f"Valor exato: R$ {valor_critico:,.2f}",
        )
        q3.metric("Urgentes acima de 180 dias", f"{veiculos_urgentes:,}")
        q4.metric("Datas estimadas no risco", f"{datas_estimadas_criticas:,}")

        st.markdown("#### Resumo executivo")

        disponiveis_com_fipe = disponiveis_giro["preco_fipe"].notna().sum()
        total_disponiveis = len(disponiveis_giro)
        cobertura_fipe_giro = (
            disponiveis_com_fipe / total_disponiveis * 100
            if total_disponiveis else 0
        )

        disponiveis_com_idade = disponiveis_giro[
            disponiveis_giro["idade_estoque_dias"].notna()
        ].copy()

        if disponiveis_com_idade.empty:
            descricao_mais_antigo = (
                "nenhum veículo com idade de estoque calculável"
            )
            idade_mais_antigo = 0
        else:
            veiculo_mais_antigo = disponiveis_com_idade.loc[
                disponiveis_com_idade["idade_estoque_dias"].idxmax()
            ]

            descricao_mais_antigo = (
                f"{veiculo_mais_antigo['marca_nome']} "
                f"{veiculo_mais_antigo['modelo_nome']} "
                f"(ID {int(veiculo_mais_antigo['veiculo_id'])})"
            )

            idade_mais_antigo = int(
                veiculo_mais_antigo["idade_estoque_dias"]
            )

        if veiculos_criticos:
            texto_risco = (
                f"Há **{veiculos_criticos} veículo(s)** em situação crítica ou urgente, "
                f"representando **{formatar_brl_compacto(valor_critico)}** em valor anunciado. "
            )
        else:
            texto_risco = (
                "Não há veículos em situação crítica ou urgente no estoque disponível. "
            )

        if idade_mais_antigo == 0 and disponiveis_com_idade.empty:
            texto_urgencia = (
                "Não foi possível identificar o veículo mais antigo porque "
                "as idades de estoque disponíveis ainda não são calculáveis. "
            )
        elif veiculos_urgentes:
            texto_urgencia = (
                f"O veículo mais antigo é **{descricao_mais_antigo}**, "
                f"com **{idade_mais_antigo} dias** de permanência, e exige atenção imediata. "
            )
        else:
            texto_urgencia = (
                f"O veículo mais antigo é **{descricao_mais_antigo}**, "
                f"com **{idade_mais_antigo} dias** de permanência. "
            )

        if cobertura_fipe_giro >= 80:
            texto_fipe = (
                f"A cobertura FIPE do estoque disponível é de **{cobertura_fipe_giro:.1f}%**, "
                "permitindo combinar idade e referência de mercado."
            )
        elif cobertura_fipe_giro > 0:
            texto_fipe = (
                f"A cobertura FIPE do estoque disponível é de **{cobertura_fipe_giro:.1f}%**. "
                "Os veículos sem cotação devem ser avaliados manualmente."
            )
        else:
            texto_fipe = (
                "Não há cotação FIPE disponível para o estoque atual; "
                "a análise de idade continua válida, mas a comparação de mercado fica pendente."
            )

        st.info(
            texto_risco + texto_urgencia + texto_fipe
        )

        if datas_estimadas_disponiveis:
            st.warning(
                f"{datas_estimadas_disponiveis} veículo(s) disponível(is) usam data de entrada estimada. "
                "Os indicadores serão mais precisos conforme novos cadastros receberem datas reais."
            )
        else:
            st.success("Todos os veículos disponíveis possuem data de entrada confirmada.")

        st.markdown("#### Distribuição da idade do estoque disponível")

        if idades_disponiveis.empty:
            st.info("Nenhum veículo disponível para calcular a distribuição.")
        else:
            faixas = pd.cut(
                disponiveis_giro["idade_estoque_dias"],
                bins=[-1, 30, 60, 90, 180, float("inf")],
                labels=["0–30 dias", "31–60 dias", "61–90 dias", "91–180 dias", "181+ dias"],
            )

            distribuicao_idade = (
                disponiveis_giro.assign(faixa_idade=faixas)
                .groupby("faixa_idade", observed=False, as_index=False)
                .agg(
                    veiculos=("veiculo_id", "count"),
                )
            )

            idade_figure = px.bar(
                distribuicao_idade,
                x="faixa_idade",
                y="veiculos",
                text="veiculos",
                labels={
                    "faixa_idade": "Permanência desde a entrada",
                    "veiculos": "Veículos disponíveis",
                },
                color="faixa_idade",
                color_discrete_sequence=["#a6d95b", "#38bdf8", "#818cf8", "#f59e0b", "#f472b6"],
            )
            idade_figure.update_layout(
                plot_bgcolor="rgba(0,0,0,0)",
                paper_bgcolor="rgba(0,0,0,0)",
                font=dict(color="#8fa099"),
                showlegend=False,
                yaxis=dict(gridcolor="rgba(255,255,255,.07)"),
            )
            st.plotly_chart(idade_figure, use_container_width=True)

        st.markdown("#### Distribuição por prioridade comercial")

        prioridade_resumo = (
            disponiveis_giro
            .groupby("faixa_urgencia", as_index=False)
            .agg(
                veiculos=("veiculo_id", "count"),
                valor=("preco_anunciado", "sum"),
            )
        )

        prioridade_resumo["faixa_urgencia"] = pd.Categorical(
            prioridade_resumo["faixa_urgencia"],
            categories=ordem_urgencia,
            ordered=True,
        )
        prioridade_resumo = prioridade_resumo.sort_values("faixa_urgencia")

        prioridade_figure = px.bar(
            prioridade_resumo,
            x="faixa_urgencia",
            y="valor",
            text="veiculos",
            labels={
                "faixa_urgencia": "Prioridade",
                "valor": "Valor anunciado (R$)",
                "veiculos": "Veículos",
            },
            color="faixa_urgencia",
            color_discrete_map={
                "Estoque saudável": "#a6d95b",
                "Atenção": "#38bdf8",
                "Crítico": "#f59e0b",
                "Urgente": "#f472b6",
            },
        )
        prioridade_figure.update_layout(
            plot_bgcolor="rgba(0,0,0,0)",
            paper_bgcolor="rgba(0,0,0,0)",
            font=dict(color="#8fa099"),
            showlegend=False,
            yaxis=dict(gridcolor="rgba(255,255,255,.07)"),
        )
        st.plotly_chart(prioridade_figure, use_container_width=True)

        st.markdown("#### Plano de ação recomendado")
        st.caption(
            "A lista prioriza veículos mais antigos e sugere uma ação comercial inicial."
        )

        plano_acao = disponiveis_giro.sort_values(
            ["faixa_urgencia", "idade_estoque_dias"],
            ascending=[True, False],
        ).copy()
        plano_acao["faixa_urgencia"] = pd.Categorical(
            plano_acao["faixa_urgencia"],
            categories=ordem_urgencia,
            ordered=True,
        )
        plano_acao = plano_acao.sort_values(
            ["faixa_urgencia", "idade_estoque_dias"],
            ascending=[True, False],
        )

        plano_acao = plano_acao[[
            "veiculo_id",
            "marca_nome",
            "modelo_nome",
            "idade_estoque_dias",
            "faixa_urgencia",
            "preco_anunciado",
            "preco_fipe",
            "entrada_data_estimada",
            "acao_recomendada",
        ]].copy()

        plano_acao.columns = [
            "ID",
            "Marca",
            "Modelo",
            "Idade (dias)",
            "Prioridade",
            "Preço anunciado",
            "Preço FIPE",
            "Entrada estimada",
            "Ação recomendada",
        ]

        st.dataframe(
            plano_acao.style.format({
                "Preço anunciado": "R$ {:,.2f}",
                "Preço FIPE": "R$ {:,.2f}",
            }),
            use_container_width=True,
            hide_index=True,
        )

        st.markdown("#### Veículos disponíveis há mais tempo")

        antigos = disponiveis_giro.sort_values(
            ["idade_estoque_dias", "data_entrada_estoque"],
            ascending=[False, True],
        ).head(15).copy()

        antigos = antigos[[
            "veiculo_id",
            "marca_nome",
            "modelo_nome",
            "data_entrada_estoque",
            "entrada_data_estimada",
            "idade_estoque_dias",
            "preco_anunciado",
        ]]
        antigos.columns = [
            "ID",
            "Marca",
            "Modelo",
            "Entrada",
            "Data estimada",
            "Idade (dias)",
            "Preço anunciado",
        ]

        st.dataframe(
            antigos.style.format({
                "Preço anunciado": "R$ {:,.2f}",
            }),
            use_container_width=True,
            hide_index=True,
        )

        st.markdown("#### Tempo até a venda")

        if tempos_venda.empty:
            st.info("Ainda não há vendas com tempo de permanência calculável.")
        else:
            vendas_tempo = vendidos_giro[
                vendidos_giro["dias_ate_saida_ou_hoje"].notna()
            ][[
                "marca_nome",
                "modelo_nome",
                "data_entrada_estoque",
                "data_venda",
                "dias_ate_saida_ou_hoje",
                "vendedor",
                "entrada_data_estimada",
            ]].copy()
            vendas_tempo.columns = [
                "Marca",
                "Modelo",
                "Entrada",
                "Venda",
                "Dias até venda",
                "Vendedor",
                "Entrada estimada",
            ]
            st.dataframe(
                vendas_tempo.sort_values("Dias até venda", ascending=False),
                use_container_width=True,
                hide_index=True,
            )

with aba_historico:
    st.markdown("<h3>Histórico e evolução do estoque</h3>", unsafe_allow_html=True)
    st.caption(
        "Comparação das fotografias de estoque registradas no Data Warehouse. "
        "A frequência depende das execuções realizadas da pipeline."
    )

    df_snapshots_filtrados = df_snapshots.copy()

    if marca_selecionada != "Todas":
        df_snapshots_filtrados = df_snapshots_filtrados[
            df_snapshots_filtrados["marca_nome"] == marca_selecionada
        ].copy()

    if status_selecionado != "Todos":
        df_snapshots_filtrados = df_snapshots_filtrados[
            df_snapshots_filtrados["status_veiculo"] == status_selecionado
        ].copy()

    if not snapshot_model_ready or df_snapshots_filtrados.empty:
        st.info("Não há fotografias históricas para os filtros selecionados.")
    else:
        historico = (
            df_snapshots_filtrados
            .assign(
                disponivel=lambda d: d["status_veiculo"].eq("DISPONIVEL"),
                valor_disponivel=lambda d: d["preco_anunciado"].where(
                    d["status_veiculo"].eq("DISPONIVEL"), 0
                ),
                possui_fipe=lambda d: d["preco_fipe"].notna(),
            )
            .groupby("data_snapshot", as_index=False)
            .agg(
                veiculos=("veiculo_id", "nunique"),
                disponiveis=("disponivel", "sum"),
                valor_disponivel=("valor_disponivel", "sum"),
                cobertura_fipe=("possui_fipe", "mean"),
            )
            .sort_values("data_snapshot")
        )

        cobertura_fipe = historico["cobertura_fipe"] * 100
        historico["cobertura_fipe"] = cobertura_fipe

        h1, h2, h3 = st.columns(3)
        h1.metric(
            "Dias fotografados",
            f"{historico['data_snapshot'].nunique():,}"
        )
        h2.metric(
            "Veículos na última fotografia",
            f"{historico.iloc[-1]['veiculos']:,.0f}"
        )

        valor_ultima_fotografia = float(
            historico.iloc[-1]["valor_disponivel"]
        )
        h3.metric(
            "Valor disponível mais recente",
            formatar_brl_compacto(valor_ultima_fotografia),
            help=f"Valor exato: R$ {valor_ultima_fotografia:,.2f}",
        )

        estoque_fig = px.line(
            historico,
            x="data_snapshot",
            y="disponiveis",
            markers=True,
            labels={
                "data_snapshot": "Data da fotografia",
                "disponiveis": "Veículos disponíveis",
            },
            title="Evolução de veículos disponíveis",
        )
        estoque_fig.update_traces(line_color="#a6d95b", marker_color="#a6d95b")
        estoque_fig.update_layout(
            plot_bgcolor="rgba(0,0,0,0)",
            paper_bgcolor="rgba(0,0,0,0)",
            font=dict(color="#8fa099"),
            yaxis=dict(gridcolor="rgba(255,255,255,.07)"),
        )
        st.plotly_chart(estoque_fig, use_container_width=True)

        valor_fig = px.line(
            historico,
            x="data_snapshot",
            y="valor_disponivel",
            markers=True,
            labels={
                "data_snapshot": "Data da fotografia",
                "valor_disponivel": "Valor anunciado disponível (R$)",
            },
            title="Evolução do valor parado em estoque",
        )
        valor_fig.update_traces(line_color="#38bdf8", marker_color="#38bdf8")
        valor_fig.update_layout(
            plot_bgcolor="rgba(0,0,0,0)",
            paper_bgcolor="rgba(0,0,0,0)",
            font=dict(color="#8fa099"),
            yaxis=dict(gridcolor="rgba(255,255,255,.07)"),
        )
        st.plotly_chart(valor_fig, use_container_width=True)

        st.dataframe(
            historico.rename(columns={
                "data_snapshot": "Data",
                "veiculos": "Veículos",
                "disponiveis": "Disponíveis",
                "valor_disponivel": "Valor disponível",
                "cobertura_fipe": "Cobertura FIPE (%)",
            }).style.format({
                "Valor disponível": "R$ {:,.2f}",
                "Cobertura FIPE (%)": "{:.1f}%",
            }),
            use_container_width=True,
            hide_index=True,
        )

with aba_auditoria:
    st.markdown("""
        <div style="background: #141d24; border: 1px solid rgba(255, 255, 255, 0.08); border-radius: 9px; padding: 18px; margin-bottom: 16px;">
            <h4 style="font-size: 15px; margin: 0 0 6px 0; color: #f0f4f2;">Saúde das Execuções da Pipeline</h4>
            <p style="font-size: 11px; color: #8fa099; margin: 0;">Metadados de auditoria gravados na tabela <code>audit.pipeline_execution_log</code> do Postgres pelo orquestrador <code>run_pipeline.py</code>.</p>
        </div>
    """, unsafe_allow_html=True)
    
    if not df_audit.empty:
        st.dataframe(
            df_audit.style.format({
                "duration_seconds": "{:.2f}s",
                "mysql_extracted_count": "{:.0f}",
                "fipe_enriched_count": "{:.0f}"
            }),
            use_container_width=True
        )
    else:
        st.info("Nenhuma execução de auditoria encontrada.")
