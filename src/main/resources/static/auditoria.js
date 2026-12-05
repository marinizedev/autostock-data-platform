/* ============================================================================
   AUDITORIA ADMINISTRATIVA
   ============================================================================ */

const auditState = {
  pagina: 0,
  tamanho: 20,
  totalPaginas: 0,
  totalElementos: 0,
};

const AUDIT_ACTION_LABELS = {
  CRIADO: "Criado",
  ATUALIZADO: "Atualizado",
  EXCLUIDO: "Excluído",
  PERFIS_ALTERADOS: "Perfis alterados",
  ATIVADO: "Ativado",
  DESATIVADO: "Desativado",
  SENHA_REDEFINIDA: "Senha redefinida",
  VENDA_REGISTRADA: "Venda registrada",
};

const AUDIT_ENTITY_LABELS = {
  USUARIO: "Usuário",
  VEICULO: "Veículo",
  VENDA: "Venda",
  MARCA: "Marca",
  MODELO: "Modelo",
};

function auditLabel(map, value) {
  return map[value] || value || "—";
}

function auditDate(value) {
  if (!value) return "—";
  return new Date(value).toLocaleString("pt-BR");
}

function auditJson(value) {
  if (!value) return "—";
  try {
    return JSON.stringify(JSON.parse(value), null, 2);
  } catch {
    return String(value);
  }
}

function auditQuery() {
  const params = new URLSearchParams({
    pagina: String(auditState.pagina),
    tamanho: String(auditState.tamanho),
  });

  const entity = document.querySelector("#auditEntity")?.value;
  const action = document.querySelector("#auditAction")?.value;
  const actor = document.querySelector("#auditActor")?.value.trim();
  const from = document.querySelector("#auditFrom")?.value;
  const to = document.querySelector("#auditTo")?.value;

  if (entity) params.set("entidade", entity);
  if (action) params.set("acao", action);
  if (actor) params.set("ator", actor);
  if (from) params.set("desde", from);
  if (to) params.set("ate", to);

  return params;
}

function renderAuditRows(page) {
  const body = document.querySelector("#auditRows");
  if (!body) return;

  if (!page.content?.length) {
    body.innerHTML = `
      <tr>
        <td colspan="6" class="empty-cell">
          <div class="empty-state">
            <strong>Nenhum evento encontrado</strong>
            <span>Ajuste os filtros para consultar outros registros.</span>
          </div>
        </td>
      </tr>`;
    return;
  }

  body.innerHTML = page.content.map((event) => `
    <tr>
      <td><time class="audit-time">${esc(auditDate(event.ocorridoEm))}</time></td>
      <td><span class="audit-entity">${esc(auditLabel(AUDIT_ENTITY_LABELS, event.entidade))}</span></td>
      <td><span class="audit-action">${esc(auditLabel(AUDIT_ACTION_LABELS, event.acao))}</span></td>
      <td><span class="audit-actor">${esc(event.ator)}</span></td>
      <td><span class="audit-record">${esc(`${event.entidade} #${event.registroId}`)}</span></td>
      <td>
        <button
          class="icon-button"
          type="button"
          data-audit-detail="${esc(event.id)}"
          aria-label="Ver detalhes do evento ${esc(event.id)}"
          title="Ver antes e depois"
        >⌕</button>
      </td>
    </tr>`).join("");

  body.querySelectorAll("[data-audit-detail]").forEach((button) => {
    const event = page.content.find((item) => String(item.id) === button.dataset.auditDetail);
    button.addEventListener("click", () => openAuditDetail(event));
  });
}

function updateAuditPagination(page) {
  auditState.totalPaginas = page.totalPages || 0;
  auditState.totalElementos = page.totalElements || 0;

  const summary = document.querySelector("#auditSummary");
  const pageLabel = document.querySelector("#auditPageLabel");
  const previous = document.querySelector("#auditPrevious");
  const next = document.querySelector("#auditNext");

  if (summary) {
    summary.textContent = page.totalElements === 1
      ? "1 evento encontrado"
      : `${page.totalElements || 0} eventos encontrados`;
  }
  if (pageLabel) {
    pageLabel.textContent = `Página ${page.totalPages ? page.number + 1 : 0} de ${page.totalPages || 0}`;
  }
  if (previous) previous.disabled = page.first;
  if (next) next.disabled = page.last || !page.totalPages;
}

async function loadAudit() {
  if (!state.currentUser?.roles?.includes("ROLE_ADMIN")) return;

  const body = document.querySelector("#auditRows");
  if (body) {
    body.innerHTML = `
      <tr>
        <td colspan="6" class="loading-cell"><span class="spinner"></span> Carregando auditoria…</td>
      </tr>`;
  }

  try {
    const page = await api(`/api/auditoria?${auditQuery()}`);
    renderAuditRows(page);
    updateAuditPagination(page);
  } catch (error) {
    if (body) {
      body.innerHTML = `
        <tr>
          <td colspan="6" class="empty-cell">
            <div class="empty-state">
              <strong>Não foi possível carregar a auditoria</strong>
              <span>${esc(error.message)}</span>
            </div>
          </td>
        </tr>`;
    }
    toast(error.message, "error");
  }
}

function openAuditDetail(event) {
  if (!event) return;

  document.querySelector("#auditDetailTitle").textContent = `${auditLabel(AUDIT_ACTION_LABELS, event.acao)} — ${auditLabel(AUDIT_ENTITY_LABELS, event.entidade)}`;
  document.querySelector("#auditDetailMeta").textContent = `${auditDate(event.ocorridoEm)} · ${event.ator} · Registro #${event.registroId}`;
  document.querySelector("#auditBeforeJson").textContent = auditJson(event.antesJson);
  document.querySelector("#auditAfterJson").textContent = auditJson(event.depoisJson);
  document.querySelector("#auditDetailDialog").showModal();
}

function resetAuditFilters() {
  document.querySelector("#auditFilterForm")?.reset();
  auditState.pagina = 0;
  loadAudit();
}

document.querySelector("#auditFilterForm")?.addEventListener("submit", (event) => {
  event.preventDefault();
  auditState.pagina = 0;
  loadAudit();
});

document.querySelector("#auditEntity")?.addEventListener("change", () => {
  auditState.pagina = 0;
  loadAudit();
});

document.querySelector("#auditAction")?.addEventListener("change", () => {
  auditState.pagina = 0;
  loadAudit();
});

document.querySelector("#auditFrom")?.addEventListener("change", () => {
  auditState.pagina = 0;
  loadAudit();
});

document.querySelector("#auditTo")?.addEventListener("change", () => {
  auditState.pagina = 0;
  loadAudit();
});

document.querySelector("#auditActor")?.addEventListener("change", () => {
  auditState.pagina = 0;
  loadAudit();
});

document.querySelector("#clearAuditFilters")?.addEventListener("click", resetAuditFilters);
document.querySelector("#refreshAuditButton")?.addEventListener("click", loadAudit);

document.querySelector("#auditPrevious")?.addEventListener("click", () => {
  if (auditState.pagina > 0) {
    auditState.pagina -= 1;
    loadAudit();
  }
});

document.querySelector("#auditNext")?.addEventListener("click", () => {
  if (auditState.pagina + 1 < auditState.totalPaginas) {
    auditState.pagina += 1;
    loadAudit();
  }
});

document.querySelector("#closeAuditDetail")?.addEventListener("click", () => {
  document.querySelector("#auditDetailDialog")?.close();
});

document.querySelector("#auditDetailDialog")?.addEventListener("click", (event) => {
  if (event.target.id === "auditDetailDialog") event.target.close();
});

window.loadAudit = loadAudit;