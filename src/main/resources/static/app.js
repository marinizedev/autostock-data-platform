/* ==========================================================================
   CONFIGURAÇÃO, ESTADO E ELEMENTOS
   ========================================================================== */
const API = {
  marcas: "/api/marcas",
  modelos: "/api/modelos",
  veiculos: "/api/veiculos",
};

const $ = (selector) => document.querySelector(selector);

const state = {
  marcas: [],
  modelos: [],
  veiculos: [],
  visibleVehicles: [],
  dialogMode: null,
  editingId: null,
  saleVehicleId: null,
  currentUser: null,
};

const formDialog = $("#formDialog");
const confirmDialog = $("#confirmDialog");

const money = new Intl.NumberFormat("pt-BR", { style: "currency", currency: "BRL" });
const integer = new Intl.NumberFormat("pt-BR");

/* Imagens ilustrativas em assets/vehicles, associadas por semelhança ao cadastro. */
const vehicleCatalogImages = [
  "chevrolet_onix_preto_2023.png", "chevrolet_onix_vermelho_2022.png",
  "chevrolet_tracker_branco_2023.png", "chevrolet_tracker_cinza_2022.png",
  "civic_preto_2021.png", "corolla_branco_2023.png", "corolla_prata_2022.png",
  "honda_hrv_branco_2022.png", "honda_hrv_prata_2023.png",
  "hyundai_creta_cinza_2022.png", "hyundai_creta_preto_2023.png",
  "hyundai_hb20_branco_2023.png", "hyundai_hb20_prata_2021.png",
  "volkswagen_gol_prata_2022.png", "volkswagen_tcross_cinza_2022.png",
  "volkswagen_tcross_preto_2023.png", "yaris_azul_2022.png",
  /* Novos veículos da vitrine */
  "polo_highline_cinza_2023.png", "onix_premier_branco_2022.png",
  "argo_drive_vermelho_2021.png", "corolla_altis_prata_2023.png",
  "versa_exclusive_preto_2022.png", "hb20s_platinum_azul_2024.png",
  "compass_longitude_branco_2022.png", "tcross_comfortline_cinza_2023.png",
  "creta_ultimate_preto_2021.png", "toro_volcano_vermelho_2022.png",
  "hilux_srx_prata_2023.png", "mustang_gt_azul_2021.png",
  "bmw_420i_m_sport_branco_2022.png", "honda_cb500f_vermelha_2023.png",
  "yamaha_mt07_preta_2022.png",
];

function normalizeVehicleText(value) {
  return String(value || "").normalize("NFD").replace(/[\u0300-\u036f]/g, "").toLowerCase().replace(/[^a-z0-9]/g, "");
}

function getVehiclePhoto(vehicle) {
  const model = normalizeVehicleText(vehicle?.modelo);
  const modelTokens = String(vehicle?.modelo || "").split(/\s+/).map(normalizeVehicleText).filter((token) => token.length >= 3);
  const brand = normalizeVehicleText(vehicle?.marca);
  const color = normalizeVehicleText(vehicle?.cor);
  const year = String(vehicle?.anoFabricacao || "");
  const candidates = vehicleCatalogImages.map((filename) => ({ filename, key: normalizeVehicleText(filename.replace(/\.png$/i, "")) }));
  const modelMatch = (key) => (model && key.includes(model)) || modelTokens.some((token) => key.includes(token));
  const match = candidates.find(({ key }) => modelMatch(key) && color && key.includes(color) && year && key.includes(year))
    || candidates.find(({ key }) => modelMatch(key) && color && key.includes(color))
    || candidates.find(({ key }) => modelMatch(key) && year && key.includes(year))
    || candidates.find(({ key }) => modelMatch(key))
    || candidates.find(({ key }) => brand && key.includes(brand));
  return match ? `/assets/vehicles/${match.filename}` : "";
}

/* --- Checagem de Usuário e Perfis --- */
async function checkCurrentUser() {
  try {
    const res = await fetch("/api/me");
    const data = res.ok ? await res.json() : { autenticado: false, roles: [] };
    state.currentUser = data;

    const loginLink = $("#loginLink");
    const logoutForm = $("#logoutForm");
    const userChip = $("#userChip");
    const userName = $("#userName");
    const userAvatar = $("#userAvatar");
    const navInventory = $("#navInventory");
    const navAudit = $("#navAudit");
    const newVehicleBtn = $("#newVehicleButton");
    const newBrandBtn = $("#newBrandButton");
    const newModelBtn = $("#newModelButton");
    const navUsers = $("#navUsers");
    
    // Verifica se o usuário tem perfil com acesso a BI / Analytics
    const roles = data.roles || [];
    const canAccessDW = roles.includes('ROLE_ADMIN') || roles.includes('ROLE_ANALISTA');

    const navDw = document.getElementById('navDw');
    if (navDw) {
      navDw.style.display = canAccessDW ? 'flex' : 'none';
    }
    
    // Exibe a seção de Business Intelligence apenas para Admin ou Analista
    const sectionAnalytics = document.getElementById('sectionAnalytics');
    if (sectionAnalytics) {
      const roles = state.currentUser?.roles || [];
      const canAccessDW = roles.includes('ROLE_ADMIN') || roles.includes('ROLE_ANALISTA');
      sectionAnalytics.style.display = canAccessDW ? 'block' : 'none';
    }

    // Exibe a Gestão de Estoque apenas para Admin ou Vendedor
    if (navInventory) {
      const roles = state.currentUser?.roles || [];
      const canAccessInventory = roles.includes('ROLE_ADMIN') || roles.includes('ROLE_VENDEDOR');
      navInventory.style.display = canAccessInventory ? 'flex' : 'none';
    }

    if (data.autenticado) {
      if (loginLink) loginLink.style.display = "none";
      if (logoutForm) logoutForm.style.display = "inline-flex";

      const roles = data.roles || [];
      const isAdmin = roles.includes("ROLE_ADMIN");
      const isVendedor = roles.includes("ROLE_VENDEDOR");
      const isAnalista = roles.includes("ROLE_ANALISTA");

      if (navAudit) {
        navAudit.style.display = isAdmin ? "flex" : "none";
      }

      if (navUsers) {
        navUsers.style.display = isAdmin ? "flex" : "none";
      }

      let roleLabel = "Usuário";
      if (isAdmin) roleLabel = "Administrador";
      else if (isVendedor) roleLabel = "Vendedor";
      else if (isAnalista) roleLabel = "Analista de Dados";

      if (userName) userName.textContent = `${data.username} (${roleLabel})`;
      if (userAvatar) userAvatar.textContent = data.username.charAt(0).toUpperCase();

      // Controle de botões de cadastro (Apenas ADMIN)
      const podeCadastrar = isAdmin;
      if (newVehicleBtn) newVehicleBtn.style.display = podeCadastrar ? "inline-flex" : "none";
      if (newBrandBtn) newBrandBtn.style.display = podeCadastrar ? "inline-flex" : "none";
      if (newModelBtn) newModelBtn.style.display = podeCadastrar ? "inline-flex" : "none";
      if (navInventory) navInventory.style.display = (isAdmin || isVendedor) ? "flex" : "none";
    } else {
      // Visitante não logado
      if (loginLink) loginLink.style.display = "inline-flex";
      if (logoutForm) logoutForm.style.display = "none";
      if (userName) userName.textContent = "Visitante (Público)";
      if (userAvatar) userAvatar.textContent = "V";
      if (navUsers) navUsers.hidden = true;
      if (navUsers) navUsers.style.display = "none";
      if (navAudit) navAudit.style.display = "none";

      // Oculta ferramentas administrativas para o visitante
      if (newVehicleBtn) newVehicleBtn.style.display = "none";
      if (newBrandBtn) newBrandBtn.style.display = "none";
      if (newModelBtn) newModelBtn.style.display = "none";
      if (navInventory) navInventory.style.display = "none";
    }
  } catch (err) {
    console.warn("Não foi possível carregar perfil do usuário:", err);
    const navUsers = $("#navUsers");
    if (navUsers) navUsers.style.display = "none";
    if (navAudit) navAudit.style.display = "none";
    }
}


