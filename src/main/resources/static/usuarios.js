/* ============================================================================
   GESTÃO DE USUÁRIOS — ADMIN
   ============================================================================ */

const USER_ROLE_LABELS = {
  ADMIN: "Administrador",
  VENDEDOR: "Vendedor",
  ANALISTA: "Analista",
};

const userDialog = document.querySelector("#userDialog");
const userForm = document.querySelector("#userForm");
const userRows = document.querySelector("#userRows");
const userTableSummary = document.querySelector("#userTableSummary");
const newUserButton = document.querySelector("#newUserButton");
const userActionDialog = document.querySelector("#userActionDialog");
const userActionForm = document.querySelector("#userActionForm");
const userConfirmDialog = document.querySelector("#userConfirmDialog");

const userActionState = {
  mode: null,
  user: null,
};

function currentUserIsAdmin() {
  return state.currentUser?.roles?.includes("ROLE_ADMIN");
}

function userRoleLabel(role) {
  return USER_ROLE_LABELS[role] || role;
}

function userStatusLabel(enabled) {
  return enabled ? "Ativo" : "Desativado";
}

function isCurrentUser(user) {
  return String(state.currentUser?.username || "").toLowerCase()
    === String(user?.username || "").toLowerCase();
}

function isProtectedUser(user) {
  return Boolean(user?.gerenciadoPorConfiguracao);
}

function renderUserRoles(perfis) {
  return (perfis || [])
    .map((perfil) => `<span class="user-role-pill">${esc(userRoleLabel(perfil))}</span>`)
    .join("");
}

function renderUserActions(user) {
  const protectedUser = isProtectedUser(user);
  const currentUser = isCurrentUser(user);
  const disabledReason = protectedUser
    ? "Conta gerenciada pela configuração do ambiente"
    : currentUser
      ? "A própria conta não pode ser bloqueada acidentalmente"
      : "";

  const profileDisabled = protectedUser || currentUser;
  const statusDisabled = protectedUser || currentUser;
  const passwordDisabled = protectedUser;

  return `
    <div class="user-actions" title="${esc(disabledReason)}">
      <button
        class="icon-button"
        type="button"
        data-user-action="profiles"
        data-user-id="${esc(user.id)}"
        aria-label="Alterar perfis de ${esc(user.username)}"
        title="Alterar perfis"
        ${profileDisabled ? "disabled" : ""}
      >✦</button>
      <button
        class="icon-button"
        type="button"
        data-user-action="status"
        data-user-id="${esc(user.id)}"
        aria-label="${user.enabled ? "Desativar" : "Ativar"} ${esc(user.username)}"
        title="${user.enabled ? "Desativar usuário" : "Ativar usuário"}"
        ${statusDisabled ? "disabled" : ""}
      >${user.enabled ? "⊘" : "✓"}</button>
      <button
        class="icon-button"
        type="button"
        data-user-action="password"
        data-user-id="${esc(user.id)}"
        aria-label="Redefinir senha de ${esc(user.username)}"
        title="Redefinir senha"
        ${passwordDisabled ? "disabled" : ""}
      >⌁</button>
    </div>`;
}

function renderUsers(users) {
  if (!userRows || !userTableSummary) return;

  userTableSummary.textContent = users.length === 1
    ? "1 usuário encontrado"
    : `${users.length} usuários encontrados`;

  if (!users.length) {
    userRows.innerHTML = `
      <tr>
        <td colspan="5" class="empty-cell">
          <div class="empty-state">
            <strong>Nenhum usuário cadastrado</strong>
            <span>Crie a primeira conta administrativa ou operacional.</span>
          </div>
        </td>
      </tr>`;
    return;
  }

  userRows.innerHTML = users.map((user) => `
    <tr>
      <td>
        <div class="user-cell">
          <span class="user-row-avatar">${esc(user.username.charAt(0).toUpperCase())}</span>
          <span>
            <strong class="user-row-name">${esc(user.username)}</strong>
            <small class="user-row-id">ID ${esc(user.id)}</small>
          </span>
        </div>
      </td>
      <td><div class="user-role-list">${renderUserRoles(user.perfis)}</div></td>
      <td>
        <span class="user-status ${user.enabled ? "is-active" : "is-disabled"}">
          <i></i>${userStatusLabel(user.enabled)}
        </span>
      </td>
      <td>
        <span class="user-origin">
          ${user.gerenciadoPorConfiguracao ? "Configuração do ambiente" : "Aplicação"}
        </span>
      </td>
      <td>${renderUserActions(user)}</td>
    </tr>`).join("");
}

