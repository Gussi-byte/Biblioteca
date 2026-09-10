(() => {
  "use strict";

  /* =========================================================
     CONFIGURAÇÕES
  ========================================================= */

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
    admin: {
      catalog: true,
      users: true,
      loans: true,
      reports: true,
    },

    librarian: {
      catalog: true,
      users: false,
      loans: true,
      reports: true,
    },

    reader: {
      catalog: true,
      users: false,
      loans: false,
      reports: false,
    },
  };

  const MEMBER_CODE_PREFIX = "BIB";

  /*
   * Até 1440px o painel de detalhes
   * passa a funcionar como popup.
   */
  const DETAIL_POPUP_BREAKPOINT = 1440;

  /*
   * Até 600px a visualização é
   * obrigatoriamente em grade.
   */
  const MOBILE_GRID_BREAKPOINT = 600;

  /* =========================================================
     USUÁRIOS DO PROTÓTIPO
  ========================================================= */

  const users = [
    {
      id: 1,

      name: "Gustavo Henrique",

      email: "gustavo@biblioteca.pr.gov.br",

      phone: "(64) 99999-1234",

      role: "admin",

      status: "active",

      createdAt: "2024-01-10",

      lastAccessAt: "2026-09-06T14:32:00-03:00",

      protected: true,

      notes: "Conta administrativa principal do sistema.",

      history: [
        {
          icon: "fa-right-to-bracket",

          title: "Login realizado",

          text: "Acesso ao painel administrativo.",

          date: "06/09/2026 às 14:32",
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

      role: "librarian",

      status: "active",

      createdAt: "2025-03-18",

      lastAccessAt: "2026-09-05T10:21:00-03:00",

      notes: "Responsável pelo atendimento e organização do acervo.",

      history: [
        {
          icon: "fa-right-to-bracket",

          title: "Login realizado",

          text: "Acesso ao módulo de empréstimos.",

          date: "05/09/2026 às 10:21",
        },
      ],
    },

    {
      id: 3,

      name: "Maria Aparecida",

      email: "maria@biblioteca.pr.gov.br",

      phone: "(64) 99771-1030",

      role: "librarian",

      status: "pending",

      createdAt: "2026-08-19",

      lastAccessAt: "2026-08-19T08:45:00-03:00",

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

      role: "reader",

      status: "active",

      createdAt: "2026-07-28",

      lastAccessAt: "2026-09-06T09:15:00-03:00",

      notes: "",

      history: [
        {
          icon: "fa-right-to-bracket",

          title: "Login realizado",

          text: "Consulta ao catálogo digital.",

          date: "06/09/2026 às 09:15",
        },

        {
          icon: "fa-magnifying-glass",

          title: "Pesquisa no acervo",

          text: "Consulta de títulos por autor.",

          date: "06/09/2026 às 09:18",
        },
      ],
    },

    {
      id: 5,

      name: "Rafael Pereira",

      email: "rafael@email.com",

      phone: "(64) 99210-7750",

      role: "reader",

      status: "blocked",

      blockedAt: "2026-08-13",

      createdAt: "2026-05-07",

      lastAccessAt: "2026-08-12T17:11:00-03:00",

      notes: "Acesso bloqueado para revisão cadastral.",

      history: [
        {
          icon: "fa-ban",

          title: "Usuário bloqueado",

          text: "Acesso temporariamente suspenso.",

          date: "13/08/2026 às 08:03",
        },
      ],
    },

    {
      id: 6,

      name: "Carla Mendes",

      email: "carla@email.com",

      phone: "(64) 99130-6651",

      role: "reader",

      status: "active",

      createdAt: "2026-08-01",

      lastAccessAt: "2026-08-18T13:08:00-03:00",

      notes: "",

      history: [],
    },

    {
      id: 7,

      name: "João Pedro Almeida",

      email: "joaopedro@email.com",

      phone: "(64) 99812-4570",

      role: "reader",

      status: "active",

      createdAt: "2026-08-14",

      lastAccessAt: "2026-09-06T11:42:00-03:00",

      notes: "Leitor frequente do acervo digital.",

      history: [],
    },

    {
      id: 8,

      name: "Fernanda Rocha",

      email: "fernanda.rocha@email.com",

      phone: "(64) 99254-8031",

      role: "reader",

      status: "active",

      createdAt: "2026-07-11",

      lastAccessAt: "2026-09-05T18:26:00-03:00",

      notes: "",

      history: [],
    },

    {
      id: 9,

      name: "Lucas Martins",

      email: "lucas.martins@email.com",

      phone: "(64) 99126-3340",

      role: "reader",

      status: "blocked",

      blockedAt: "2026-08-30",

      createdAt: "2026-05-22",

      lastAccessAt: "2026-08-29T16:02:00-03:00",

      notes: "Conta bloqueada temporariamente para conferência cadastral.",

      history: [],
    },

    {
      id: 10,

      name: "Patrícia Oliveira",

      email: "patricia@biblioteca.pr.gov.br",

      phone: "(64) 99902-1177",

      role: "librarian",

      status: "active",

      createdAt: "2025-11-04",

      lastAccessAt: "2026-09-06T10:08:00-03:00",

      notes: "Responsável pelo atendimento e controle de empréstimos.",

      history: [],
    },

    {
      id: 11,

      name: "Eduardo Santos",

      email: "eduardo@biblioteca.pr.gov.br",

      phone: "(64) 99890-2046",

      role: "admin",

      status: "active",

      createdAt: "2025-06-17",

      lastAccessAt: "2026-09-04T14:55:00-03:00",

      notes: "Administrador auxiliar do sistema.",

      history: [],
    },

    {
      id: 12,

      name: "Beatriz Costa",

      email: "beatriz.costa@email.com",

      phone: "(64) 99335-7708",

      role: "reader",

      status: "active",

      createdAt: "2026-08-27",

      lastAccessAt: "2026-09-03T19:16:00-03:00",

      notes: "",

      history: [],
    },

    {
      id: 13,

      name: "Renata Gomes",

      email: "renata@biblioteca.pr.gov.br",

      phone: "(64) 99702-4165",

      role: "librarian",

      status: "active",

      createdAt: "2025-09-09",

      lastAccessAt: "2026-09-06T08:47:00-03:00",

      notes: "Responsável pela organização do acervo físico e digital.",

      history: [],
    },

    {
      id: 14,

      name: "Marcos Vinícius",

      email: "marcos.vinicius@email.com",

      phone: "(64) 99677-8801",

      role: "reader",

      status: "active",

      createdAt: "2026-06-02",

      lastAccessAt: "2026-09-02T20:11:00-03:00",

      notes: "",

      history: [],
    },
  ];

  /* =========================================================
     IDENTIFICAÇÃO / CARTEIRINHA
  ========================================================= */

  function buildMemberCode(user) {
    const year =
      String(user.createdAt || "").slice(0, 4) ||
      String(new Date().getFullYear());

    return (
      `${MEMBER_CODE_PREFIX}-` +
      `${year}-` +
      `${String(user.id).padStart(6, "0")}`
    );
  }

  /*
   * Completa os campos derivados.
   */
  users.forEach((user) => {
    if (!user.memberCode) {
      user.memberCode = buildMemberCode(user);
    }

    if (!user.permissions) {
      user.permissions = {
        ...defaultPermissions[user.role],
      };
    }

    if (user.notes === undefined) {
      user.notes = "";
    }

    if (!user.history) {
      user.history = [];
    }
  });

  /* =========================================================
     ESTADO
  ========================================================= */

  const savedView = localStorage.getItem("usuariosView");

  const savedPageSize = Number(localStorage.getItem("usuariosPageSize"));

  const state = {
    search: "",

    role: "all",

    status: "all",

    createdWithinDays: "all",

    sort: "name",

    view: ["grid", "list"].includes(savedView) ? savedView : "grid",

    page: 1,

    pageSize: [6, 9, 12].includes(savedPageSize) ? savedPageSize : 12,

    /*
     * Usuário aberto no painel.
     */
    selectedId: null,

    /*
     * Usuário alvo de alteração de cargo,
     * senha, bloqueio etc.
     */
    actionUserId: null,
  };

  /* =========================================================
     HELPERS DOM
  ========================================================= */

  const $ = (selector, root = document) => root.querySelector(selector);

  const $$ = (selector, root = document) => [
    ...root.querySelectorAll(selector),
  ];

  /* =========================================================
     ELEMENTOS
  ========================================================= */

  const els = {
    grid: $("#userGrid"),

    template: $("#userCardTemplate"),

    search: $("#userSearchInput"),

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

    /* =============================
       INDICADORES
    ============================= */

    metricTotal: $("#metricTotal"),

    metricNewMonth: $("#metricNewMonth"),

    metricNewMonthText: $("#metricNewMonthText"),

    metricAccessMonth: $("#metricAccessMonth"),

    metricBlockedMonth: $("#metricBlockedMonth"),

    metricBlockedCurrentText: $("#metricBlockedCurrentText"),

    indicators: $("#usersIndicators"),

    toggleIndicatorsBtn: $("#toggleIndicatorsBtn"),

    /* =============================
       DETALHES
    ============================= */

    workspace: $("#usersWorkspace"),

    detailModalBackdrop: $("#detailModalBackdrop"),

    userDetailsPanel: $("#userDetailsPanel"),

    detailPlaceholder: $("#detailPlaceholder"),

    detailContent: $("#detailContent"),

    detailAvatar: $("#detailAvatar"),

    detailName: $("#detailName"),

    detailStatus: $("#detailStatus"),

    detailRole: $("#detailRole"),

    detailFullName: $("#detailFullName"),

    detailCreatedAt: $("#detailCreatedAt"),

    detailEmail: $("#detailEmail"),

    detailLastAccess: $("#detailLastAccess"),

    detailPhone: $("#detailPhone"),

    detailMemberCode: $("#detailMemberCode"),

    closeDetailBtn: $("#closeDetailBtn"),

    detailMenuTrigger: $("#detailMenuTrigger"),

    detailActionMenu: $("#detailActionMenu"),

    detailTabs: $("#detailTabs"),

    permissionGrid: $("#permissionGrid"),

    activityList: $("#activityList"),

    userNotes: $("#userNotes"),

    notesCounter: $("#notesCounter"),

    saveNotesBtn: $("#saveNotesBtn"),

    /* =============================
       ALTERAR CARGO
    ============================= */

    roleModal: $("#roleModal"),

    roleUserName: $("#roleUserName"),

    roleForm: $("#roleForm"),

    roleSelect: $("#roleSelect"),

    /* =============================
       SENHA
    ============================= */

    passwordModal: $("#passwordModal"),

    passwordUserName: $("#passwordUserName"),

    passwordForm: $("#passwordForm"),

    newPassword: $("#newPassword"),

    togglePasswordBtn: $("#togglePasswordBtn"),

    /* =============================
       CONFIRMAÇÃO
    ============================= */

    confirmModal: $("#confirmModal"),

    confirmTitle: $("#confirmTitle"),

    confirmMessage: $("#confirmMessage"),

    confirmActionBtn: $("#confirmActionBtn"),

    confirmCancelBtn: $("#confirmCancelBtn"),

    /* =============================
       TOAST
    ============================= */

    toastRegion: $("#toastRegion"),
  };

  let confirmCallback = null;

  let lastFocusedElement = null;

  let searchTimer = null;

  let resizeFrame = null;

  /* =========================================================
     NORMALIZAÇÃO
  ========================================================= */

  function normalize(value) {
    return String(value ?? "")
      .normalize("NFD")
      .replace(/[\u0300-\u036f]/g, "")
      .toLowerCase()
      .trim();
  }

  /* =========================================================
     INICIAIS
  ========================================================= */

  function initials(name) {
    return String(name)
      .trim()
      .split(/\s+/)
      .slice(0, 2)
      .map((part) => part[0]?.toUpperCase() || "")
      .join("");
  }

  /* =========================================================
     ESCAPE HTML
  ========================================================= */

  function escapeHtml(value) {
    return String(value)
      .replaceAll("&", "&amp;")
      .replaceAll("<", "&lt;")
      .replaceAll(">", "&gt;")
      .replaceAll('"', "&quot;")
      .replaceAll("'", "&#039;");
  }

  /* =========================================================
     DATAS
  ========================================================= */

  function formatDate(isoDate) {
    if (!isoDate) {
      return "—";
    }

    const [year, month, day] = isoDate.slice(0, 10).split("-");

    return `${day}/` + `${month}/` + `${year}`;
  }

  /*
   * Gera YYYY-MM-DD utilizando o
   * horário local do navegador.
   */
  function localDateKey(date = new Date()) {
    const year = date.getFullYear();

    const month = String(date.getMonth() + 1).padStart(2, "0");

    const day = String(date.getDate()).padStart(2, "0");

    return `${year}-` + `${month}-` + `${day}`;
  }

  /* =========================================================
     ÚLTIMO ACESSO
  ========================================================= */

  function formatLastAccess(value) {
    if (!value) {
      return "Sem acesso registrado";
    }

    const date = new Date(value);

    if (Number.isNaN(date.getTime())) {
      return "Sem acesso registrado";
    }

    const now = new Date();

    const yesterday = new Date(now);

    yesterday.setDate(now.getDate() - 1);

    const time = new Intl.DateTimeFormat("pt-BR", {
      hour: "2-digit",

      minute: "2-digit",
    }).format(date);

    if (localDateKey(date) === localDateKey(now)) {
      return `Hoje às ${time}`;
    }

    if (localDateKey(date) === localDateKey(yesterday)) {
      return `Ontem às ${time}`;
    }

    return formatDate(localDateKey(date));
  }

  function currentActionDateLabel() {
    const time = new Intl.DateTimeFormat("pt-BR", {
      hour: "2-digit",

      minute: "2-digit",
    }).format(new Date());

    return `Hoje às ${time}`;
  }

  function daysSince(isoDate) {
    if (!isoDate) {
      return Infinity;
    }

    const now = new Date();

    const today = new Date(now.getFullYear(), now.getMonth(), now.getDate());

    const created = new Date(`${isoDate}T00:00:00`);

    return Math.floor((today - created) / 86400000);
  }

  function isInCurrentMonth(value) {
    if (!value) {
      return false;
    }

    const date = new Date(value.length === 10 ? `${value}T12:00:00` : value);

    if (Number.isNaN(date.getTime())) {
      return false;
    }

    const now = new Date();

    return (
      date.getFullYear() === now.getFullYear() &&
      date.getMonth() === now.getMonth()
    );
  }

  function currentMonthLabel() {
    const month = new Intl.DateTimeFormat("pt-BR", {
      month: "long",
    }).format(new Date());

    return month.charAt(0).toUpperCase() + month.slice(1);
  }

  /* =========================================================
     PERFIL / STATUS
  ========================================================= */

  function roleClass(role) {
    return roleLabels[role] ? role : "reader";
  }

  function statusClass(status) {
    return statusLabels[status] ? status : "pending";
  }

  /* =========================================================
     BREAKPOINTS
  ========================================================= */

  function isDetailPopupMode() {
    return window.matchMedia(`(max-width: ${DETAIL_POPUP_BREAKPOINT}px)`)
      .matches;
  }

  function isMobileCardMode() {
    return window.matchMedia(`(max-width: ${MOBILE_GRID_BREAKPOINT}px)`)
      .matches;
  }

  /* =========================================================
     USUÁRIOS ATIVOS NA INTERFACE
  ========================================================= */

  function selectedUser() {
    return users.find((user) => user.id === state.selectedId) || null;
  }

  function actionUser() {
    return users.find((user) => user.id === state.actionUserId) || null;
  }

  /* =========================================================
     PAINEL DE DETALHES
     DESKTOP = LATERAL
     NOTEBOOK/MOBILE = POPUP
  ========================================================= */

  function syncDetailPresentation() {
    const detailsOpen = Boolean(state.selectedId);

    const showPopup = isDetailPopupMode() && detailsOpen;

    /*
     * Fundo escurecido/desfocado.
     */
    if (els.detailModalBackdrop) {
      els.detailModalBackdrop.hidden = !showPopup;

      els.detailModalBackdrop.setAttribute("aria-hidden", String(!showPopup));
    }

    /*
     * Impede a página de rolar
     * por trás do popup.
     */
    document.body.classList.toggle("user-detail-modal-open", showPopup);

    /*
     * Quando é popup, o painel recebe
     * semântica de dialog.
     */
    if (showPopup) {
      els.userDetailsPanel.setAttribute("role", "dialog");

      els.userDetailsPanel.setAttribute("aria-modal", "true");
    } else {
      els.userDetailsPanel.removeAttribute("role");

      els.userDetailsPanel.removeAttribute("aria-modal");
    }
  }

  /* =========================================================
     FILTRAGEM
  ========================================================= */

  function filteredUsers() {
    const term = normalize(state.search);

    return users

      .filter((user) => {
        /*
         * Pesquisa por:
         *
         * identificação
         * nome
         * e-mail
         * telefone
         */
        const searchable = normalize(
          `${user.memberCode} ` +
            `${user.name} ` +
            `${user.email} ` +
            `${user.phone}`,
        );

        if (term && !searchable.includes(term)) {
          return false;
        }

        if (state.role !== "all" && user.role !== state.role) {
          return false;
        }

        if (state.status !== "all" && user.status !== state.status) {
          return false;
        }

        if (
          state.createdWithinDays !== "all" &&
          daysSince(user.createdAt) > Number(state.createdWithinDays)
        ) {
          return false;
        }

        return true;
      })

      .sort((a, b) => {
        /*
         * Mais recentes.
         */
        if (state.sort === "recent") {
          return new Date(b.createdAt) - new Date(a.createdAt);
        }

        /*
         * Último acesso.
         */
        if (state.sort === "lastAccess") {
          const aTime = a.lastAccessAt ? new Date(a.lastAccessAt).getTime() : 0;

          const bTime = b.lastAccessAt ? new Date(b.lastAccessAt).getTime() : 0;

          return bTime - aTime;
        }

        /*
         * Nome A-Z.
         */
        return a.name.localeCompare(b.name, "pt-BR", {
          sensitivity: "base",
        });
      });
  }

  /* =========================================================
     MÉTRICAS
  ========================================================= */

  function renderMetrics() {
    const newThisMonth = users.filter((user) =>
      isInCurrentMonth(user.createdAt),
    ).length;

    const accessedThisMonth = users.filter((user) =>
      isInCurrentMonth(user.lastAccessAt),
    ).length;

    const blockedThisMonth = users.filter((user) =>
      isInCurrentMonth(user.blockedAt),
    ).length;

    const blockedNow = users.filter((user) => user.status === "blocked").length;

    els.metricTotal.textContent = users.length;

    els.metricNewMonth.textContent = newThisMonth;

    els.metricNewMonthText.textContent = `Cadastros em ${currentMonthLabel()}`;

    els.metricAccessMonth.textContent = accessedThisMonth;

    els.metricBlockedMonth.textContent = blockedThisMonth;

    els.metricBlockedCurrentText.textContent = `${blockedNow} bloqueado${
      blockedNow === 1 ? "" : "s"
    } atualmente`;
  }

  /* =========================================================
     CARD DE USUÁRIO
  ========================================================= */

  function buildUserCard(user) {
    const fragment = els.template.content.cloneNode(true);

    const card = $(".user-card", fragment);

    const avatar = $(".user-avatar", fragment);

    const role = $(".card-role", fragment);

    const status = $(".card-status", fragment);

    const actionMenu = $(".action-menu-popover", fragment);

    const menuTrigger = $(".menu-trigger", fragment);

    card.dataset.userId = String(user.id);

    /*
     * Só destaca o card quando
     * seus detalhes estão abertos.
     */
    if (user.id === state.selectedId) {
      card.classList.add("selected");
    }

    /* =============================
       AVATAR
    ============================= */

    avatar.textContent = initials(user.name);

    avatar.dataset.tone = String(((user.id - 1) % 6) + 1);

    /* =============================
       IDENTIDADE
    ============================= */

    $(".card-name", fragment).textContent = user.name;

    $(".card-email", fragment).textContent = user.email;

    $(".card-member-code", fragment).textContent = user.memberCode;

    /* =============================
       DATAS
    ============================= */

    $(".card-created-at", fragment).textContent = formatDate(user.createdAt);

    $(".card-last-access", fragment).textContent = formatLastAccess(
      user.lastAccessAt,
    );

    /* =============================
       CARGO
    ============================= */

    role.textContent = roleLabels[user.role];

    role.classList.add(roleClass(user.role));

    /* =============================
       STATUS
    ============================= */

    status.classList.add(statusClass(user.status));

    $("span", status).textContent = statusLabels[user.status];

    /* =============================
       MENU
    ============================= */

    updateUserActionMenu(actionMenu, user, false);

    /*
     * Clicar no card NÃO abre detalhes.
     *
     * Somente ações explícitas.
     */
    card.addEventListener("click", (event) => {
      const actionButton = event.target.closest("[data-action]");

      if (!actionButton || actionButton.disabled) {
        return;
      }

      event.stopPropagation();

      closeActionMenus();

      handleUserAction(actionButton.dataset.action, user);
    });

    /*
     * Botão ...
     */
    menuTrigger.addEventListener("click", (event) => {
      event.stopPropagation();

      toggleActionMenu(menuTrigger, actionMenu);
    });

    return fragment;
  }

  /* =========================================================
     RENDERIZAR CARDS
  ========================================================= */

  function renderCards() {
    const filtered = filteredUsers();

    const totalPages = Math.max(1, Math.ceil(filtered.length / state.pageSize));

    if (state.page > totalPages) {
      state.page = totalPages;
    }

    const start = (state.page - 1) * state.pageSize;

    const pageUsers = filtered.slice(start, start + state.pageSize);

    els.grid.replaceChildren();

    pageUsers.forEach((user) => {
      els.grid.appendChild(buildUserCard(user));
    });

    /* =============================
       ESTADO VAZIO
    ============================= */

    els.emptyState.hidden = filtered.length !== 0;

    els.grid.hidden = filtered.length === 0;

    /* =============================
       CONTAGEM
    ============================= */

    els.visibleCountLabel.textContent = `(${filtered.length})`;

    if (filtered.length === users.length) {
      els.listSummary.textContent =
        "Use o menu de três pontos para abrir o painel de ações de cada usuário.";
    } else {
      els.listSummary.textContent = `${filtered.length} de ${users.length} usuários correspondem aos filtros atuais.`;
    }

    /* =============================
       PAGINAÇÃO
    ============================= */

    if (!filtered.length) {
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

  /* =========================================================
     FILTROS ATIVOS
  ========================================================= */

  function renderFilterState() {
    const labels = [];

    if (state.search) {
      labels.push(`Busca: “${state.search}”`);
    }

    if (state.role !== "all") {
      labels.push(`Perfil: ${roleLabels[state.role]}`);
    }

    if (state.status !== "all") {
      labels.push(`Status: ${statusLabels[state.status]}`);
    }

    if (state.createdWithinDays !== "all") {
      labels.push(`Cadastro: últimos ${state.createdWithinDays} dias`);
    }

    if (state.sort !== "name") {
      labels.push(
        `Ordenação: ${
          state.sort === "recent" ? "Mais recentes" : "Último acesso"
        }`,
      );
    }

    const advancedCount = [
      state.role !== "all",

      state.status !== "all",

      state.createdWithinDays !== "all",

      state.sort !== "name",
    ].filter(Boolean).length;

    els.filterCount.hidden = advancedCount === 0;

    els.filterCount.textContent = advancedCount;

    els.activeFilterBar.hidden = labels.length === 0;

    els.activeFilterText.textContent = labels.join(" • ");
  }

  /* =========================================================
     LIMPAR FILTROS
  ========================================================= */

  function clearFilters() {
    state.search = "";

    state.role = "all";

    state.status = "all";

    state.createdWithinDays = "all";

    state.sort = "name";

    state.page = 1;

    els.search.value = "";

    els.roleFilter.value = "all";

    els.statusFilter.value = "all";

    els.createdFilter.value = "all";

    els.sort.value = "name";

    renderCards();
  }

  /* =========================================================
     PAGINAÇÃO
  ========================================================= */

  function pageWindow(current, total) {
    if (total <= 5) {
      return Array.from(
        {
          length: total,
        },
        (_, index) => index + 1,
      );
    }

    if (current <= 3) {
      return [1, 2, 3, 4, "...", total];
    }

    if (current >= total - 2) {
      return [1, "...", total - 3, total - 2, total - 1, total];
    }

    return [1, "...", current - 1, current, current + 1, "...", total];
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

      button.disabled = Boolean(options.disabled);

      button.classList.toggle("active", Boolean(options.active));

      button.setAttribute("aria-label", options.aria || `Página ${page}`);

      button.addEventListener("click", () => {
        state.page = page;

        renderCards();

        els.grid.scrollIntoView({
          behavior: "smooth",

          block: "start",
        });
      });

      return button;
    };

    /* =============================
       ANTERIOR
    ============================= */

    els.pagination.appendChild(
      makeButton("", Math.max(1, state.page - 1), {
        icon: "fa-chevron-left",

        aria: "Página anterior",

        disabled: state.page === 1 || totalItems === 0,
      }),
    );

    /* =============================
       NÚMEROS
    ============================= */

    pageWindow(state.page, totalPages).forEach((page) => {
      if (page === "...") {
        const span = document.createElement("span");

        span.textContent = "…";

        els.pagination.appendChild(span);

        return;
      }

      els.pagination.appendChild(
        makeButton(String(page), page, {
          active: page === state.page,
        }),
      );
    });

    /* =============================
       PRÓXIMA
    ============================= */

    els.pagination.appendChild(
      makeButton("", Math.min(totalPages, state.page + 1), {
        icon: "fa-chevron-right",

        aria: "Próxima página",

        disabled: state.page === totalPages || totalItems === 0,
      }),
    );
  }

  /* =========================================================
     GRID / LISTA
  ========================================================= */

  function applyView() {
    /*
     * Mobile:
     *
     * sempre usa grade.
     *
     * A preferência do desktop continua
     * salva no localStorage.
     */
    const effectiveView = isMobileCardMode() ? "grid" : state.view;

    const listMode = effectiveView === "list";

    els.grid.classList.toggle("list-view", listMode);

    $$(".view-switcher button").forEach((button) => {
      const active = button.dataset.view === effectiveView;

      button.classList.toggle("active", active);

      button.setAttribute("aria-pressed", String(active));
    });
  }

  /* =========================================================
     MENU DOS TRÊS PONTOS
  ========================================================= */

  function toggleActionMenu(trigger, menu) {
    if (!trigger || !menu) {
      return;
    }

    const willOpen = menu.hidden;

    /*
     * Fecha qualquer outro menu.
     */
    closeActionMenus(menu);

    menu.hidden = !willOpen;

    trigger.setAttribute("aria-expanded", String(willOpen));

    const menuRoot = trigger.closest(".action-menu");

    const card = trigger.closest(".user-card");

    /*
     * Remove posição anterior.
     */
    menuRoot?.classList.remove("menu-up");

    /*
     * Eleva o card sobre os demais.
     */
    card?.classList.toggle("menu-open", willOpen);

    if (!willOpen) {
      return;
    }

    requestAnimationFrame(() => {
      const rect = menu.getBoundingClientRect();

      /*
       * Se não há espaço abaixo,
       * abre o menu para cima.
       */
      if (
        rect.bottom > window.innerHeight - 12 &&
        rect.top > rect.height + 12
      ) {
        menuRoot?.classList.add("menu-up");
      }

      $("button:not(:disabled)", menu)?.focus();
    });
  }

  function closeActionMenus(exceptMenu = null) {
    $$(".action-menu-popover").forEach((menu) => {
      if (menu === exceptMenu) {
        return;
      }

      menu.hidden = true;

      const trigger = menu.parentElement?.querySelector(".menu-trigger");

      trigger?.setAttribute("aria-expanded", "false");

      trigger?.closest(".user-card")?.classList.remove("menu-open");

      trigger?.closest(".action-menu")?.classList.remove("menu-up");
    });
  }

  /* =========================================================
     CONFIGURA AÇÕES DO MENU
  ========================================================= */

  function updateUserActionMenu(menu, user, detailMenu = false) {
    if (!menu || !user) {
      return;
    }

    const attr = detailMenu ? "data-detail-action" : "data-action";

    const getButton = (action) => menu.querySelector(`[${attr}="${action}"]`);

    const roleButton = getButton("role");

    const blockButton = getButton("block");

    const deleteButton = getButton("delete");

    /* =============================
       ALTERAR CARGO
    ============================= */

    if (roleButton) {
      roleButton.disabled = Boolean(user.protected);

      roleButton.title = user.protected
        ? "A conta administrativa principal " + "não pode ter o cargo alterado"
        : "";
    }

    /* =============================
       BLOQUEIO
    ============================= */

    if (blockButton) {
      const blocked = user.status === "blocked";

      const label = $(
        detailMenu ? ".detail-block-label" : ".card-block-label",
        blockButton,
      );

      const icon = $("i", blockButton);

      if (label) {
        label.textContent = blocked
          ? "Desbloquear usuário"
          : "Bloquear usuário";
      }

      if (icon) {
        icon.className = blocked ? "fa-solid fa-unlock" : "fa-solid fa-ban";
      }

      blockButton.disabled = Boolean(user.protected);

      blockButton.title = user.protected
        ? "A conta administrativa principal " + "não pode ser bloqueada"
        : "";
    }

    /* =============================
       EXCLUSÃO
    ============================= */

    if (deleteButton) {
      deleteButton.disabled = Boolean(user.protected);

      deleteButton.title = user.protected
        ? "A conta administrativa principal " + "não pode ser excluída"
        : "";
    }
  }

  /* =========================================================
     ABAS
  ========================================================= */

  function activateDetailTab(tabName) {
    $$("button[data-tab]", els.detailTabs).forEach((button) => {
      button.classList.toggle("active", button.dataset.tab === tabName);
    });

    $$(".detail-tab-panel").forEach((panel) => {
      const active = panel.dataset.panel === tabName;

      panel.hidden = !active;

      panel.classList.toggle("active", active);
    });
  }

  /* =========================================================
     ABRIR DETALHES
  ========================================================= */

  function selectUser(id) {
    const user = users.find((item) => item.id === id);

    if (!user) {
      return;
    }

    state.selectedId = id;

    els.workspace.classList.remove("details-hidden");

    renderCards();

    renderDetails(user);

    /*
     * Sempre abre na Visão Geral.
     */
    activateDetailTab("overview");

    /*
     * Define painel lateral ou popup.
     */
    syncDetailPresentation();

    /*
     * Em notebook/tablet/mobile
     * move o foco ao popup.
     */
    if (isDetailPopupMode()) {
      requestAnimationFrame(() => {
        els.userDetailsPanel?.focus({
          preventScroll: true,
        });
      });
    }
  }

  /* =========================================================
     FECHAR DETALHES
  ========================================================= */

  function closeUserDetails() {
    state.selectedId = null;

    closeActionMenus();

    els.detailContent.hidden = true;

    els.detailPlaceholder.hidden = false;

    els.workspace.classList.add("details-hidden");

    /*
     * Remove popup + backdrop.
     */
    syncDetailPresentation();

    /*
     * Remove destaque do card.
     */
    renderCards();
  }

  /* =========================================================
     RENDERIZAR DETALHES
  ========================================================= */

  function renderDetails(user) {
    els.detailPlaceholder.hidden = true;

    els.detailContent.hidden = false;

    /* =============================
       AVATAR
    ============================= */

    els.detailAvatar.textContent = initials(user.name);

    els.detailAvatar.dataset.tone = String(((user.id - 1) % 6) + 1);

    /* =============================
       DADOS
    ============================= */

    els.detailName.textContent = user.name;

    els.detailFullName.textContent = user.name;

    els.detailCreatedAt.textContent = formatDate(user.createdAt);

    els.detailEmail.textContent = user.email;

    els.detailLastAccess.textContent = formatLastAccess(user.lastAccessAt);

    els.detailPhone.textContent = user.phone || "Não informado";

    els.detailMemberCode.textContent = user.memberCode || "Não informado";

    /* =============================
       CARGO
    ============================= */

    els.detailRole.className = `role-badge ${roleClass(user.role)}`;

    els.detailRole.textContent = roleLabels[user.role];

    /* =============================
       STATUS
    ============================= */

    els.detailStatus.className = `status-pill ${statusClass(user.status)}`;

    els.detailStatus.innerHTML =
      `<i></i>` + `<span>${statusLabels[user.status]}</span>`;

    renderPermissions(user);

    renderHistory(user);

    els.userNotes.value = user.notes || "";

    updateNotesCounter();

    updateUserActionMenu(els.detailActionMenu, user, true);
  }

  /* =========================================================
     PERMISSÕES
  ========================================================= */

  function renderPermissions(user) {
    const readerLocked = new Set(["users", "loans", "reports"]);

    /*
     * Leitor nunca mantém permissões
     * administrativas.
     */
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
        button.title = "Permissões da conta " + "principal são obrigatórias";
      } else if (lockedByRole) {
        button.title =
          "Permissão bloqueada " + "automaticamente para o perfil Leitor";
      } else {
        button.title = "Clique para alterar " + "esta permissão";
      }
    });
  }

  /* =========================================================
     HISTÓRICO
  ========================================================= */

  function renderHistory(user) {
    els.activityList.replaceChildren();

    const history = user.history.length
      ? user.history
      : [
          {
            icon: "fa-clock",

            title: "Sem histórico",

            text: "Nenhuma atividade adicional registrada.",

            date: "—",
          },
        ];

    history.forEach((item) => {
      const li = document.createElement("li");

      li.className = "activity-item";

      li.innerHTML = `
            <span class="activity-icon">
              <i class="fa-solid ${item.icon}"></i>
            </span>

            <div class="activity-content">

              <strong>
                ${escapeHtml(item.title)}
              </strong>

              <p>
                ${escapeHtml(item.text)}
              </p>

              <small>
                ${escapeHtml(item.date)}
              </small>

            </div>
          `;

      els.activityList.appendChild(li);
    });
  }

  /* =========================================================
     OBSERVAÇÕES
  ========================================================= */

  function updateNotesCounter() {
    els.notesCounter.textContent = `${els.userNotes.value.length}/500`;
  }

  function saveNotes() {
    const user = selectedUser();

    if (!user) {
      return;
    }

    user.notes = els.userNotes.value.trim();

    user.history = [
      {
        icon: "fa-comment",

        title: "Observação atualizada",

        text: "Uma observação interna " + "foi registrada no perfil.",

        date: currentActionDateLabel(),
      },

      ...user.history,
    ];

    renderHistory(user);

    showToast(
      "Observação salva",

      `Anotação interna de ` + `${user.name} atualizada.`,
    );
  }

  /* =========================================================
     AÇÕES
  ========================================================= */

  function handleUserAction(action, user) {
    if (!user) {
      return;
    }

    /*
     * SOMENTE Visualizar
     * abre o card expandido.
     */
    if (action === "view") {
      selectUser(user.id);

      return;
    }

    if (action === "role") {
      openRoleModal(user);

      return;
    }

    if (action === "password") {
      openPasswordModal(user);

      return;
    }

    if (action === "block") {
      requestBlockToggle(user);

      return;
    }

    if (action === "delete") {
      requestDelete(user);
    }
  }

  /* =========================================================
     MODAIS
  ========================================================= */

  function openModal(modal) {
    if (!modal) {
      return;
    }

    lastFocusedElement = document.activeElement;

    modal.hidden = false;

    document.body.classList.add("modal-open");

    requestAnimationFrame(() => {
      $("input, select, " + "button:not(:disabled)", modal)?.focus();
    });
  }

  function closeModal(modal) {
    if (!modal) {
      return;
    }

    modal.hidden = true;

    if (!$$(".modal-backdrop:not([hidden])").length) {
      document.body.classList.remove("modal-open");
    }

    lastFocusedElement?.focus?.();

    lastFocusedElement = null;
  }

  /* =========================================================
     VALIDAÇÃO
  ========================================================= */

  function clearFormErrors(form) {
    if (!form) {
      return;
    }

    $$(".field", form).forEach((field) => {
      field.classList.remove("invalid");

      const error = $(".field-error", field);

      if (error) {
        error.textContent = "";
      }
    });
  }

  function setFieldError(input, message) {
    if (!input) {
      return;
    }

    const field = input.closest(".field");

    if (!field) {
      return;
    }

    field.classList.add("invalid");

    const error = $(".field-error", field);

    if (error) {
      error.textContent = message;
    }

    input.focus();
  }

  /* =========================================================
     ALTERAR CARGO
  ========================================================= */

  function openRoleModal(user) {
    if (!user) {
      return;
    }

    /*
     * Administrador principal protegido.
     */
    if (user.protected) {
      showToast(
        "Ação protegida",

        "A conta administrativa principal " + "não pode ter o cargo alterado.",
        "warning",
      );

      return;
    }

    state.actionUserId = user.id;

    els.roleUserName.textContent = user.name;

    els.roleSelect.value = user.role;

    openModal(els.roleModal);
  }

  function saveRole(event) {
    event.preventDefault();

    const user = actionUser();

    if (!user || user.protected) {
      return;
    }

    const newRole = els.roleSelect.value;

    if (!roleLabels[newRole]) {
      return;
    }

    const oldRole = user.role;

    if (oldRole === newRole) {
      closeModal(els.roleModal);

      showToast(
        "Cargo mantido",

        `${user.name} continua como ` + `${roleLabels[newRole]}.`,
      );

      return;
    }

    /*
     * Altera cargo.
     */
    user.role = newRole;

    /*
     * Reaplica automaticamente
     * permissões padrão do cargo.
     */
    user.permissions = {
      ...defaultPermissions[newRole],
    };

    user.history = [
      {
        icon: "fa-user-tag",

        title: "Cargo alterado",

        text: `${roleLabels[oldRole]} ` + `→ ` + `${roleLabels[newRole]}.`,

        date: currentActionDateLabel(),
      },

      ...user.history,
    ];

    closeModal(els.roleModal);

    renderAll();

    /*
     * Atualiza painel apenas se
     * o usuário já estiver aberto.
     */
    if (state.selectedId === user.id) {
      renderDetails(user);
    }

    showToast(
      "Cargo atualizado",

      `${user.name} agora possui o perfil ` + `${roleLabels[newRole]}.`,
    );
  }

  /* =========================================================
     SENHA
  ========================================================= */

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

  function openPasswordModal(user) {
    if (!user) {
      return;
    }

    state.actionUserId = user.id;

    els.passwordUserName.textContent = user.name;

    els.passwordForm.reset();

    els.newPassword.type = "password";

    const icon = $("i", els.togglePasswordBtn);

    if (icon) {
      icon.className = "fa-regular fa-eye";
    }

    els.togglePasswordBtn.setAttribute("aria-label", "Mostrar senha");

    updatePasswordRules("");

    clearFormErrors(els.passwordForm);

    openModal(els.passwordModal);
  }

  function savePassword(event) {
    event.preventDefault();

    const value = els.newPassword.value;

    clearFormErrors(els.passwordForm);

    if (!updatePasswordRules(value)) {
      setFieldError(
        els.newPassword,

        "A senha precisa atender a " + "todos os critérios informados.",
      );

      return;
    }

    const user = actionUser();

    if (!user) {
      return;
    }

    /*
     * No protótipo a senha não é armazenada.
     *
     * Futuramente:
     *
     * PATCH /api/usuarios/{id}/senha
     */
    user.history = [
      {
        icon: "fa-key",

        title: "Senha redefinida",

        text: "A senha de acesso foi alterada " + "pelo administrador.",

        date: currentActionDateLabel(),
      },

      ...user.history,
    ];

    closeModal(els.passwordModal);

    if (state.selectedId === user.id) {
      renderHistory(user);
    }

    showToast(
      "Senha redefinida",

      `A senha de ${user.name} ` + "foi atualizada.",
    );
  }

  /* =========================================================
     BLOQUEAR / DESBLOQUEAR
  ========================================================= */

  function requestBlockToggle(user) {
    if (!user) {
      return;
    }

    if (user.protected) {
      showToast(
        "Ação protegida",

        "A conta administrativa principal " + "não pode ser bloqueada.",
        "warning",
      );

      return;
    }

    const blocking = user.status !== "blocked";

    openConfirm({
      title: blocking ? "Bloquear usuário?" : "Desbloquear usuário?",

      message: blocking
        ? `${user.name} ficará impedido de ` +
          "acessar o sistema até ser desbloqueado."
        : `${user.name} voltará a ter acesso ` +
          "conforme as permissões do perfil.",

      actionLabel: blocking ? "Bloquear" : "Desbloquear",

      onConfirm: () => {
        user.status = blocking ? "blocked" : "active";

        /*
         * Registra a data
         * do último bloqueio.
         */
        if (blocking) {
          user.blockedAt = localDateKey();
        }

        user.history = [
          {
            icon: blocking ? "fa-ban" : "fa-unlock",

            title: blocking ? "Usuário bloqueado" : "Usuário desbloqueado",

            text: blocking
              ? "Acesso ao sistema suspenso."
              : "Acesso ao sistema restaurado.",

            date: currentActionDateLabel(),
          },

          ...user.history,
        ];

        renderAll();

        if (state.selectedId === user.id) {
          renderDetails(user);
        }

        showToast(
          blocking ? "Usuário bloqueado" : "Usuário desbloqueado",

          `${user.name}: ` + "status atualizado.",
        );
      },
    });
  }

  /* =========================================================
     EXCLUIR
  ========================================================= */

  function requestDelete(user) {
    if (!user) {
      return;
    }

    if (user.protected) {
      showToast(
        "Ação protegida",

        "A conta administrativa principal " + "não pode ser excluída.",
        "warning",
      );

      return;
    }

    openConfirm({
      title: "Excluir usuário?",

      message:
        `O cadastro de ${user.name} será excluído. ` +
        "Essa ação não pode ser desfeita.",

      actionLabel: "Excluir usuário",

      onConfirm: () => {
        const index = users.findIndex((item) => item.id === user.id);

        if (index >= 0) {
          users.splice(index, 1);
        }

        const deletedWasOpen = state.selectedId === user.id;

        if (state.actionUserId === user.id) {
          state.actionUserId = null;
        }

        /*
         * Se o usuário excluído
         * estava aberto, fecha popup/painel.
         */
        if (deletedWasOpen) {
          state.selectedId = null;

          els.detailContent.hidden = true;

          els.detailPlaceholder.hidden = false;

          els.workspace.classList.add("details-hidden");

          syncDetailPresentation();
        }

        renderAll();

        /*
         * Caso outro usuário continue aberto,
         * atualiza seus detalhes.
         */
        if (!deletedWasOpen && state.selectedId) {
          renderDetails(selectedUser());
        }

        showToast(
          "Usuário excluído",

          `${user.name} foi removido ` + "do sistema.",
        );
      },
    });
  }

  /* =========================================================
     CONFIRMAÇÃO
  ========================================================= */

  function openConfirm({ title, message, actionLabel, onConfirm }) {
    els.confirmTitle.textContent = title;

    els.confirmMessage.textContent = message;

    els.confirmActionBtn.textContent = actionLabel;

    confirmCallback = onConfirm;

    openModal(els.confirmModal);
  }

  /* =========================================================
     TOAST
  ========================================================= */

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
        <span class="toast-icon">
          <i class="fa-solid ${icon}"></i>
        </span>

        <div>

          <strong>
            ${escapeHtml(title)}
          </strong>

          <span>
            ${escapeHtml(message)}
          </span>

        </div>

        <button
          type="button"
          aria-label="Fechar notificação"
        >
          <i class="fa-solid fa-xmark"></i>
        </button>
      `;

    $("button", toast).addEventListener("click", () => toast.remove());

    els.toastRegion.appendChild(toast);

    setTimeout(() => toast.remove(), 4200);
  }

  /* =========================================================
     RENDERIZAÇÃO GERAL
  ========================================================= */

  function renderAll() {
    renderMetrics();

    renderCards();
  }

  /* =========================================================
     EVENTOS — BUSCA
  ========================================================= */

  els.search.addEventListener("input", () => {
    clearTimeout(searchTimer);

    searchTimer = setTimeout(() => {
      state.search = els.search.value.trim();

      state.page = 1;

      renderCards();
    }, 180);
  });

  /* =========================================================
     EVENTOS — ORDENAÇÃO
  ========================================================= */

  els.sort.addEventListener("change", () => {
    state.sort = els.sort.value;

    state.page = 1;

    renderCards();
  });

  /* =========================================================
     EVENTOS — FILTROS
  ========================================================= */

  [els.roleFilter, els.statusFilter, els.createdFilter].forEach((select) => {
    select.addEventListener("change", () => {
      state.role = els.roleFilter.value;

      state.status = els.statusFilter.value;

      state.createdWithinDays = els.createdFilter.value;

      state.page = 1;

      renderCards();
    });
  });

  /* =========================================================
     FILTROS AVANÇADOS
  ========================================================= */

  els.advancedFilterBtn.addEventListener("click", () => {
    const willOpen = els.advancedFilters.hidden;

    els.advancedFilters.hidden = !willOpen;

    els.advancedFilterBtn.setAttribute("aria-expanded", String(willOpen));
  });

  /* =========================================================
     LIMPAR FILTROS
  ========================================================= */

  [els.clearFiltersBtn, els.resetInlineFilters, els.emptyResetBtn].forEach(
    (button) => {
      button.addEventListener("click", clearFilters);
    },
  );

  /* =========================================================
     GRID / LISTA
  ========================================================= */

  $$(".view-switcher button").forEach((button) => {
    button.addEventListener("click", () => {
      /*
       * Mobile não permite
       * mudar para lista.
       */
      if (isMobileCardMode()) {
        applyView();

        return;
      }

      state.view = button.dataset.view;

      localStorage.setItem("usuariosView", state.view);

      applyView();
    });
  });

  /* =========================================================
     ITENS POR PÁGINA
  ========================================================= */

  els.pageSize.value = String(state.pageSize);

  els.pageSize.addEventListener("change", () => {
    state.pageSize = Number(els.pageSize.value);

    state.page = 1;

    localStorage.setItem("usuariosPageSize", String(state.pageSize));

    renderCards();
  });

  /* =========================================================
     INDICADORES
  ========================================================= */

  els.toggleIndicatorsBtn.addEventListener("click", () => {
    const hidden = !els.indicators.hidden;

    els.indicators.hidden = hidden;

    els.toggleIndicatorsBtn.setAttribute("aria-expanded", String(!hidden));

    $("span", els.toggleIndicatorsBtn).textContent = hidden
      ? "Exibir indicadores"
      : "Ocultar indicadores";
  });

  /* =========================================================
     FECHAR DETALHES
  ========================================================= */

  els.closeDetailBtn.addEventListener("click", closeUserDetails);

  /*
   * Clique no fundo escurecido/desfocado
   * também fecha o popup.
   */
  els.detailModalBackdrop?.addEventListener("click", closeUserDetails);

  /* =========================================================
     ABAS
  ========================================================= */

  els.detailTabs.addEventListener("click", (event) => {
    const button = event.target.closest("button[data-tab]");

    if (!button) {
      return;
    }

    activateDetailTab(button.dataset.tab);
  });

  /* =========================================================
     PERMISSÕES
  ========================================================= */

  els.permissionGrid.addEventListener("click", (event) => {
    const button = event.target.closest("[data-permission]");

    const user = selectedUser();

    if (!button || !user || button.disabled || user.protected) {
      return;
    }

    const key = button.dataset.permission;

    /*
     * Proteção extra para Leitor.
     */
    if (user.role === "reader" && ["users", "loans", "reports"].includes(key)) {
      showToast(
        "Permissão bloqueada",

        "O perfil Leitor não pode " + "receber esta permissão.",
        "warning",
      );

      return;
    }

    user.permissions[key] = !user.permissions[key];

    renderPermissions(user);

    const permissionName =
      button.closest(".permission-card")?.querySelector("strong")
        ?.textContent || "Permissão";

    showToast(
      "Permissão atualizada",

      `${user.name}: ` + `${permissionName}.`,
    );
  });

  /* =========================================================
     OBSERVAÇÕES
  ========================================================= */

  els.userNotes.addEventListener("input", updateNotesCounter);

  els.saveNotesBtn.addEventListener("click", saveNotes);

  /* =========================================================
     MENU DO PAINEL DE DETALHES
  ========================================================= */

  els.detailMenuTrigger.addEventListener("click", (event) => {
    event.stopPropagation();

    toggleActionMenu(els.detailMenuTrigger, els.detailActionMenu);
  });

  els.detailActionMenu.addEventListener("click", (event) => {
    const button = event.target.closest("[data-detail-action]");

    if (!button || button.disabled) {
      return;
    }

    closeActionMenus();

    handleUserAction(button.dataset.detailAction, selectedUser());
  });

  /* =========================================================
     ALTERAR CARGO
  ========================================================= */

  els.roleForm.addEventListener("submit", saveRole);

  /* =========================================================
     SENHA
  ========================================================= */

  els.newPassword.addEventListener("input", () => {
    clearFormErrors(els.passwordForm);

    updatePasswordRules(els.newPassword.value);
  });

  els.togglePasswordBtn.addEventListener("click", () => {
    const show = els.newPassword.type === "password";

    els.newPassword.type = show ? "text" : "password";

    const icon = $("i", els.togglePasswordBtn);

    if (icon) {
      icon.className = show ? "fa-regular fa-eye-slash" : "fa-regular fa-eye";
    }

    els.togglePasswordBtn.setAttribute(
      "aria-label",
      show ? "Ocultar senha" : "Mostrar senha",
    );
  });

  els.passwordForm.addEventListener("submit", savePassword);

  /* =========================================================
     FECHAR MODAIS
  ========================================================= */

  $$("[data-close-modal]").forEach((button) => {
    button.addEventListener("click", () => {
      closeModal(document.getElementById(button.dataset.closeModal));
    });
  });

  /*
   * Clique fora do conteúdo dos
   * modais de ação.
   */
  $$(".modal-backdrop").forEach((backdrop) => {
    backdrop.addEventListener("mousedown", (event) => {
      if (event.target === backdrop) {
        closeModal(backdrop);
      }
    });
  });

  /* =========================================================
     CONFIRMAÇÃO
  ========================================================= */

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

  /* =========================================================
     CLIQUE FORA DOS MENUS
  ========================================================= */

  document.addEventListener("click", (event) => {
    if (!event.target.closest(".action-menu")) {
      closeActionMenus();
    }
  });

  /* =========================================================
     TECLADO
  ========================================================= */

  document.addEventListener("keydown", (event) => {
    /*
     * Ctrl + K
     * Cmd + K
     *
     * Foco na busca.
     */
    if ((event.ctrlKey || event.metaKey) && event.key.toLowerCase() === "k") {
      event.preventDefault();

      els.search.focus();

      els.search.select();

      return;
    }

    /*
     * Só continua se for ESC.
     */
    if (event.key !== "Escape") {
      return;
    }

    /*
     * Prioridade 1:
     *
     * modal de cargo,
     * senha ou confirmação.
     */
    const openModalEl = $$(".modal-backdrop:not([hidden])").at(-1);

    if (openModalEl) {
      closeModal(openModalEl);

      return;
    }

    /*
     * Prioridade 2:
     *
     * popup de detalhes.
     */
    if (state.selectedId && isDetailPopupMode()) {
      closeUserDetails();

      return;
    }

    /*
     * Prioridade 3:
     *
     * dropdown.
     */
    closeActionMenus();
  });

  /* =========================================================
     REDIMENSIONAMENTO
  ========================================================= */

  window.addEventListener("resize", () => {
    /*
     * Evita executar dezenas de vezes
     * durante o redimensionamento.
     */
    cancelAnimationFrame(resizeFrame);

    resizeFrame = requestAnimationFrame(() => {
      /*
       * Evita dropdown preso
       * em posição antiga.
       */
      closeActionMenus();

      /*
       * Mobile força grade.
       */
      applyView();

      /*
       * Reavalia:
       *
       * painel lateral
       * ou
       * popup.
       */
      syncDetailPresentation();
    });
  });

  /* =========================================================
     INICIALIZAÇÃO
  ========================================================= */

  els.sort.value = state.sort;

  els.pageSize.value = String(state.pageSize);

  /*
   * Nenhum usuário é aberto
   * automaticamente.
   */
  renderAll();

  /*
   * Define estado inicial
   * do popup/backdrop.
   */
  syncDetailPresentation();
})();