/* ==========================================================================
   SEGURANÇA E API
   ========================================================================== */

/* --- Token CSRF --- */
async function buscarTokenCsrf() {
  const response = await fetch("/api/csrf", {
    credentials: "same-origin",
    headers: { Accept: "application/json" },
  });

  if (!response.ok) {
    throw new Error(
      response.status === 401
        ? "Sua sessão expirou. Entre novamente para continuar."
        : "Não foi possível obter a proteção CSRF. Atualize a página e tente novamente."
    );
  }

  return response.json();
}

/* --- Requisições --- */
async function api(url, options = {}) {
  const method = (options.method || "GET").toUpperCase();

  const headers = {
    Accept: "application/json",
    ...(options.body ? { "Content-Type": "application/json" } : {}),
    ...(options.headers || {}),
  };

  // Métodos que alteram dados exigem o token CSRF
  if (!["GET", "HEAD", "OPTIONS", "TRACE"].includes(method)) {
    const csrf = await buscarTokenCsrf();
    headers[csrf.headerName] = csrf.token;
  }

  const response = await fetch(url, {
    ...options,
    method,
    credentials: "same-origin",
    headers,
  });

  if (response.status === 204) return null;

  const text = await response.text();
  let data = null;

  if (text) {
    try {
      data = JSON.parse(text);
    } catch {
      data = text;
    }
  }

  if (!response.ok) {
    const message =
      response.status === 401
        ? "Sua sessão expirou. Entre novamente para continuar."
        : data?.mensagem ||
          data?.message ||
          (data?.erros ? Object.values(data.erros).join(" ") : null) ||
          `Erro ${response.status} ao comunicar com a API.`;

    throw new Error(message);
  }

  return data;
}


/* ==========================================================================
   UTILITÁRIOS
   ========================================================================== */

/* --- Escape de HTML --- */
function esc(value) {
  return String(value ?? "").replace(/[&<>"']/g, (character) => ({
    "&": "&amp;",
    "<": "&lt;",
    ">": "&gt;",
    '"': "&quot;",
    "'": "&#39;",
  }[character]));
}

/* --- Notificações --- */
function toast(message, type = "success") {
  const node = document.createElement("div");
  node.className = `toast ${type}`;
  node.textContent = message;

  $("#toastRegion").append(node);
  setTimeout(() => node.remove(), 4200);
}

/* --- Status do veículo --- */
function statusLabel(status) {
  return ({
    DISPONIVEL: "Disponível",
    VENDIDO: "Vendido",
    DESCONTINUADO: "Descontinuado",
  })[status] || status || "—";
}

function statusClass(status) {
  return ({
    DISPONIVEL: "status-available",
    VENDIDO: "status-sold",
    DESCONTINUADO: "status-discontinued",
  })[status] || "status-discontinued";
}

/* --- Tipo do veículo --- */
const TIPOS_VEICULO = {
  HATCH: "Hatch",
  SEDA: "Sedã",
  SUV: "SUV",
  PICAPE: "Picape",
  COUPE: "Cupê",
  MOTO: "Moto",
};

function tipoLabel(tipo) {
  return TIPOS_VEICULO[tipo] || tipo || "—";
}

/* --- Ícone do veículo --- */
function vehicleIcon() {
  return `
    <svg viewBox="0 0 32 32" aria-hidden="true">
      <path d="m3.5 19 2.2-6.2a2.8 2.8 0 0 1 2.6-1.8h15.4a2.8 2.8 0 0 1 2.6 1.8l2.2 6.2v6h-4v-2H7.5v2h-4z"/>
      <path d="M5.5 18.8h21l-1.6-4.4a1 1 0 0 0-.94-.68H8.05a1 1 0 0 0-.94.68z"/>
      <circle cx="8.5" cy="20.5" r="1.1"/>
      <circle cx="23.5" cy="20.5" r="1.1"/>
    </svg>`;
}


/* ==========================================================================
   VITRINE
   ========================================================================== */
function renderShowcase(rows) {
  // Todos os veículos disponíveis, ordenados pelos mais novos e depois pelo preço.
  const available = rows
    .filter((vehicle) => vehicle.status === "DISPONIVEL")
    .sort(
      (a, b) =>
        Number(b.anoFabricacao || 0) - Number(a.anoFabricacao || 0) ||
        Number(b.preco || 0) - Number(a.preco || 0)
    );

  const container = $("#showroomGrid");

  if (!available.length) {
    container.innerHTML = `
      <div class="showroom-empty">
        <span class="showroom-empty-icon" aria-hidden="true">⌁</span>
        <strong>Sua vitrine começa com o próximo veículo.</strong>
        <span>Cadastre um veículo disponível para apresentá-lo aqui.</span>
        <button class="button button-primary" type="button" data-add-showcase>
          Adicionar veículo <span aria-hidden="true">→</span>
        </button>
      </div>`;
    return;
  }

  container.innerHTML = available
    .map((vehicle) => {
      const photo = getVehiclePhoto(vehicle);
      const year = vehicle.anoFabricacao ?? "Ano não informado";
      const mileage = `${integer.format(Number(vehicle.quilometragem || 0))} km`;

      return `
        <article class="showroom-card" data-vehicle-id="${esc(vehicle.id)}">
          <div class="showroom-photo-wrap">
            <img class="showroom-photo" src="${esc(photo)}" alt="${esc(`Imagem ilustrativa de ${vehicle.marca || "veículo"} ${vehicle.modelo || ""}`)}" loading="lazy"${photo ? "" : " hidden"}>
            <span class="showroom-photo-label">${photo ? "IMAGEM ILUSTRATIVA" : "FOTO INDISPONÍVEL"}</span>
            <span class="showroom-status"><i></i> Disponível</span>
          </div>
          <div class="showroom-card-body">
            <div class="showroom-vehicle-kicker">${esc(vehicle.marca || "Marca não informada")} <span>•</span> ${esc(year)} <span>•</span> ${esc(tipoLabel(vehicle.tipo))}</div>
            <h3>${esc(vehicle.modelo || "Modelo não informado")}</h3>
            <div class="showroom-meta">
              <span><i aria-hidden="true">◷</i> ${esc(mileage)}</span>
              <span>${esc(vehicle.cor || "Cor não informada")}</span>
            </div>
            <div class="showroom-card-footer">
              <strong>${money.format(Number(vehicle.preco || 0))}</strong>
              <button type="button" class="showroom-detail-btn" data-detail-id="${esc(vehicle.id)}" aria-label="Ver detalhes de ${esc(vehicle.modelo || "veículo")}">
                Ver detalhes <span aria-hidden="true">→</span>
              </button>
            </div>
          </div>
        </article>`;
    })
    .join("");
}