async function loadUsers() {
  if (!currentUserIsAdmin() || !userRows) return;

  userRows.innerHTML = `
    <tr>
      <td colspan="5" class="loading-cell">
        <span class="spinner"></span> Carregando usuários…
      </td>
    </tr>`;
  userTableSummary.textContent = "Carregando usuários…";

  try {
    const users = await api("/api/usuarios");
    renderUsers(users || []);
  } catch (error) {
    userRows.innerHTML = `
      <tr>
        <td colspan="5" class="empty-cell">
          <div class="empty-state">
            <strong>Área restrita</strong>
            <span>${esc(error.message)}</span>
          </div>
        </td>
      </tr>`;
    userTableSummary.textContent = "Acesso restrito";
    toast(error.message, "error");
  }
}

function clearUserForm() {
  userForm?.reset();
  userForm?.querySelectorAll("input[name='perfis']").forEach((checkbox) => {
    checkbox.checked = false;
  });
}

function openUserDialog() {
  if (!currentUserIsAdmin()) return;
  clearUserForm();
  userDialog?.showModal();
}

function closeUserDialog() {
  userDialog?.close();
}

async function saveUser(event) {
  event.preventDefault();

  const formData = new FormData(event.currentTarget);
  const perfis = formData.getAll("perfis");
  const username = String(formData.get("username") || "").trim();
  const password = String(formData.get("password") || "");

  if (!perfis.length) {
    toast("Selecione pelo menos um perfil.", "error");
    return;
  }

  if (new TextEncoder().encode(password).length < 14) {
    toast("A senha deve possuir pelo menos 14 bytes UTF-8.", "error");
    return;
  }

  const button = document.querySelector("#saveUserButton");
  button.disabled = true;
  button.textContent = "Criando…";

  try {
    await api("/api/usuarios", {
      method: "POST",
      body: JSON.stringify({ username, password, perfis }),
    });

    closeUserDialog();
    toast("Usuário criado com sucesso.");
    await loadUsers();
  } catch (error) {
    toast(error.message, "error");
  } finally {
    button.disabled = false;
    button.textContent = "Criar usuário";
  }
}

function openActionDialog(mode, user) {
  userActionState.mode = mode;
  userActionState.user = user;

  const title = document.querySelector("#userActionTitle");
  const description = document.querySelector("#userActionDescription");
  const fields = document.querySelector("#userActionFields");
  const submit = document.querySelector("#submitUserActionButton");

  if (mode === "profiles") {
    title.textContent = "Alterar perfis";
    description.textContent = `Escolha os perfis de ${user.username}.`;
    submit.textContent = "Salvar perfis";
    fields.innerHTML = `
      <fieldset class="user-role-field full">
        <legend>Perfis de acesso</legend>
        ${Object.entries(USER_ROLE_LABELS).map(([value, label]) => `
          <label class="role-option">
            <input type="checkbox" name="perfis" value="${value}" ${user.perfis.includes(value) ? "checked" : ""}>
            <span><strong>${label}</strong></span>
          </label>`).join("")}
      </fieldset>`;
  }

  if (mode === "password") {
    title.textContent = "Redefinir senha";
    description.textContent = `Defina uma nova senha para ${user.username}.`;
    submit.textContent = "Redefinir senha";
    fields.innerHTML = `
      <div class="field full">
        <label for="actionNewPassword">Nova senha</label>
        <input id="actionNewPassword" name="novaSenha" type="password" minlength="14" autocomplete="new-password" required>
        <small class="field-hint">Use entre 14 e 72 bytes UTF-8.</small>
      </div>`;
  }

  userActionForm.reset();

  if (mode === "profiles") {
    userActionForm.querySelectorAll("input[name='perfis']").forEach((checkbox) => {
      checkbox.checked = user.perfis.includes(checkbox.value);
    });
  }

  userActionDialog.showModal();
}

function closeActionDialog() {
  userActionDialog?.close();
  userActionState.mode = null;
  userActionState.user = null;
}

