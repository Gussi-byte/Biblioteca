(() => {
  "use strict";

  const roleLabels = {
    admin: "Administrador",
    librarian: "Bibliotecário",
    reader: "Leitor",
  };

  const statusLabels = {
    active: "Ativo",
    pending: "Pendente",
    blocked: "Bloqueado",
  };

  const defaultPermissions = {
    admin: { catalog: true, users: true, loans: true, reports: true },
    librarian: { catalog: true, users: false, loans: true, reports: true },
    reader: { catalog: true, users: false, loans: false, reports: false },
  };

  const users = [
    {
      id: 1,
      name: "Gustavo Henrique",
      email: "gustavo@biblioteca.pr.gov.br",
      phone: "(64) 99999-1234",
      location: "Pires do Rio - GO",
      role: "admin",
      status: "active",
      createdAt: "2024-01-10",
      lastAccessAt: "2026-09-06T14:32:00-03:00",
      lastAccessLabel: "Hoje às 14:32",
      protected: true,
      permissions: { catalog: true, users: true, loans: true, reports: true },
      notes: "Conta administrativa principal do sistema.",
      history: [
        {
          icon: "fa-right-to-bracket",
          title: "Login realizado",
          text: "Acesso ao painel administrativo.",
          date: "Hoje às 14:32",
        },
        {
          icon: "fa-user-pen",
          title: "Perfil atualizado",
          text: "Dados cadastrais revisados.",
          date: "02/09/2026 às 09:10",
        },
        {
          icon: "fa-shield-halved",
          title: "Permissões confirmadas",
          text: "Permissões administrativas mantidas.",
          date: "30/08/2026 às 16:42",
        },
      ],
    },
    {
      id: 2,
      name: "Junio Silva",
      email: "junio@biblioteca.pr.gov.br",
      phone: "(64) 99872-3421",
      location: "Pires do Rio - GO",
      role: "librarian",
      status: "active",
      createdAt: "2025-03-18",
      lastAccessAt: "2026-09-05T10:21:00-03:00",
      lastAccessLabel: "Ontem às 10:21",
      permissions: { catalog: true, users: false, loans: true, reports: true },
      notes: "Responsável pelo atendimento e organização do acervo.",
      history: [
        {
          icon: "fa-right-to-bracket",
          title: "Login realizado",
          text: "Acesso ao módulo de empréstimos.",
          date: "Ontem às 10:21",
        },
        {
          icon: "fa-book",
          title: "Acervo consultado",
          text: "Consulta de obras cadastradas.",
          date: "04/09/2026 às 15:06",
        },
      ],
    },
    {
      id: 3,
      name: "Maria Aparecida",
      email: "maria@biblioteca.pr.gov.br",
      phone: "(64) 99771-1030",
      location: "Pires do Rio - GO",
      role: "librarian",
      status: "pending",
      createdAt: "2026-08-19",
      lastAccessAt: "2026-08-19T08:45:00-03:00",
      lastAccessLabel: "19/08/2026",
      permissions: { catalog: true, users: false, loans: true, reports: true },
      notes: "Cadastro aguardando validação do administrador.",
      history: [
        {
          icon: "fa-user-plus",
          title: "Usuária cadastrada",
          text: "Cadastro criado e enviado para validação.",
          date: "19/08/2026 às 08:40",
        },
      ],
    },
    {
      id: 4,
      name: "Ana Clara Lima",
      email: "anaclara@email.com",
      phone: "(64) 99658-1404",
      location: "Pires do Rio - GO",
      role: "reader",
      status: "active",
      createdAt: "2026-07-28",
      lastAccessAt: "2026-09-06T09:15:00-03:00",
      lastAccessLabel: "Hoje às 09:15",
      permissions: {
        catalog: true,
        users: false,
        loans: false,
        reports: false,
      },
      notes: "",
      history: [
        {
          icon: "fa-right-to-bracket",
          title: "Login realizado",
          text: "Consulta ao catálogo digital.",
          date: "Hoje às 09:15",
        },
        {
          icon: "fa-magnifying-glass",
          title: "Pesquisa no acervo",
          text: "Consulta de títulos por autor.",
          date: "Hoje às 09:18",
        },
      ],
    },
    {
      id: 5,
      name: "Rafael Pereira",
      email: "rafael@email.com",
      phone: "(64) 99210-7750",
      location: "Orizona - GO",
      role: "reader",
      status: "blocked",
      createdAt: "2026-05-07",
      lastAccessAt: "2026-08-12T17:11:00-03:00",
      lastAccessLabel: "12/08/2026",
      permissions: {
        catalog: true,
        users: false,
        loans: false,
        reports: false,
      },
      notes: "Acesso bloqueado para revisão cadastral.",
      history: [
        {
          icon: "fa-ban",
          title: "Usuário bloqueado",
          text: "Acesso temporariamente suspenso.",
          date: "13/08/2026 às 08:03",
        },
        {
          icon: "fa-right-to-bracket",
          title: "Último login",
          text: "Último acesso antes do bloqueio.",
          date: "12/08/2026 às 17:11",
        },
      ],
    },
    {
      id: 6,
      name: "Carla Mendes",
      email: "carla@email.com",
      phone: "(64) 99130-6651",
      location: "Pires do Rio - GO",
      role: "reader",
      status: "active",
      createdAt: "2026-08-01",
      lastAccessAt: "2026-08-18T13:08:00-03:00",
      lastAccessLabel: "18/08/2026",
      permissions: {
        catalog: true,
        users: false,
        loans: false,
        reports: false,
      },
      notes: "",
      history: [
        {
          icon: "fa-right-to-bracket",
          title: "Login realizado",
          text: "Acesso ao catálogo digital.",
          date: "18/08/2026 às 13:08",
        },
      ],
    },
    ,
    {
      id: 7,
      name: "João Pedro Almeida",
      email: "joaopedro@email.com",
      phone: "(64) 99812-4570",
      location: "Pires do Rio - GO",
      role: "reader",
      status: "active",
      createdAt: "2026-08-14",
      lastAccessAt: "2026-09-06T11:42:00-03:00",
      lastAccessLabel: "Hoje às 11:42",
      permissions: {
        catalog: true,
        users: false,
        loans: false,
        reports: false,
      },
      notes: "Leitor frequente do acervo digital.",
      history: [
        {
          icon: "fa-right-to-bracket",
          title: "Login realizado",
          text: "Acesso ao catálogo digital.",
          date: "Hoje às 11:42",
        },
      ],
    },
    {
      id: 8,
      name: "Fernanda Rocha",
      email: "fernanda.rocha@email.com",
      phone: "(64) 99254-8031",
      location: "Pires do Rio - GO",
      role: "reader",
      status: "active",
      createdAt: "2026-07-11",
      lastAccessAt: "2026-09-05T18:26:00-03:00",
      lastAccessLabel: "Ontem às 18:26",
      permissions: {
        catalog: true,
        users: false,
        loans: false,
        reports: false,
      },
      notes: "",
      history: [
        {
          icon: "fa-magnifying-glass",
          title: "Pesquisa no acervo",
          text: "Consulta de livros disponíveis.",
          date: "Ontem às 18:28",
        },
      ],
    },
    {
      id: 9,
      name: "Lucas Martins",
      email: "lucas.martins@email.com",
      phone: "(64) 99126-3340",
      location: "Urutaí - GO",
      role: "reader",
      status: "blocked",
      createdAt: "2026-05-22",
      lastAccessAt: "2026-08-29T16:02:00-03:00",
      lastAccessLabel: "29/08/2026",
      permissions: {
        catalog: true,
        users: false,
        loans: false,
        reports: false,
      },
      notes: "Conta bloqueada temporariamente para conferência cadastral.",
      history: [
        {
          icon: "fa-ban",
          title: "Usuário bloqueado",
          text: "Acesso suspenso pelo administrador.",
          date: "30/08/2026 às 08:10",
        },
      ],
    },
    {
      id: 10,
      name: "Patrícia Oliveira",
      email: "patricia@biblioteca.pr.gov.br",
      phone: "(64) 99902-1177",
      location: "Pires do Rio - GO",
      role: "librarian",
      status: "active",
      createdAt: "2025-11-04",
      lastAccessAt: "2026-09-06T10:08:00-03:00",
      lastAccessLabel: "Hoje às 10:08",
      permissions: { catalog: true, users: false, loans: true, reports: true },
      notes: "Responsável pelo atendimento e controle de empréstimos.",
      history: [
        {
          icon: "fa-arrow-right-arrow-left",
          title: "Empréstimo registrado",
          text: "Novo empréstimo cadastrado no sistema.",
          date: "Hoje às 10:21",
        },
      ],
    },
    {
      id: 11,
      name: "Eduardo Santos",
      email: "eduardo@biblioteca.pr.gov.br",
      phone: "(64) 99890-2046",
      location: "Pires do Rio - GO",
      role: "admin",
      status: "active",
      createdAt: "2025-06-17",
      lastAccessAt: "2026-09-04T14:55:00-03:00",
      lastAccessLabel: "04/09/2026",
      permissions: { catalog: true, users: true, loans: true, reports: true },
      notes: "Administrador auxiliar do sistema.",
      history: [
        {
          icon: "fa-shield-halved",
          title: "Acesso administrativo",
          text: "Consulta ao painel de usuários.",
          date: "04/09/2026 às 14:55",
        },
      ],
    },
    {
      id: 12,
      name: "Beatriz Costa",
      email: "beatriz.costa@email.com",
      phone: "(64) 99335-7708",
      location: "Pires do Rio - GO",
      role: "reader",
      status: "active",
      createdAt: "2026-08-27",
      lastAccessAt: "2026-09-03T19:16:00-03:00",
      lastAccessLabel: "03/09/2026",
      permissions: {
        catalog: true,
        users: false,
        loans: false,
        reports: false,
      },
      notes: "",
      history: [
        {
          icon: "fa-book-open",
          title: "Acervo consultado",
          text: "Consulta à estante digital.",
          date: "03/09/2026 às 19:16",
        },
      ],
    },
    {
      id: 13,
      name: "Renata Gomes",
      email: "renata@biblioteca.pr.gov.br",
      phone: "(64) 99702-4165",
      location: "Pires do Rio - GO",
      role: "librarian",
      status: "active",
      createdAt: "2025-09-09",
      lastAccessAt: "2026-09-06T08:47:00-03:00",
      lastAccessLabel: "Hoje às 08:47",
      permissions: { catalog: true, users: false, loans: true, reports: true },
      notes: "Responsável pela organização do acervo físico e digital.",
      history: [
        {
          icon: "fa-book",
          title: "Acervo consultado",
          text: "Revisão de obras cadastradas.",
          date: "Hoje às 08:52",
        },
      ],
    },
    {
      id: 14,
      name: "Marcos Vinícius",
      email: "marcos.vinicius@email.com",
      phone: "(64) 99677-8801",
      location: "Palmelo - GO",
      role: "reader",
      status: "active",
      createdAt: "2026-06-02",
      lastAccessAt: "2026-09-02T20:11:00-03:00",
      lastAccessLabel: "02/09/2026",
      permissions: {
        catalog: true,
        users: false,
        loans: false,
        reports: false,
      },
      notes: "",
      history: [
        {
          icon: "fa-right-to-bracket",
          title: "Login realizado",
          text: "Acesso ao catálogo digital.",
          date: "02/09/2026 às 20:11",
        },
      ],
    },
  ];

  const state = {
    search: "",
    quickFilter: "all",
    role: "all",
    status: "all",
    createdWithinDays: "all",
    sort: "name",
    view: localStorage.getItem("usuariosView") || "grid",
    page: 1,
    pageSize: Number(localStorage.getItem("usuariosPageSize")) || 12,
    selectedId: 1,
  };

  const $ = (selector, root = document) => root.querySelector(selector);
  const $$ = (selector, root = document) => [
    ...root.querySelectorAll(selector),
  ];

  const els = {
    grid: $("#userGrid"),
    template: $("#userCardTemplate"),
    search: $("#userSearchInput"),
    quickFilters: $("#quickFilters"),
    sort: $("#sortUsersSelect"),
    roleFilter: $("#roleFilter"),
    statusFilter: $("#statusFilter"),
    createdFilter: $("#createdFilter"),
    advancedFilterBtn: $("#advancedFilterBtn"),
    advancedFilters: $("#advancedFilters"),
    clearFiltersBtn: $("#clearFiltersBtn"),
    resetInlineFilters: $("#resetInlineFilters"),
    emptyResetBtn: $("#emptyResetBtn"),
    activeFilterBar: $("#activeFilterBar"),
    activeFilterText: $("#activeFilterText"),
    filterCount: $("#filterCount"),
    emptyState: $("#emptyState"),
    pageSize: $("#pageSizeSelect"),
    pagination: $("#pagination"),
    paginationSummary: $("#paginationSummary"),
    visibleCountLabel: $("#visibleCountLabel"),
    listSummary: $("#listSummary"),
    metricTotal: $("#metricTotal"),
    metricReaders: $("#metricReaders"),
    metricLibrarians: $("#metricLibrarians"),
    metricAdmins: $("#metricAdmins"),
    metricBlocked: $("#metricBlocked"),
    indicators: $("#usersIndicators"),
    toggleIndicatorsBtn: $("#toggleIndicatorsBtn"),
    workspace: $("#usersWorkspace"),
    detailPlaceholder: $("#detailPlaceholder"),
    detailContent: $("#detailContent"),
    detailAvatar: $("#detailAvatar"),
    detailName: $("#detailName"),
    detailStatus: $("#detailStatus"),
    detailRole: $("#detailRole"),
    detailId: $("#detailId"),
    detailFullName: $("#detailFullName"),
    detailCreatedAt: $("#detailCreatedAt"),
    detailEmail: $("#detailEmail"),
    detailLastAccess: $("#detailLastAccess"),
    detailPhone: $("#detailPhone"),
    detailLocation: $("#detailLocation"),
    closeDetailBtn: $("#closeDetailBtn"),
    toggleBlockBtn: $("#toggleBlockBtn"),
    detailTabs: $("#detailTabs"),
    permissionGrid: $("#permissionGrid"),
    activityList: $("#activityList"),
    userNotes: $("#userNotes"),
    notesCounter: $("#notesCounter"),
    saveNotesBtn: $("#saveNotesBtn"),
    passwordModal: $("#passwordModal"),
    passwordUserName: $("#passwordUserName"),
    passwordForm: $("#passwordForm"),
    newPassword: $("#newPassword"),
    togglePasswordBtn: $("#togglePasswordBtn"),
    confirmModal: $("#confirmModal"),
    confirmTitle: $("#confirmTitle"),
    confirmMessage: $("#confirmMessage"),
    confirmActionBtn: $("#confirmActionBtn"),
    confirmCancelBtn: $("#confirmCancelBtn"),
    toastRegion: $("#toastRegion"),
  };

  let confirmCallback = null;

  function normalize(value) {
    return String(value ?? "")
      .normalize("NFD")
      .replace(/[\u0300-\u036f]/g, "")
      .toLowerCase()
      .trim();
  }

  function initials(name) {
    return name
      .trim()
      .split(/\s+/)
      .slice(0, 2)
      .map((part) => part[0]?.toUpperCase() || "")
      .join("");
  }

  function formatDate(iso) {
    if (!iso) return "—";
    const [year, month, day] = iso.split("-");
    return `${day}/${month}/${year}`;
  }

  function daysSince(isoDate) {
    const base = new Date("2026-09-06T12:00:00-03:00");
    const created = new Date(`${isoDate}T00:00:00-03:00`);
    return Math.floor((base - created) / 86400000);
  }

  function roleClass(role) {
    return roleLabels[role] ? role : "reader";
  }

  function statusClass(status) {
    return statusLabels[status] ? status : "pending";
  }

  function filteredUsers() {
    const term = normalize(state.search);

    return users
      .filter((user) => {
        const searchable = normalize(
          `${user.id} ${user.name} ${user.email} ${user.phone} ${user.location}`,
        );
        if (term && !searchable.includes(term)) return false;

        if (state.quickFilter === "pending" && user.status !== "pending")
          return false;
        if (state.quickFilter === "blocked" && user.status !== "blocked")
          return false;
        if (state.quickFilter === "librarian" && user.role !== "librarian")
          return false;
        if (state.quickFilter === "reader" && user.role !== "reader")
          return false;

        if (state.role !== "all" && user.role !== state.role) return false;
        if (state.status !== "all" && user.status !== state.status)
          return false;
        if (
          state.createdWithinDays !== "all" &&
          daysSince(user.createdAt) > Number(state.createdWithinDays)
        )
          return false;

        return true;
      })
      .sort((a, b) => {
        if (state.sort === "recent")
          return new Date(b.createdAt) - new Date(a.createdAt);
        if (state.sort === "lastAccess")
          return new Date(b.lastAccessAt) - new Date(a.lastAccessAt);
        return a.name.localeCompare(b.name, "pt-BR", { sensitivity: "base" });
      });
  }

  function renderMetrics() {
    els.metricTotal.textContent = users.length;
    els.metricReaders.textContent = users.filter(
      (u) => u.role === "reader",
    ).length;
    els.metricLibrarians.textContent = users.filter(
      (u) => u.role === "librarian",
    ).length;
    els.metricAdmins.textContent = users.filter(
      (u) => u.role === "admin",
    ).length;
    els.metricBlocked.textContent = users.filter(
      (u) => u.status === "blocked",
    ).length;
  }

  function renderCards() {
    const filtered = filteredUsers();
    const totalPages = Math.max(1, Math.ceil(filtered.length / state.pageSize));
    if (state.page > totalPages) state.page = totalPages;

    const start = (state.page - 1) * state.pageSize;
    const pageUsers = filtered.slice(start, start + state.pageSize);

    els.grid.replaceChildren();
    pageUsers.forEach((user) => els.grid.appendChild(buildUserCard(user)));

    els.emptyState.hidden = filtered.length !== 0;
    els.grid.hidden = filtered.length === 0;
    els.visibleCountLabel.textContent = `(${filtered.length})`;
    els.listSummary.textContent =
      filtered.length === users.length
        ? "Selecione um usuário para abrir seus dados e permissões."
        : `${filtered.length} de ${users.length} usuários correspondem aos filtros atuais.`;

    if (filtered.length === 0) {
      els.paginationSummary.textContent = "Nenhum usuário para exibir";
    } else {
      const from = start + 1;
      const to = Math.min(start + state.pageSize, filtered.length);
      els.paginationSummary.textContent = `Exibindo ${from}–${to} de ${filtered.length} usuários`;
    }

    renderPagination(filtered.length);
    renderFilterState();
    applyView();
  }

  function buildUserCard(user) {
    const fragment = els.template.content.cloneNode(true);
    const card = $(".user-card", fragment);
    card.dataset.userId = String(user.id);
    if (user.id === state.selectedId) card.classList.add("selected");

    const avatar = $(".user-avatar", fragment);
    avatar.textContent = initials(user.name);
    avatar.dataset.tone = String(((user.id - 1) % 6) + 1);

    $(".card-name", fragment).textContent = user.name;
    $(".card-email", fragment).textContent = user.email;
    $(".card-id", fragment).textContent = `ID: ${user.id}`;

    const role = $(".card-role", fragment);
    role.textContent = roleLabels[user.role];
    role.classList.add(roleClass(user.role));

    const status = $(".card-status", fragment);
    status.classList.add(statusClass(user.status));
    $("span", status).textContent = statusLabels[user.status];

    $(".card-last-access", fragment).textContent =
      user.lastAccessLabel || "Sem acesso registrado";

    if (user.protected) {
      const deleteButton = $('[data-action="delete"]', fragment);
      deleteButton.disabled = true;
      deleteButton.title = "Conta administrativa protegida";
      deleteButton.setAttribute(
        "aria-label",
        "Conta protegida contra exclusão",
      );
    }

    card.addEventListener("click", (event) => {
      const actionButton = event.target.closest("[data-action]");
      if (actionButton) {
        event.stopPropagation();
        handleCardAction(actionButton.dataset.action, user.id);
        return;
      }
      if (!event.target.closest(".card-menu")) selectUser(user.id);
    });

    card.addEventListener("keydown", (event) => {
      if (
        (event.key === "Enter" || event.key === " ") &&
        !event.target.closest("button")
      ) {
        event.preventDefault();
        selectUser(user.id);
      }
    });

    $(".card-menu", fragment).addEventListener("click", (event) => {
      event.stopPropagation();
      showToast(
        "Ações disponíveis",
        "Use os botões do cartão para visualizar, redefinir senha ou excluir.",
      );
    });

    return fragment;
  }

  function renderPagination(totalItems) {
    const totalPages = Math.max(1, Math.ceil(totalItems / state.pageSize));
    els.pagination.replaceChildren();

    const makeButton = (label, page, options = {}) => {
      const button = document.createElement("button");
      button.type = "button";
      button.innerHTML = options.icon
        ? `<i class="fa-solid ${options.icon}"></i>`
        : label;
      if (options.active) button.classList.add("active");
      if (options.disabled) button.disabled = true;
      button.setAttribute("aria-label", options.aria || `Página ${page}`);
      button.addEventListener("click", () => {
        state.page = page;
        renderCards();
        els.grid.scrollIntoView({ behavior: "smooth", block: "start" });
      });
      return button;
    };

    els.pagination.appendChild(
      makeButton("", Math.max(1, state.page - 1), {
        icon: "fa-chevron-left",
        aria: "Página anterior",
        disabled: state.page === 1 || totalItems === 0,
      }),
    );

    const pages = pageWindow(state.page, totalPages);
    pages.forEach((page) => {
      if (page === "...") {
        const span = document.createElement("span");
        span.textContent = "…";
        els.pagination.appendChild(span);
      } else {
        els.pagination.appendChild(
          makeButton(String(page), page, { active: page === state.page }),
        );
      }
    });

    els.pagination.appendChild(
      makeButton("", Math.min(totalPages, state.page + 1), {
        icon: "fa-chevron-right",
        aria: "Próxima página",
        disabled: state.page === totalPages || totalItems === 0,
      }),
    );
  }

  function pageWindow(current, total) {
    if (total <= 5) return Array.from({ length: total }, (_, i) => i + 1);
    if (current <= 3) return [1, 2, 3, 4, "...", total];
    if (current >= total - 2)
      return [1, "...", total - 3, total - 2, total - 1, total];
    return [1, "...", current - 1, current, current + 1, "...", total];
  }

  function renderFilterState() {
    const labels = [];
    if (state.search) labels.push(`Busca: “${state.search}”`);
    if (state.quickFilter !== "all")
      labels.push(`Filtro rápido: ${quickFilterLabel(state.quickFilter)}`);
    if (state.role !== "all") labels.push(`Perfil: ${roleLabels[state.role]}`);
    if (state.status !== "all")
      labels.push(`Status: ${statusLabels[state.status]}`);
    if (state.createdWithinDays !== "all")
      labels.push(`Cadastro: últimos ${state.createdWithinDays} dias`);

    const advancedCount = [
      state.role,
      state.status,
      state.createdWithinDays,
    ].filter((value) => value !== "all").length;
    els.filterCount.hidden = advancedCount === 0;
    els.filterCount.textContent = advancedCount;
    els.activeFilterBar.hidden = labels.length === 0;
    els.activeFilterText.textContent = labels.join(" • ");
  }

  function quickFilterLabel(filter) {
    return (
      {
        pending: "Pendentes",
        blocked: "Bloqueados",
        librarian: "Bibliotecários",
        reader: "Leitores",
      }[filter] || "Todos"
    );
  }

  function applyView() {
    const listMode = state.view === "list";
    els.grid.classList.toggle("list-view", listMode);
    $$(".view-switcher button").forEach((button) => {
      const active = button.dataset.view === state.view;
      button.classList.toggle("active", active);
      button.setAttribute("aria-pressed", String(active));
    });
  }

  function selectUser(id) {
    const user = users.find((item) => item.id === id);
    if (!user) return;
    state.selectedId = id;
    els.workspace.classList.remove("details-hidden");
    renderCards();
    renderDetails(user);
  }

  function renderDetails(user) {
    els.detailPlaceholder.hidden = true;
    els.detailContent.hidden = false;

    els.detailAvatar.textContent = initials(user.name);
    els.detailAvatar.dataset.tone = String(((user.id - 1) % 6) + 1);
    els.detailName.textContent = user.name;
    els.detailId.textContent = `ID: ${user.id}`;
    els.detailFullName.textContent = user.name;
    els.detailCreatedAt.textContent = formatDate(user.createdAt);
    els.detailEmail.textContent = user.email;
    els.detailLastAccess.textContent =
      user.lastAccessLabel || "Sem acesso registrado";
    els.detailPhone.textContent = user.phone || "Não informado";
    els.detailLocation.textContent = user.location || "Não informada";

    els.detailRole.className = `role-badge ${roleClass(user.role)}`;
    els.detailRole.textContent = roleLabels[user.role];

    els.detailStatus.className = `status-pill ${statusClass(user.status)}`;
    els.detailStatus.innerHTML = `<i></i><span>${statusLabels[user.status]}</span>`;

    renderPermissions(user);
    renderHistory(user);
    els.userNotes.value = user.notes || "";
    updateNotesCounter();

    const blockText = $("span", els.toggleBlockBtn);
    if (user.status === "blocked") {
      blockText.textContent = "Desbloquear usuário";
      $("i", els.toggleBlockBtn).className = "fa-solid fa-unlock";
      els.toggleBlockBtn.classList.remove("danger");
    } else {
      blockText.textContent = "Bloquear usuário";
      $("i", els.toggleBlockBtn).className = "fa-solid fa-ban";
      els.toggleBlockBtn.classList.add("danger");
    }
    els.toggleBlockBtn.disabled = Boolean(user.protected);
    els.toggleBlockBtn.title = user.protected
      ? "A conta administrativa principal não pode ser bloqueada"
      : "";
  }

  function renderPermissions(user) {
    const readerLocked = new Set(["users", "loans", "reports"]);

    if (user.role === "reader") {
      user.permissions.users = false;
      user.permissions.loans = false;
      user.permissions.reports = false;
    }

    $$("[data-permission]", els.permissionGrid).forEach((button) => {
      const key = button.dataset.permission;
      const enabled = Boolean(user.permissions[key]);
      const lockedByRole = user.role === "reader" && readerLocked.has(key);
      const locked = Boolean(user.protected) || lockedByRole;

      button.classList.toggle("on", enabled);
      button.classList.toggle("locked", lockedByRole);
      button.setAttribute("aria-checked", String(enabled));
      button.disabled = locked;

      if (user.protected) {
        button.title = "Permissões da conta principal são obrigatórias";
      } else if (lockedByRole) {
        button.title =
          "Permissão bloqueada automaticamente para o perfil Leitor";
      } else {
        button.title = "Clique para alterar esta permissão";
      }
    });
  }

  function renderHistory(user) {
    els.activityList.replaceChildren();
    const history = user.history?.length
      ? user.history
      : [
          {
            icon: "fa-clock",
            title: "Sem histórico",
            text: "Nenhuma atividade adicional registrada neste protótipo.",
            date: "—",
          },
        ];

    history.forEach((item) => {
      const li = document.createElement("li");
      li.className = "activity-item";
      li.innerHTML = `
        <span class="activity-icon"><i class="fa-solid ${item.icon}"></i></span>
        <div class="activity-content">
          <strong>${escapeHtml(item.title)}</strong>
          <p>${escapeHtml(item.text)}</p>
          <small>${escapeHtml(item.date)}</small>
        </div>`;
      els.activityList.appendChild(li);
    });
  }

  function selectedUser() {
    return users.find((user) => user.id === state.selectedId) || null;
  }

  function handleCardAction(action, id) {
    selectUser(id);
    if (action === "view") return;
    if (action === "password")
      openPasswordModal(users.find((user) => user.id === id));
    if (action === "delete")
      requestDelete(users.find((user) => user.id === id));
  }

  function openModal(modal) {
    modal.hidden = false;
    document.body.classList.add("modal-open");
    requestAnimationFrame(() => $("input, select, button", modal)?.focus());
  }

  function closeModal(modal) {
    modal.hidden = true;
    if ($$(".modal-backdrop:not([hidden])").length === 0)
      document.body.classList.remove("modal-open");
  }

  function openPasswordModal(user) {
    if (!user) return;
    state.selectedId = user.id;
    els.passwordUserName.textContent = user.name;
    els.passwordForm.reset();
    els.newPassword.type = "password";
    $("i", els.togglePasswordBtn).className = "fa-regular fa-eye";
    updatePasswordRules("");
    clearFormErrors(els.passwordForm);
    openModal(els.passwordModal);
    setTimeout(() => els.newPassword.focus(), 0);
  }

  function passwordChecks(value) {
    return {
      length: value.length >= 6,
      upper: /[A-ZÁÀÃÂÉÊÍÓÔÕÚÇ]/.test(value),
      lower: /[a-záàãâéêíóôõúç]/.test(value),
      number: /\d/.test(value),
      special: /[^A-Za-zÀ-ÿ0-9\s]/.test(value),
    };
  }

  function updatePasswordRules(value) {
    const checks = passwordChecks(value);
    Object.entries(checks).forEach(([key, valid]) => {
      $(`[data-rule="${key}"]`, $("#passwordRules"))?.classList.toggle(
        "valid",
        valid,
      );
    });
    return Object.values(checks).every(Boolean);
  }

  function savePassword(event) {
    event.preventDefault();
    const value = els.newPassword.value;
    clearFormErrors(els.passwordForm);
    if (!updatePasswordRules(value)) {
      setFieldError(
        els.newPassword,
        "A senha precisa atender a todos os critérios acima.",
      );
      return;
    }
    const user = selectedUser();
    if (!user) return;
    user.history = [
      {
        icon: "fa-key",
        title: "Senha redefinida",
        text: "A senha de acesso foi alterada pelo administrador.",
        date: "Hoje",
      },
      ...(user.history || []),
    ];
    closeModal(els.passwordModal);
    renderHistory(user);
    showToast("Senha redefinida", `A senha de ${user.name} foi atualizada.`);
  }

  function requestDelete(user) {
    if (!user) return;
    if (user.protected) {
      showToast(
        "Ação protegida",
        "A conta administrativa principal não pode ser excluída.",
        "warning",
      );
      return;
    }
    openConfirm({
      title: "Excluir usuário?",
      message: `O cadastro de ${user.name} será removido deste protótipo. Essa ação não pode ser desfeita.`,
      actionLabel: "Excluir usuário",
      onConfirm: () => {
        const index = users.findIndex((item) => item.id === user.id);
        if (index >= 0) users.splice(index, 1);
        if (state.selectedId === user.id)
          state.selectedId = users[0]?.id ?? null;
        renderAll();
        if (state.selectedId) renderDetails(selectedUser());
        else clearDetails();
        showToast(
          "Usuário excluído",
          `${user.name} foi removido do protótipo.`,
        );
      },
    });
  }

  function requestBlockToggle() {
    const user = selectedUser();
    if (!user) return;
    if (user.protected) {
      showToast(
        "Ação protegida",
        "A conta administrativa principal não pode ser bloqueada.",
        "warning",
      );
      return;
    }
    const blocking = user.status !== "blocked";
    openConfirm({
      title: blocking ? "Bloquear usuário?" : "Desbloquear usuário?",
      message: blocking
        ? `${user.name} ficará impedido de acessar o sistema até ser desbloqueado.`
        : `${user.name} voltará a ter acesso conforme as permissões do perfil.`,
      actionLabel: blocking ? "Bloquear" : "Desbloquear",
      onConfirm: () => {
        user.status = blocking ? "blocked" : "active";
        user.history = [
          {
            icon: blocking ? "fa-ban" : "fa-unlock",
            title: blocking ? "Usuário bloqueado" : "Usuário desbloqueado",
            text: blocking
              ? "Acesso ao sistema suspenso."
              : "Acesso ao sistema restaurado.",
            date: "Hoje",
          },
          ...(user.history || []),
        ];
        renderAll();
        renderDetails(user);
        showToast(
          blocking ? "Usuário bloqueado" : "Usuário desbloqueado",
          `${user.name}: status atualizado.`,
        );
      },
    });
  }

  function openConfirm({ title, message, actionLabel, onConfirm }) {
    els.confirmTitle.textContent = title;
    els.confirmMessage.textContent = message;
    els.confirmActionBtn.textContent = actionLabel;
    confirmCallback = onConfirm;
    openModal(els.confirmModal);
  }

  function clearDetails() {
    state.selectedId = null;
    els.detailContent.hidden = true;
    els.detailPlaceholder.hidden = false;
  }

  function clearFilters() {
    state.search = "";
    state.quickFilter = "all";
    state.role = "all";
    state.status = "all";
    state.createdWithinDays = "all";
    state.page = 1;
    els.search.value = "";
    els.roleFilter.value = "all";
    els.statusFilter.value = "all";
    els.createdFilter.value = "all";
    $$("button", els.quickFilters).forEach((button) =>
      button.classList.toggle("active", button.dataset.filter === "all"),
    );
    renderCards();
  }

  function showToast(title, message, type = "success") {
    const toast = document.createElement("div");
    toast.className = `toast ${type}`;
    const icon =
      type === "error"
        ? "fa-circle-xmark"
        : type === "warning"
          ? "fa-triangle-exclamation"
          : "fa-circle-check";
    toast.innerHTML = `
      <span class="toast-icon"><i class="fa-solid ${icon}"></i></span>
      <div><strong>${escapeHtml(title)}</strong><span>${escapeHtml(message)}</span></div>
      <button type="button" aria-label="Fechar notificação"><i class="fa-solid fa-xmark"></i></button>`;
    $("button", toast).addEventListener("click", () => toast.remove());
    els.toastRegion.appendChild(toast);
    setTimeout(() => toast.remove(), 4200);
  }

  function escapeHtml(value) {
    return String(value)
      .replaceAll("&", "&amp;")
      .replaceAll("<", "&lt;")
      .replaceAll(">", "&gt;")
      .replaceAll('"', "&quot;")
      .replaceAll("'", "&#039;");
  }

  function updateNotesCounter() {
    els.notesCounter.textContent = `${els.userNotes.value.length}/500`;
  }

  function saveNotes() {
    const user = selectedUser();
    if (!user) return;
    user.notes = els.userNotes.value.trim();
    user.history = [
      {
        icon: "fa-comment",
        title: "Observação atualizada",
        text: "Uma observação interna foi registrada no perfil.",
        date: "Hoje",
      },
      ...(user.history || []),
    ];
    renderHistory(user);
    showToast(
      "Observação salva",
      `Anotação interna de ${user.name} atualizada.`,
    );
  }

  function renderAll() {
    renderMetrics();
    renderCards();
  }

  // Search and filters
  let searchTimer;
  els.search.addEventListener("input", () => {
    clearTimeout(searchTimer);
    searchTimer = setTimeout(() => {
      state.search = els.search.value.trim();
      state.page = 1;
      renderCards();
    }, 180);
  });

  document.addEventListener("keydown", (event) => {
    if ((event.ctrlKey || event.metaKey) && event.key.toLowerCase() === "k") {
      event.preventDefault();
      els.search.focus();
      els.search.select();
    }
    if (event.key === "Escape") {
      const openModalEl = $$(".modal-backdrop:not([hidden])").at(-1);
      if (openModalEl) closeModal(openModalEl);
    }
  });

  els.quickFilters.addEventListener("click", (event) => {
    const button = event.target.closest("button[data-filter]");
    if (!button) return;
    state.quickFilter = button.dataset.filter;
    state.page = 1;
    $$("button", els.quickFilters).forEach((item) =>
      item.classList.toggle("active", item === button),
    );
    renderCards();
  });

  els.sort.addEventListener("change", () => {
    state.sort = els.sort.value;
    state.page = 1;
    renderCards();
  });

  [els.roleFilter, els.statusFilter, els.createdFilter].forEach((select) => {
    select.addEventListener("change", () => {
      state.role = els.roleFilter.value;
      state.status = els.statusFilter.value;
      state.createdWithinDays = els.createdFilter.value;
      state.page = 1;
      renderCards();
    });
  });

  els.advancedFilterBtn.addEventListener("click", () => {
    const willOpen = els.advancedFilters.hidden;
    els.advancedFilters.hidden = !willOpen;
    els.advancedFilterBtn.setAttribute("aria-expanded", String(willOpen));
  });

  [els.clearFiltersBtn, els.resetInlineFilters, els.emptyResetBtn].forEach(
    (button) => button.addEventListener("click", clearFilters),
  );

  // View / page size
  $$(".view-switcher button").forEach((button) => {
    button.addEventListener("click", () => {
      state.view = button.dataset.view;
      localStorage.setItem("usuariosView", state.view);
      applyView();
    });
  });

  els.pageSize.value = String(state.pageSize);
  els.pageSize.addEventListener("change", () => {
    state.pageSize = Number(els.pageSize.value);
    state.page = 1;
    localStorage.setItem("usuariosPageSize", String(state.pageSize));
    renderCards();
  });

  // Indicators
  els.toggleIndicatorsBtn.addEventListener("click", () => {
    const hidden = !els.indicators.hidden;
    els.indicators.hidden = hidden;
    els.toggleIndicatorsBtn.setAttribute("aria-expanded", String(!hidden));
    $("span", els.toggleIndicatorsBtn).textContent = hidden
      ? "Exibir indicadores"
      : "Ocultar indicadores";
  });

  // Details
  els.closeDetailBtn.addEventListener("click", () => {
    clearDetails();
    els.workspace.classList.add("details-hidden");
    renderCards();
  });

  els.detailTabs.addEventListener("click", (event) => {
    const button = event.target.closest("button[data-tab]");
    if (!button) return;
    $$("button[data-tab]", els.detailTabs).forEach((item) =>
      item.classList.toggle("active", item === button),
    );
    $$(".detail-tab-panel").forEach((panel) => {
      const active = panel.dataset.panel === button.dataset.tab;
      panel.hidden = !active;
      panel.classList.toggle("active", active);
    });
  });

  els.permissionGrid.addEventListener("click", (event) => {
    const button = event.target.closest("[data-permission]");
    const user = selectedUser();
    if (!button || !user || user.protected) return;
    const key = button.dataset.permission;
    if (user.role === "reader" && ["users", "loans", "reports"].includes(key)) {
      showToast(
        "Permissão bloqueada",
        "O perfil Leitor não pode receber esta permissão.",
        "warning",
      );
      return;
    }
    user.permissions[key] = !user.permissions[key];
    renderPermissions(user);
    showToast(
      "Permissão atualizada",
      `${user.name}: ${button.closest(".permission-card").querySelector("strong").textContent}.`,
    );
  });

  els.userNotes.addEventListener("input", updateNotesCounter);
  els.saveNotesBtn.addEventListener("click", saveNotes);
  els.toggleBlockBtn.addEventListener("click", requestBlockToggle);

  // Security actions
  $("#resetPasswordBtn").addEventListener(
    "click",
    () => selectedUser() && openPasswordModal(selectedUser()),
  );

  // Password
  els.newPassword.addEventListener("input", () =>
    updatePasswordRules(els.newPassword.value),
  );
  els.togglePasswordBtn.addEventListener("click", () => {
    const show = els.newPassword.type === "password";
    els.newPassword.type = show ? "text" : "password";
    $("i", els.togglePasswordBtn).className = show
      ? "fa-regular fa-eye-slash"
      : "fa-regular fa-eye";
    els.togglePasswordBtn.setAttribute(
      "aria-label",
      show ? "Ocultar senha" : "Mostrar senha",
    );
  });
  els.passwordForm.addEventListener("submit", savePassword);

  // Generic modal close
  $$("[data-close-modal]").forEach((button) => {
    button.addEventListener("click", () =>
      closeModal(document.getElementById(button.dataset.closeModal)),
    );
  });
  $$(".modal-backdrop").forEach((backdrop) => {
    backdrop.addEventListener("mousedown", (event) => {
      if (event.target === backdrop) closeModal(backdrop);
    });
  });

  // Confirm modal
  els.confirmCancelBtn.addEventListener("click", () => {
    confirmCallback = null;
    closeModal(els.confirmModal);
  });
  els.confirmActionBtn.addEventListener("click", () => {
    const callback = confirmCallback;
    confirmCallback = null;
    closeModal(els.confirmModal);
    callback?.();
  });

  // Initial state
  els.sort.value = state.sort;
  renderAll();
  if (state.selectedId) renderDetails(selectedUser());
})();