/* ==========================================================================
   ESTATÍSTICAS E ANALYTICS
   ========================================================================== */
function updateStats() {
  const rows = state.veiculos;
  const available = rows.filter((vehicle) => vehicle.status === "DISPONIVEL");
  const sold = rows.filter((vehicle) => vehicle.status === "VENDIDO");

  // Cards principais
  $("#statTotal").textContent = integer.format(rows.length);
  $("#statAvailable").textContent = integer.format(available.length);
  $("#statSold").textContent = integer.format(sold.length);

  const availableSum = available.reduce((sum, vehicle) => sum + Number(vehicle.preco || 0), 0);
  $("#statValue").textContent = money.format(availableSum);

  $("#totalTrack").style.width = rows.length
    ? `${Math.max(15, Math.min(100, (available.length / rows.length) * 100))}%`
    : "0%";

  // Insights
  $("#avgAvailablePrice").textContent = money.format(
    available.length ? availableSum / available.length : 0
  );

  const avgMileage = rows.length
    ? rows.reduce((sum, vehicle) => sum + Number(vehicle.quilometragem || 0), 0) / rows.length
    : 0;
  $("#avgMileage").textContent = `${integer.format(Math.round(avgMileage))} km`;

  const brandCount = new Set(
    rows.map((vehicle) => String(vehicle.marca || "").trim()).filter(Boolean)
  ).size;
  $("#brandCount").textContent = integer.format(brandCount);

  renderAnalytics(rows);
  renderShowcase(rows);
}

/* ==========================================================================
   DETALHES DO VEÍCULO NA VITRINE
   ========================================================================== */
function openVehicleDetail(vehicleId) {
  const vehicle = state.veiculos.find((item) => String(item.id) === String(vehicleId));
  const dialog = $("#vehicleDetailDialog");
  if (!vehicle || !dialog) return;

  const year = vehicle.anoFabricacao ?? "Não informado";
  const price = Number(vehicle.preco || 0);
  const photo = getVehiclePhoto(vehicle);
  const photoElement = $("#detailPhoto");
  if (photoElement) {
    photoElement.src = photo;
    photoElement.alt = `Imagem ilustrativa de ${vehicle.marca || "veículo"} ${vehicle.modelo || ""}`.trim();
    photoElement.hidden = !photo;
  }

  $("#detailBrandYear").textContent = `${vehicle.marca || "Marca não informada"} • ${year}`;
  $("#detailModelTitle").textContent = vehicle.modelo || "Modelo não informado";
  $("#detailPrice").textContent = money.format(price);
  $("#detailInstallment").textContent = "Condições de pagamento: consulte a loja";
  $("#detailSpecYear").textContent = String(year);
  $("#detailSpecKm").textContent = `${integer.format(Number(vehicle.quilometragem || 0))} km`;
  $("#detailSpecColor").textContent = vehicle.cor || "Não informada";
  $("#detailSpecType").textContent = tipoLabel(vehicle.tipo);
  $("#detailStatusBadge").textContent = statusLabel(vehicle.status);

  const contact = $("#detailContactBtn");
  if (contact) {
    const message = encodeURIComponent(`Olá! Tenho interesse no ${vehicle.marca || ""} ${vehicle.modelo || ""} (${year}), anunciado por ${money.format(price)}. Pode me passar mais informações?`);
    contact.href = `https://wa.me/5511999999999?text=${message}`;
  }

  const editButton = $("#detailEditShortcut");
  const roles = state.currentUser?.roles || [];
  const canEdit = vehicle.status === "DISPONIVEL" && (roles.includes("ROLE_ADMIN") || roles.includes("ROLE_VENDEDOR"));
  if (editButton) {
    editButton.style.display = canEdit ? "inline-flex" : "none";
    editButton.onclick = canEdit ? () => { dialog.close(); openForm("vehicle", vehicle); } : null;
  }

  if (!dialog.open) dialog.showModal();
}

$("#closeVehicleDetail")?.addEventListener("click", () => $("#vehicleDetailDialog")?.close());
$("#closeDetailBottom")?.addEventListener("click", () => $("#vehicleDetailDialog")?.close());
$("#vehicleDetailDialog")?.addEventListener("click", (event) => {
  if (event.target === $("#vehicleDetailDialog")) $("#vehicleDetailDialog").close();
});

function renderAnalytics(rows) {
  const total = rows.length;

  // --- Distribuição por situação ---
  const counts = { DISPONIVEL: 0, VENDIDO: 0, DESCONTINUADO: 0 };
  rows.forEach((vehicle) => {
    if (Object.hasOwn(counts, vehicle.status)) counts[vehicle.status] += 1;
  });

  const percent = (status) => (total ? (counts[status] / total) * 100 : 0);

  $("#statusAnalytics").innerHTML = `
    <div class="status-track" aria-label="Distribuição do estoque por situação">
      <span class="status-segment segment-available" style="width:${percent("DISPONIVEL")}%"></span>
      <span class="status-segment segment-sold" style="width:${percent("VENDIDO")}%"></span>
      <span class="status-segment segment-discontinued" style="width:${percent("DESCONTINUADO")}%"></span>
    </div>
    <div class="status-legend">
      <div class="legend-item">
        <i class="legend-dot legend-available"></i>
        <span>Disponíveis<strong>${counts.DISPONIVEL} · ${percent("DISPONIVEL").toFixed(0)}%</strong></span>
      </div>
      <div class="legend-item">
        <i class="legend-dot legend-sold"></i>
        <span>Vendidos<strong>${counts.VENDIDO} · ${percent("VENDIDO").toFixed(0)}%</strong></span>
      </div>
      <div class="legend-item">
        <i class="legend-dot legend-discontinued"></i>
        <span>Descontinuados<strong>${counts.DESCONTINUADO} · ${percent("DESCONTINUADO").toFixed(0)}%</strong></span>
      </div>
    </div>`;

  // --- Top 5 marcas ---
  const byBrand = new Map();
  rows.forEach((vehicle) => {
    const name = String(vehicle.marca || "Sem marca");
    byBrand.set(name, (byBrand.get(name) || 0) + 1);
  });

  const brands = [...byBrand.entries()]
    .sort((a, b) => b[1] - a[1] || a[0].localeCompare(b[0], "pt-BR"))
    .slice(0, 5);

  const max = brands.length ? brands[0][1] : 1;

  $("#brandAnalytics").innerHTML = brands.length
    ? brands
        .map(([name, count]) => `
          <div class="brand-row">
            <span class="brand-row-name" title="${esc(name)}">${esc(name)}</span>
            <span class="brand-bar"><i style="width:${(count / max) * 100}%"></i></span>
            <span class="brand-row-count">${count}</span>
          </div>`)
        .join("")
    : `<div class="brand-empty">Cadastre veículos para ver o mix por marca.</div>`;
}