function askUserConfirmation(title, message) {
  document.querySelector("#userConfirmTitle").textContent = title;
  document.querySelector("#userConfirmMessage").textContent = message;
  userConfirmDialog.showModal();

  return new Promise((resolve) => {
    userConfirmDialog.addEventListener(
      "close",
      () => resolve(userConfirmDialog.returnValue === "confirm"),
      { once: true }
    );
  });
}

async function submitUserAction(event) {
  event.preventDefault();

  const { mode, user } = userActionState;
  if (!mode || !user) return;

  const formData = new FormData(event.currentTarget);
  const button = document.querySelector("#submitUserActionButton");
  button.disabled = true;

  try {
    if (mode === "profiles") {
      const perfis = formData.getAll("perfis");
      if (!perfis.length) {
        toast("Selecione pelo menos um perfil.", "error");
        return;
      }

      const confirmed = await askUserConfirmation(
        "Alterar perfis?",
        `Os perfis de ${user.username} serão atualizados e auditados.`
      );
      if (!confirmed) return;

      await api(`/api/usuarios/${user.id}/perfis`, {
        method: "PUT",
        body: JSON.stringify({ perfis }),
      });
      toast("Perfis atualizados com sucesso.");
    }

    if (mode === "password") {
      const novaSenha = String(formData.get("novaSenha") || "");
      if (new TextEncoder().encode(novaSenha).length < 14) {
        toast("A senha deve possuir pelo menos 14 bytes UTF-8.", "error");
        return;
      }

      const confirmed = await askUserConfirmation(
        "Redefinir senha?",
        `A senha de ${user.username} será substituída imediatamente.`
      );
      if (!confirmed) return;

      await api(`/api/usuarios/${user.id}/redefinir-senha`, {
        method: "POST",
        body: JSON.stringify({ novaSenha }),
      });
      toast("Senha redefinida com sucesso.");
    }

    closeActionDialog();
    await loadUsers();
  } catch (error) {
    toast(error.message, "error");
  } finally {
    button.disabled = false;
  }
}

async function handleUserAction(event) {
  const button = event.target.closest("button[data-user-action]");
  if (!button || button.disabled) return;

  const userId = button.dataset.userId;
  let users;
  try {
    users = await api("/api/usuarios");
  } catch (error) {
    toast(error.message, "error");
    return;
  }
  const user = users.find((item) => String(item.id) === String(userId));
  if (!user) return;

  const action = button.dataset.userAction;

  if (action === "profiles" || action === "password") {
    openActionDialog(action, user);
    return;
  }

  if (action === "status") {
    const nextStatus = !user.enabled;
    const confirmed = await askUserConfirmation(
      nextStatus ? "Ativar usuário?" : "Desativar usuário?",
      nextStatus
        ? `A conta ${user.username} poderá entrar novamente no AutoStock.`
        : `A conta ${user.username} perderá o acesso à aplicação.`
    );
    if (!confirmed) return;

    try {
      await api(`/api/usuarios/${user.id}/status?ativo=${nextStatus}`, {
        method: "PATCH",
      });
      toast(nextStatus ? "Usuário ativado." : "Usuário desativado.");
      await loadUsers();
    } catch (error) {
      toast(error.message, "error");
    }
  }
}

newUserButton?.addEventListener("click", openUserDialog);
userForm?.addEventListener("submit", saveUser);
userRows?.addEventListener("click", handleUserAction);
userActionForm?.addEventListener("submit", submitUserAction);

document.querySelector("#closeUserDialog")?.addEventListener("click", closeUserDialog);
document.querySelector("#cancelUserDialog")?.addEventListener("click", closeUserDialog);
document.querySelector("#closeUserActionDialog")?.addEventListener("click", closeActionDialog);
document.querySelector("#cancelUserActionDialog")?.addEventListener("click", closeActionDialog);

userDialog?.addEventListener("click", (event) => {
  if (event.target === userDialog) closeUserDialog();
});

userActionDialog?.addEventListener("click", (event) => {
  if (event.target === userActionDialog) closeActionDialog();
});

userConfirmDialog?.addEventListener("click", (event) => {
  if (event.target === userConfirmDialog) userConfirmDialog.close("cancel");
});

window.loadUsers = loadUsers;

if (window.location.hash === "#users") {
  setTimeout(loadUsers, 0);
}