/* ==========================================================================
   TABELA DE VEÍCULOS
   ========================================================================== */
function renderRows(rows) {
  state.visibleVehicles = rows;

  const body = $("#vehicleRows");
  $("#tableSummary").textContent =
    rows.length === 1 ? "1 veículo encontrado" : `${rows.length} veículos encontrados`;

  if (!rows.length) {
    body.innerHTML = `
      <tr>
        <td colspan="6" class="empty-cell">
          <div class="empty-state">
            <span class="empty-symbol">⌕</span>
            <strong>Nenhum veículo encontrado</strong>
            <span>Revise os filtros ou cadastre um veículo para começar.</span>
          </div>
        </td>
      </tr>`;
    return;
  }

  body.innerHTML = rows
    .map((vehicle) => `
      <tr>
        <td>
          <div class="vehicle-cell">
            <span class="vehicle-thumb">${vehicleIcon()}</span>
            <span>
              <span class="vehicle-name">${esc(vehicle.modelo || "Modelo")}</span>
              <span class="vehicle-brand">${esc(vehicle.marca || "Marca não informada")} · ${esc(tipoLabel(vehicle.tipo))} · ${esc(vehicle.cor || "")}</span>
            </span>
          </div>
        </td>
        <td class="year-cell">${esc(vehicle.anoFabricacao ?? "—")}</td>
        <td class="muted-cell">${integer.format(Number(vehicle.quilometragem || 0))} km</td>
        <td class="price-cell">${money.format(Number(vehicle.preco || 0))}</td>
        <td><span class="status-badge ${statusClass(vehicle.status)}">${esc(statusLabel(vehicle.status))}</span></td>
        <td>
          <div class="row-actions">
            ${state.currentUser?.roles?.some((role) => ["ROLE_ADMIN", "ROLE_VENDEDOR"].includes(role)) ? `<button class="icon-button" data-action="history" data-id="${esc(vehicle.id)}" title="Histórico do estoque" aria-label="Histórico do estoque">◷</button>` : ""}
            ${vehicle.status === "DISPONIVEL" && state.currentUser?.roles?.some((role) => ["ROLE_ADMIN", "ROLE_VENDEDOR"].includes(role)) ? `<button class="icon-button" data-action="sell" data-id="${esc(vehicle.id)}" title="Registrar venda" aria-label="Registrar venda">R$</button>` : ""}
            ${vehicle.status === "VENDIDO" && state.currentUser?.roles?.some((role) => ["ROLE_ADMIN", "ROLE_VENDEDOR"].includes(role)) ? `<button class="icon-button" data-action="sale-details" data-id="${esc(vehicle.id)}" title="Consultar venda" aria-label="Consultar venda">▤</button>` : ""}
            ${vehicle.status === "DISPONIVEL" && state.currentUser?.roles?.some((role) => ["ROLE_ADMIN", "ROLE_VENDEDOR"].includes(role)) ? `<button class="icon-button" data-action="edit" data-id="${esc(vehicle.id)}" title="Editar veículo" aria-label="Editar veículo">✎</button>` : ""}
            ${vehicle.status === "DISPONIVEL" && state.currentUser?.roles?.includes("ROLE_ADMIN") ? `<button class="icon-button delete" data-action="delete" data-id="${esc(vehicle.id)}" title="Excluir veículo" aria-label="Excluir veículo">⌫</button>` : ""}
          </div>
        </td>
      </tr>`)
    .join("");
}


/* ==========================================================================
   CARREGAMENTO DE DADOS
   ========================================================================== */

function populateFilterOptions() {
  const brandSelect = $("#filterBrand");
  const selectedBrand = brandSelect.value;

  const brandOptions = [...state.marcas]
    .filter((brand) => brand.nome)
    .sort((a, b) => a.nome.localeCompare(b.nome, "pt-BR"))
    .map((brand) => new Option(brand.nome, brand.nome));

  brandSelect.replaceChildren(
    new Option("Todas as marcas", ""),
    ...brandOptions
  );

  if ([...brandSelect.options].some((option) => option.value === selectedBrand)) {
    brandSelect.value = selectedBrand;
  }

  const modelSelect = $("#filterModel");
  const selectedModel = modelSelect.value;
  const selectedBrandName = brandSelect.value;

  const modelOptions = [...state.modelos]
    .filter(
      (model) =>
        model.nome &&
        (!selectedBrandName || model.marcaNome === selectedBrandName)
    )
    .sort((a, b) =>
      `${a.marcaNome || ""} ${a.nome}`.localeCompare(
        `${b.marcaNome || ""} ${b.nome}`,
        "pt-BR"
      )
    )
    .map(
      (model) =>
        new Option(
          `${model.marcaNome || "Marca"} · ${model.nome}`,
          String(model.id)
        )
    );

  modelSelect.replaceChildren(
    new Option("Todos os modelos", ""),
    ...modelOptions
  );

  if ([...modelSelect.options].some((option) => option.value === selectedModel)) {
    modelSelect.value = selectedModel;
  }
}

function updateConnectionStatus(status) {
  const indicator = $("#connectionStatus");
  if (!indicator) return;

  const labels = {
    loading: "Conectando à API…",
    online: "API sincronizada",
    offline: "API indisponível",
  };
  indicator.dataset.state = status;
  indicator.lastChild.textContent = ` ${labels[status] || labels.loading}`;
}

async function loadAll() {
  updateConnectionStatus("loading");
  $("#vehicleRows").innerHTML = `
    <tr>
      <td colspan="6" class="loading-cell"><span class="spinner"></span>Sincronizando inventário…</td>
    </tr>`;

  try {
    const [marcas, modelos, veiculos] = await Promise.all([
      api(API.marcas),
      api(API.modelos),
      api(API.veiculos),
    ]);

    state.marcas = marcas || [];
    state.modelos = modelos || [];
    state.veiculos = veiculos || [];

    populateFilterOptions();
    updateStats();
    await loadVehicles();
  } catch (error) {
    updateConnectionStatus("offline");
    const safeMessage = esc(error.message);

    $("#vehicleRows").innerHTML = `
      <tr>
        <td colspan="6" class="empty-cell">
          <div class="empty-state">
            <strong>Não foi possível carregar os dados</strong>
            <span>${safeMessage} Confirme se a aplicação está rodando e se sua sessão continua ativa.</span>
          </div>
        </td>
      </tr>`;

    $("#tableSummary").textContent = "Falha na conexão";
    toast(error.message, "error");
  }
}

async function loadVehicles() {
  const params = new URLSearchParams();

  const status = $("#filterStatus").value;
  const tipo = $("#filterTipo")?.value || "";
  const year = $("#filterYear").value;
  const search = $("#filterSearch").value.trim().toLocaleLowerCase("pt-BR");

  const selectedBrand = $("#filterBrand").value;
  const selectedModelId = $("#filterModel").value;
  const selectedModel = state.modelos.find(
    (model) => String(model.id) === selectedModelId
  );

  const priceMin = $("#filterPriceMin").value.trim();
  const priceMax = $("#filterPriceMax").value.trim();

  if (
    (priceMin && Number(priceMin) < 0) ||
    (priceMax && Number(priceMax) < 0)
  ) {
    toast("Os valores de preço não podem ser negativos.", "error");
    return;
  }

  if (priceMin && priceMax && Number(priceMin) > Number(priceMax)) {
    toast("O preço mínimo não pode ser maior que o preço máximo.", "error");
    return;
  }

  if (status) params.set("status", status);
  if (tipo) params.set("tipo", tipo);
  if (year) params.set("ano", year);

  // Se escolher um modelo sem escolher marca, também restringimos à marca dele.
  const brand = selectedBrand || selectedModel?.marcaNome || "";
  if (brand) params.set("marca", brand);
  if (selectedModel) params.set("modelo", selectedModel.nome);

  if (priceMin) params.set("precoMin", priceMin);
  if (priceMax) params.set("precoMax", priceMax);

  try {
    let rows = await api(`${API.veiculos}${params.size ? `?${params}` : ""}`);

    // A busca textual continua sendo feita no navegador.
    if (search) {
      rows = rows.filter((vehicle) =>
        [vehicle.marca, vehicle.modelo, vehicle.cor, tipoLabel(vehicle.tipo)].some((value) =>
          String(value || "").toLocaleLowerCase("pt-BR").includes(search)
        )
      );
    }

    renderRows(rows || []);
    updateConnectionStatus("online");
  } catch (error) {
    updateConnectionStatus("offline");
    toast(`Erro ao consultar veículos: ${error.message}`, "error");
  }
}


/* ==========================================================================
   FORMULÁRIO (veículo, marca e modelo)
   ========================================================================== */
function field(label, name, type = "text", value = "", extra = "") {
  return `
    <div class="field ${extra}">
      <label for="field-${name}">${label}</label>
      <input id="field-${name}" name="${name}" type="${type}" value="${esc(value)}" required>
    </div>`;
}

function renderVehicleFields(record) {
  const modelOptions = state.modelos
    .map((model) => `<option value="${esc(model.id)}" ${record?.modeloId === model.id ? "selected" : ""}>${esc(model.marcaNome)} · ${esc(model.nome)}</option>`)
    .join("");

  const isSelected = (status) => (record?.status === status || (!record && status === "DISPONIVEL") ? "selected" : "");
  const tipoOptions = Object.entries(TIPOS_VEICULO)
    .map(([valor, rotulo]) => `<option value="${valor}" ${record?.tipo === valor ? "selected" : ""}>${rotulo}</option>`)
    .join("");

  $("#dialogFields").innerHTML = `
    <div class="field full">
      <label for="field-modeloId">Marca e modelo</label>
      <select id="field-modeloId" name="modeloId" required>
        <option value="">Selecione</option>
        ${modelOptions}
      </select>
    </div>
    <div class="field">
      <label for="field-tipo">Tipo de veículo</label>
      <select id="field-tipo" name="tipo" required>
        <option value="">Selecione</option>
        ${tipoOptions}
      </select>
    </div>
    ${field("Ano de fabricação", "anoFabricacao", "number", record?.anoFabricacao ?? "")}
    ${field("Cor", "cor", "text", record?.cor ?? "")}
    ${field("Preço (R$)", "preco", "number", record?.preco ?? "")}
    ${field("Quilometragem (km)", "quilometragem", "number", record?.quilometragem ?? "0")}
    ${field(
      "Data de entrada no estoque",
      "dataEntradaEstoque",
      "date",
      record?.dataEntradaEstoque ?? new Date().toISOString().slice(0, 10),
      record ? "full" : "full"
    )}
    <div class="field">
      <label for="field-status">Situação</label>
      <select id="field-status" name="status" data-original-status="${esc(record?.status || "DISPONIVEL")}" required>
        <option value="DISPONIVEL" ${isSelected("DISPONIVEL")}>Disponível</option>
        <option value="DESCONTINUADO" ${isSelected("DESCONTINUADO")}>Descontinuado</option>
      </select>
    </div>
    ${record ? `<div class="field full" id="statusReasonField" hidden>
      <label for="field-motivoStatus">Motivo da mudança de situação</label>
      <input id="field-motivoStatus" name="motivoStatus" type="text" maxlength="250" placeholder="Ex.: venda concluída, veículo enviado para descontinuação">
    </div>` : ""}
    ${state.modelos.length ? "" : `<div class="field-hint full">Cadastre uma marca e um modelo antes de adicionar veículos.</div>`}`;

  // Limites dos campos numéricos
  const price = $("#field-preco");
  price.min = "0";
  price.step = "0.01";

  const year = $("#field-anoFabricacao");
  year.min = "1886";
  year.max = "2100";
  year.step = "1";

  const mileage = $("#field-quilometragem");
  mileage.min = "0";
  mileage.step = "1";

  const status = $("#field-status");
  const reasonField = $("#statusReasonField");
  if (status && reasonField) {
    const reason = $("#field-motivoStatus");
    const syncReasonVisibility = () => {
      const changed = status.value !== status.dataset.originalStatus;
      reasonField.hidden = !changed;
      reason.required = changed;
    };
    status.addEventListener("change", syncReasonVisibility);
    syncReasonVisibility();
  }
  const entryDate = $("#field-dataEntradaEstoque");
  if (entryDate) {
    entryDate.max = new Date().toISOString().slice(0, 10);
    if (record) {
      entryDate.readOnly = true;
      entryDate.title = "A data de entrada não pode ser alterada após o cadastro.";
    }
  }
}

function renderModelFields() {
  const brandOptions = state.marcas
    .map((brand) => `<option value="${esc(brand.id)}">${esc(brand.nome)}</option>`)
    .join("");

  $("#dialogFields").innerHTML = `
    ${field("Nome do modelo", "nome", "text", "", "full")}
    <div class="field full">
      <label for="field-marcaId">Marca associada</label>
      <select id="field-marcaId" name="marcaId" required>
        <option value="">Selecione uma marca</option>
        ${brandOptions}
      </select>
    </div>
    ${state.marcas.length ? "" : `<div class="field-hint full">Cadastre uma marca antes de cadastrar um modelo.</div>`}`;
}

function openForm(mode, record = null) {
  state.dialogMode = mode;
  state.editingId = record?.id ?? null;

  $("#dialogEyebrow").textContent = record ? "ATUALIZAÇÃO DO ESTOQUE" : "NOVO CADASTRO";

  $("#dialogTitle").textContent = ({
    vehicle: record ? "Editar veículo" : "Adicionar veículo",
    brand: "Cadastrar marca",
    model: "Cadastrar modelo",
  })[mode];

  $("#dialogDescription").textContent =
    mode === "vehicle"
      ? "Informe os detalhes para manter o inventário atualizado."
      : "Adicione as informações para organizar seu catálogo.";

  $("#saveDialog").innerHTML = `${record ? "Salvar alterações" : "Salvar cadastro"} <span aria-hidden="true">→</span>`;

  if (mode === "vehicle") {
    renderVehicleFields(record);
  } else if (mode === "brand") {
    $("#dialogFields").innerHTML = field("Nome da marca", "nome", "text", "", "full");
  } else {
    renderModelFields();
  }

  formDialog.showModal();
}

async function saveForm(event) {
  event.preventDefault();

  const form = new FormData(event.currentTarget);
  const wasEditing = Boolean(state.editingId);

  let url;
  let method;
  let payload;

  if (state.dialogMode === "brand") {
    url = API.marcas;
    method = "POST";
    payload = { nome: form.get("nome").trim() };
  } else if (state.dialogMode === "model") {
    url = API.modelos;
    method = "POST";
    payload = {
      nome: form.get("nome").trim(),
      marcaId: Number(form.get("marcaId")),
    };
  } else {
    url = state.editingId ? `${API.veiculos}/${state.editingId}` : API.veiculos;
    method = state.editingId ? "PUT" : "POST";
    payload = {
      modeloId: Number(form.get("modeloId")),
      tipo: form.get("tipo"),
      anoFabricacao: Number(form.get("anoFabricacao")),
      cor: form.get("cor").trim(),
      preco: Number(form.get("preco")),
      quilometragem: Number(form.get("quilometragem")),
      status: form.get("status"),
      dataEntradaEstoque: form.get("dataEntradaEstoque") || null,
      motivoStatus: form.get("motivoStatus")?.toString().trim() || null,
    };
  }

  const button = $("#saveDialog");
  button.disabled = true;
  button.textContent = "Salvando…";

  try {
    await api(url, { method, body: JSON.stringify(payload) });
    formDialog.close();
    toast(wasEditing ? "Veículo atualizado." : "Cadastro realizado.");
    await loadAll();
  } catch (error) {
    toast(error.message, "error");
  } finally {
    button.disabled = false;
    button.innerHTML = `${wasEditing ? "Salvar alterações" : "Salvar cadastro"} <span aria-hidden="true">→</span>`;
  }
}


/* ==========================================================================
   EXPORTAÇÃO CSV
   ========================================================================== */

/* Protege contra injeção de fórmulas (=, +, -, @) ao abrir no Excel */
function safeCsvCell(value) {
  let text = String(value ?? "");
  if (/^\s*[=+@-]/.test(text)) text = `'${text}`;
  return `"${text.replace(/"/g, '""')}"`;
}

function exportCsv() {
  const rows = state.visibleVehicles || [];

  if (!rows.length) {
    toast("Não há veículos na lista filtrada para exportar.", "error");
    return;
  }

  const columns = [
    "ID",
    "Marca",
    "Modelo",
    "Tipo",
    "Ano de fabricação",
    "Cor",
    "Preço",
    "Quilometragem",
    "Situação",
  ];

  const values = rows.map((vehicle) => [
    vehicle.id,
    vehicle.marca,
    vehicle.modelo,
    tipoLabel(vehicle.tipo),
    vehicle.anoFabricacao,
    vehicle.cor,
    Number(vehicle.preco || 0).toFixed(2),
    vehicle.quilometragem,
    statusLabel(vehicle.status),
  ]);

  const csv =
    "\uFEFF" +
    [columns, ...values].map((row) => row.map(safeCsvCell).join(";")).join("\r\n");

  const url = URL.createObjectURL(new Blob([csv], { type: "text/csv;charset=utf-8" }));

  const anchor = document.createElement("a");
  anchor.href = url;
  anchor.download = `autostock-veiculos-${new Date().toISOString().slice(0, 10)}.csv`;
  anchor.click();
  URL.revokeObjectURL(url);

  toast(`${rows.length} veículo(s) exportado(s) para CSV.`);
}


/* ==========================================================================
   EXCLUSÃO
   ========================================================================== */
function askDelete(record) {
  $("#confirmRecord").innerHTML = `
    <span>${esc(record.marca)} ${esc(record.modelo)}</span>
    <span class="record-year">${esc(record.anoFabricacao)} · ${esc(record.cor)}</span>`;

  confirmDialog.showModal();

  return new Promise((resolve) => {
    confirmDialog.addEventListener(
      "close",
      () => resolve(confirmDialog.returnValue === "confirm"),
      { once: true }
    );
  });
}

async function onTableClick(event) {
  const button = event.target.closest("button[data-action]");
  if (!button) return;

  const record = state.veiculos.find((vehicle) => String(vehicle.id) === button.dataset.id);
  if (!record) return;

  if (button.dataset.action === "history") {
    await showMovementHistory(record);
    return;
  }

  if (button.dataset.action === "sell") {
    openSaleDialog(record);
    return;
  }

  if (button.dataset.action === "sale-details") {
    await showSaleDetails(record);
    return;
  }

  if (button.dataset.action === "edit") {
    openForm("vehicle", record);
    return;
  }

  if (button.dataset.action === "delete") {
    if (!(await askDelete(record))) return;

    try {
      await api(`${API.veiculos}/${record.id}`, { method: "DELETE" });
      toast("Cadastro excluído do estoque.");
      await loadAll();
    } catch (error) {
      toast(error.message, "error");
    }
  }
}

function openSaleDialog(vehicle) {
  state.saleVehicleId = vehicle.id;
  $("#saleVehicleTitle").textContent = `${vehicle.marca} ${vehicle.modelo}`;
  const today = new Date();
  const localDate = `${today.getFullYear()}-${String(today.getMonth() + 1).padStart(2, "0")}-${String(today.getDate()).padStart(2, "0")}`;
  $("#saleDate").value = localDate;
  $("#saleForm").reset();
  $("#saleValue").value = Number(vehicle.preco || 0).toFixed(2);
  $("#saleDate").value = localDate;
  $("#saleDate").max = localDate;
  $("#saleDialog").showModal();
}

async function submitSale(event) {
  event.preventDefault();
  if (!state.saleVehicleId) return;

  const form = new FormData(event.currentTarget);
  const button = $("#confirmSaleButton");
  const payload = {
    clienteNome: form.get("clienteNome").toString().trim(),
    valorFinal: Number(form.get("valorFinal")),
    dataVenda: form.get("dataVenda"),
    formaPagamento: form.get("formaPagamento"),
    observacao: form.get("observacao").toString().trim() || null,
  };
  button.disabled = true;
  button.textContent = "Registrando…";

  try {
    await api(`${API.veiculos}/${state.saleVehicleId}/venda`, {
      method: "POST",
      body: JSON.stringify(payload),
    });
    $("#saleDialog").close();
    toast("Venda registrada e estoque atualizado.");
    state.saleVehicleId = null;
    await loadAll();
  } catch (error) {
    toast(error.message, "error");
  } finally {
    button.disabled = false;
    button.textContent = "Confirmar venda";
  }
}

async function showSaleDetails(vehicle) {
  const dialog = $("#saleDetailsDialog");
  const body = $("#saleDetailsBody");
  $("#saleDetailsTitle").textContent = `${vehicle.marca} ${vehicle.modelo}`;
  body.innerHTML = `<p class="history-loading">Carregando dados da venda…</p>`;
  dialog.showModal();
  try {
    const sale = await api(`${API.veiculos}/${vehicle.id}/venda`);
    if (!sale) {
      body.innerHTML = `<p class="history-loading">Este veículo já estava marcado como vendido antes da implantação do registro detalhado de vendas. Os dados comerciais não foram registrados.</p>`;
      return;
    }
    const paymentLabels = {
      PIX: "Pix", DINHEIRO: "Dinheiro", CARTAO_CREDITO: "Cartão de crédito",
      CARTAO_DEBITO: "Cartão de débito", TRANSFERENCIA: "Transferência",
      FINANCIAMENTO: "Financiamento", OUTRO: "Outro",
    };
    body.innerHTML = `
      <dl class="sale-details-list">
        <div><dt>Cliente</dt><dd>${esc(sale.clienteNome)}</dd></div>
        <div><dt>Valor final</dt><dd>${money.format(Number(sale.valorFinal))}</dd></div>
        <div><dt>Data da venda</dt><dd>${esc(new Date(`${sale.dataVenda}T00:00:00`).toLocaleDateString("pt-BR"))}</dd></div>
        <div><dt>Forma de pagamento</dt><dd>${esc(paymentLabels[sale.formaPagamento] || sale.formaPagamento)}</dd></div>
        <div><dt>Vendedor responsável</dt><dd>${esc(sale.vendedor)}</dd></div>
        ${sale.observacao ? `<div><dt>Observação</dt><dd>${esc(sale.observacao)}</dd></div>` : ""}
      </dl>`;
  } catch (error) {
    body.innerHTML = `<p class="history-error">${esc(error.message)}</p>`;
  }
}

async function showMovementHistory(record) {
  const dialog = $("#movementHistoryDialog");
  const list = $("#movementHistoryList");
  $("#movementHistoryTitle").textContent = `${record.marca} ${record.modelo}`;
  list.innerHTML = `<p class="history-loading">Carregando histórico…</p>`;
  dialog.showModal();
  try {
    const movements = await api(`${API.veiculos}/${record.id}/movimentacoes`);
    list.innerHTML = movements.length ? movements.map((movement) => {
      const from = movement.statusAnterior ? statusLabel(movement.statusAnterior) : "Cadastro inicial";
      const when = new Date(movement.ocorridoEm).toLocaleString("pt-BR");
      return `<article class="history-entry">
        <div class="history-entry-top"><strong>${esc(from)} → ${esc(statusLabel(movement.statusNovo))}</strong><time>${esc(when)}</time></div>
        <p>${esc(movement.motivo)}</p><span>Registrado por ${esc(movement.ator)}</span>
      </article>`;
    }).join("") : `<p class="history-loading">Nenhuma movimentação registrada.</p>`;
  } catch (error) {
    list.innerHTML = `<p class="history-error">${esc(error.message)}</p>`;
  }
}


/* ==========================================================================
   SESSÃO (logout)
   ========================================================================== */
async function prepareLogout(event) {
  event.preventDefault();

  const form = event.currentTarget;
  const button = form.querySelector("button[type='submit']");
  button.disabled = true;

  try {
    const csrf = await buscarTokenCsrf();

    const tokenInput = $("#logoutCsrfToken");
    tokenInput.name = csrf.parameterName || "_csrf";
    tokenInput.value = csrf.token;

    form.submit();
  } catch (error) {
    button.disabled = false;
    toast(error.message, "error");
  }
}

/* ==========================================================================
   AUXILIAR
   ========================================================================== */

function clearFilterFields() {
  $("#filterSearch").value = "";
  $("#filterStatus").value = "";
  if ($("#filterTipo")) $("#filterTipo").value = "";
  $("#filterYear").value = "";
  $("#filterBrand").value = "";
  $("#filterModel").value = "";
  $("#filterPriceMin").value = "";
  $("#filterPriceMax").value = "";

  populateFilterOptions();
}

/* --- Navegação entre as telas da aplicação --- */
const APP_VIEWS = {
  overview: { element: "#view-overview", hash: "#overview" },
  showroom: { element: "#view-showroom", hash: "#showroom" },
  inventory: { element: "#view-inventory", hash: "#inventory" },
  users: { element: "#view-users", hash: "#users" },
  audit: { element: "#view-audit", hash: "#audit" },
};

function viewFromHash(hash = window.location.hash) {
  if (hash === "#showroom") return "showroom";
  if (hash === "#inventory") return "inventory";
  if (hash === "#users") return "users";
  if (hash === "#audit") return "audit";
  return "overview";
}

function navigateToView(viewName, updateHistory = true) {
  if (
    viewName === "users" &&
    !state.currentUser?.roles?.includes("ROLE_ADMIN")
  ) {
    if (window.location.hash === "#users") {
      window.history.replaceState({}, "", "#overview");
    }
    viewName = "overview";
  }

  if (
    viewName === "audit" &&
    !state.currentUser?.roles?.includes("ROLE_ADMIN")
  ) {
    if (window.location.hash === "#audit") {
      window.history.replaceState({}, "", "#overview");
    }
    viewName = "overview";
  }

  const view = APP_VIEWS[viewName] ? viewName : "overview";

  Object.entries(APP_VIEWS).forEach(([name, config]) => {
    const panel = $(config.element);
    if (panel) {
      panel.classList.toggle("active", name === view);
      panel.setAttribute("aria-hidden", String(name !== view));
    }
  });

  document.querySelectorAll('.side-nav a.nav-item[href="#overview"], .side-nav a.nav-item[href="#showroom"], .side-nav a.nav-item[href="#inventory"], .side-nav a.nav-item[href="#users"], .side-nav a.nav-item[href="#audit"]')
    .forEach((link) => {
      const linkView = viewFromHash(link.getAttribute("href"));
      link.classList.toggle("active", linkView === view);
    });

  const nextHash = APP_VIEWS[view].hash;
  const breadcrumb = $("#breadcrumbCurrent");
  if (breadcrumb) {
    breadcrumb.textContent = {
      overview: "Visão geral",
      showroom: "Prévia da vitrine",
      inventory: "Gestão de estoque",
      users: "Gestão de usuários",
      audit: "Auditoria operacional",
    }[view]
  }
  if (view === "users" && typeof window.loadUsers === "function") {
    window.loadUsers();
  }
  if (view === "audit" && typeof window.loadAudit === "function") {
    window.loadAudit();
  }
  if (updateHistory && window.location.hash !== nextHash) {
    window.history.pushState({ view }, "", nextHash);
  }
}

function handleViewNavigation(event) {
  const link = event.target.closest('a[href="#overview"], a[href="#showroom"], a[href="#inventory"], a[href="#users"], a[href="#audit"]');
  if (!link) return;

  event.preventDefault();
  navigateToView(viewFromHash(link.getAttribute("href")));
}


/* ==========================================================================
   EVENTOS
   ========================================================================== */

document.addEventListener("click", handleViewNavigation);
window.addEventListener("popstate", () => navigateToView(viewFromHash(), false));
window.addEventListener("hashchange", () => navigateToView(viewFromHash(), false));
navigateToView(viewFromHash(), false);

/* --- Cadastros --- */
$("#newVehicleButton").addEventListener("click", () => openForm("vehicle"));
$("#newBrandButton").addEventListener("click", () => openForm("brand"));
$("#newModelButton").addEventListener("click", () => openForm("model"));

/* --- Diálogo de formulário --- */
$("#closeDialog").addEventListener("click", () => formDialog.close());
$("#cancelDialog").addEventListener("click", () => formDialog.close());
$("#dialogForm").addEventListener("submit", saveForm);

formDialog.addEventListener("click", (event) => {
  if (event.target === formDialog) formDialog.close();
});

confirmDialog.addEventListener("click", (event) => {
  if (event.target === confirmDialog) confirmDialog.close("cancel");
});

$("#closeMovementHistory").addEventListener("click", () => $("#movementHistoryDialog").close());
$("#movementHistoryDialog").addEventListener("click", (event) => {
  if (event.target === $("#movementHistoryDialog")) $("#movementHistoryDialog").close();
});

$("#saleForm").addEventListener("submit", submitSale);
$("#closeSaleDialog").addEventListener("click", () => $("#saleDialog").close());
$("#cancelSaleDialog").addEventListener("click", () => $("#saleDialog").close());
$("#saleDialog").addEventListener("click", (event) => {
  if (event.target === $("#saleDialog")) $("#saleDialog").close();
});
$("#closeSaleDetails").addEventListener("click", () => $("#saleDetailsDialog").close());
$("#saleDetailsDialog").addEventListener("click", (event) => {
  if (event.target === $("#saleDetailsDialog")) $("#saleDetailsDialog").close();
});

/* --- Tabela --- */
$("#vehicleRows").addEventListener("click", onTableClick);

/* --- Vitrine --- */
$("#showroomGrid").addEventListener("click", (event) => {
  const detailButton = event.target.closest("[data-detail-id]");
  if (detailButton) {
    openVehicleDetail(detailButton.dataset.detailId);
    return;
  }

  if (event.target.closest("[data-add-showcase]")) {
    openForm("vehicle");
    return;
  }

  const cardButton = event.target.closest("[data-showcase-search]");
  if (!cardButton) return;

  clearFilterFields();
  $("#filterSearch").value = cardButton.dataset.showcaseSearch;
  loadVehicles();

  $("#inventory").scrollIntoView({ behavior: "smooth", block: "start" });
});

/* --- Filtros --- */
$("#filterSearch").addEventListener("input", loadVehicles);
$("#filterStatus").addEventListener("change", loadVehicles);
$("#filterTipo")?.addEventListener("change", loadVehicles);
$("#filterYear").addEventListener("input", loadVehicles);

$("#filterBrand").addEventListener("change", () => {
  populateFilterOptions();
  loadVehicles();
});

$("#filterModel").addEventListener("change", loadVehicles);
$("#filterPriceMin").addEventListener("change", loadVehicles);
$("#filterPriceMax").addEventListener("change", loadVehicles);

$("#resetFilters").addEventListener("click", () => {
  clearFilterFields();
  loadVehicles();
});

/* --- Relatórios --- */
$("#refreshButton").addEventListener("click", loadAll);
$("#exportCsvButton").addEventListener("click", exportCsv);
$("#printReportButton").addEventListener("click", () => window.print());

/* --- Sessão --- */
$("#logoutForm").addEventListener("submit", prepareLogout);


/* ==========================================================================
   INICIALIZAÇÃO
   ========================================================================== */
async function initializeApplication() {
  await checkCurrentUser();

  const roles = state.currentUser?.roles || [];
  const canOperateStock = roles.includes("ROLE_ADMIN") || roles.includes("ROLE_VENDEDOR");
  const isAnalista = roles.includes("ROLE_ANALISTA");

  if (!canOperateStock && isAnalista) {
    const overview = $("#view-overview");

    if (overview) {
      // Preserva os elementos que o loadAll() e o updateStats() precisam atualizar.
      overview.querySelectorAll(":scope > *").forEach((child) => {
        child.hidden = true;
      });

      overview.insertAdjacentHTML(
        "afterbegin",
        `
          <section class="analytics-gate">
            <span class="eyebrow">ÁREA DE ANÁLISE</span>
            <h1>Seus dados, em perspectiva.</h1>
            <p>
              Seu perfil é focado em Business Intelligence. Abra o painel analítico
              para explorar o Data Warehouse e as referências FIPE.
            </p>
            <a
              class="button button-primary"
              href="http://localhost:8501"
              target="_blank"
              rel="noopener noreferrer"
            >
              Abrir painel analítico <span aria-hidden="true">↗</span>
            </a>
            <small>O painel analítico precisa estar ativo para abrir nesta estação.</small>
          </section>
        `
      );

      overview.classList.add("active");
    }

    // O analista pode consultar a visão geral e a prévia da vitrine.
    // A gestão do estoque continua oculta.
    document.querySelectorAll(".side-nav > a.nav-item").forEach((link) => {
      const href = link.getAttribute("href");
      const isReadOnlyView = href === "#overview" || href === "#showroom";
      const isAnalyticsLink = link.id === "navAnalytics";
      link.hidden = !(isReadOnlyView || isAnalyticsLink);
    });
  }

  // Carrega os dados para todos os perfis autorizados a consultar a aplicação.
  // As regras de edição, venda e exclusão continuam protegidas pelos roles.
  await loadAll();
}

initializeApplication();