/*
 * Dados pessoais e empréstimos do perfil autenticado.
 * Carrega conta, empréstimos e pedidos de renovação; cruza essas coleções para
 * habilitar ações e preencher o modal de detalhes com o estado mais recente.
 */
document.addEventListener("DOMContentLoaded", () => {
  const $ = (s) => document.querySelector(s);
  const set = (s, v) => {
    const el = $(s);
    if (el) el.textContent = v ?? "—";
  };
  let renovacoes = [];
  let emprestimoModal = null;

  const formatDate = (value) =>
    value
      ? new Intl.DateTimeFormat("pt-BR", {
          timeZone: "UTC",
          day: "2-digit",
          month: "2-digit",
          year: "numeric",
        }).format(new Date(`${String(value).slice(0, 10)}T12:00:00Z`))
      : "—";

  const formatPhone = (value) => {
    const n = String(value || "").replace(/\D/g, "");
    if (n.length === 11)
      return `(${n.slice(0, 2)}) ${n.slice(2, 7)}-${n.slice(7)}`;
    if (n.length === 10)
      return `(${n.slice(0, 2)}) ${n.slice(2, 6)}-${n.slice(6)}`;
    return value || "Não informado";
  };

  function toast(tipo, mensagem, titulo) {
    if (window.toast && typeof window.toast[tipo] === "function") {
      window.toast[tipo](mensagem, titulo ? { title: titulo } : {});
      return;
    }
    const el = $("#profileToast");
    if (!el) return;
    el.textContent = mensagem;
    el.classList.add("is-visible");
    setTimeout(() => el.classList.remove("is-visible"), 3200);
  }

  function exibirRetornoDoGoogle() {
    const parametros = new URLSearchParams(window.location.search);

    if (parametros.get("googleVinculado") === "true") {
      toast(
        "success",
        "Conta do Google vinculada com sucesso.",
        "Login com Google",
      );
      parametros.delete("googleVinculado");
    } else if (parametros.get("oauth2Erro") === "vinculo") {
      toast(
        "error",
        "Não foi possível vincular a conta. Confirme se o Google usa o mesmo e-mail do seu perfil.",
        "Login com Google",
      );
      parametros.delete("oauth2Erro");
    } else {
      return;
    }

    const consulta = parametros.toString();
    const urlLimpa = `${window.location.pathname}${consulta ? `?${consulta}` : ""}${window.location.hash}`;
    history.replaceState(null, "", urlLimpa);
  }

  async function lerResposta(response) {
    const tipo = response.headers.get("content-type") || "";
    const body = tipo.includes("application/json")
      ? await response.json()
      : await response.text();
    if (
      response.status === 401 ||
      (response.redirected && new URL(response.url).pathname === "/login")
    ) {
      window.location.assign("/login");
      throw new Error("Sessão expirada.");
    }
    if (!response.ok) {
      const mensagem =
        typeof body === "object"
          ? body?.mensagem || body?.message || body?.error
          : body;
      throw new Error(
        mensagem ||
          `Não foi possível concluir a operação. HTTP ${response.status}`,
      );
    }
    return body;
  }

  async function getJSON(url) {
    return lerResposta(
      await fetch(url, {
        credentials: "same-origin",
        headers: { Accept: "application/json" },
      }),
    );
  }

  async function loadUser() {
    // Dados pessoais vêm de um endpoint autenticado e nunca dos atributos HTML.
    try {
      const u = await getJSON("/api/usuarios/me");
      set("#profileName", u.nomeUsuario);
      set("#profileRole", (u.perfil || "LEITOR").replaceAll("_", " "));
      set("#profileEmail", u.email);
      set("#profilePhone", formatPhone(u.telefone));
      set(
        "#profileSince",
        u.criadoEm
          ? `Membro desde ${formatDate(u.criadoEm)}`
          : "Data de cadastro indisponível",
      );
      set(
        "#profileMemberId",
        u.id != null ? `#${String(u.id).padStart(6, "0")}` : "—",
      );
      set(
        "#profilePersonalData",
        `Usuário: ${u.nomeUsuario || "—"} | E-mail: ${u.email || "—"} | Telefone: ${formatPhone(u.telefone)} | Perfil: ${u.perfil || "—"}`,
      );
      const avatar = $(".user-profile-avatar");
      if (avatar && !avatar.querySelector("img"))
        avatar.textContent = (u.nomeUsuario || "U").slice(0, 1).toUpperCase();
    } catch (err) {
      console.error("Perfil: dados pessoais", err);
      set("#profileName", "Não foi possível carregar seu perfil");
      toast("error", "Erro ao carregar seus dados pessoais.", "Perfil");
    }
  }

  const coverUrl = (name) => {
    if (!name) return "/img/vazio.gif";
    if (name.startsWith("/uploads/")) return name;
    return `/uploads/${encodeURIComponent(name)}`;
  };
  const make = (tag, cls, value) => {
    const el = document.createElement(tag);
    if (cls) el.className = cls;
    if (value != null) el.textContent = String(value);
    return el;
  };
  const active = (l) => l.status === "ATIVO";
  const pendenteDo = (id) =>
    renovacoes.find((r) => r.emprestimoId === id && r.status === "PENDENTE");
  const ultimaDo = (id) => renovacoes.find((r) => r.emprestimoId === id);

  function configurarBotaoRenovar(botao, emprestimo) {
    // O botão combina o estado do empréstimo com o último pedido conhecido para
    // impedir uma nova solicitação enquanto já houver análise pendente.
    if (!botao) return;
    const pendente = pendenteDo(emprestimo.id);
    const atrasado = Number(emprestimo.diasRestantes) < 0;
    botao.dataset.emprestimoId = String(emprestimo.id);
    botao.classList.toggle("is-pending", Boolean(pendente));
    if (pendente) {
      botao.disabled = true;
      botao.title = "Existe uma solicitação aguardando análise da biblioteca.";
      botao.innerHTML =
        '<i class="fa-regular fa-clock"></i> Renovação pendente';
    } else if (atrasado) {
      botao.disabled = true;
      botao.title = "Empréstimos em atraso exigem atendimento da biblioteca.";
      botao.innerHTML = '<i class="fa-solid fa-rotate"></i> Renovar empréstimo';
    } else {
      botao.disabled = false;
      botao.title = "Enviar solicitação de renovação para a biblioteca";
      botao.innerHTML =
        '<i class="fa-solid fa-rotate"></i> Solicitar renovação';
    }
  }

  async function solicitarRenovacao(emprestimo, botao) {
    // O estado temporário evita duplo clique; a resposta confirmada é incorporada
    // à coleção local para atualizar o card sem esperar outro carregamento.
    if (!emprestimo || botao?.disabled) return;
    const textoOriginal = botao.innerHTML;
    botao.disabled = true;
    botao.innerHTML = '<i class="fa-solid fa-spinner fa-spin"></i> Enviando...';
    try {
      if (typeof window.csrfFetch !== "function")
        throw new Error("Componente CSRF não disponível.");
      const response = await window.csrfFetch(
        `/api/renovacoes/emprestimos/${emprestimo.id}`,
        {
          method: "POST",
          credentials: "same-origin",
          headers: { Accept: "application/json" },
        },
      );
      const pedido = await lerResposta(response);
      renovacoes.unshift(pedido);
      toast(
        "success",
        "Sua solicitação foi enviada para análise da biblioteca.",
        "Renovação solicitada",
      );
      await loadLoans();
    } catch (err) {
      console.error("Solicitação de renovação", err);
      botao.disabled = false;
      botao.innerHTML = textoOriginal;
      toast("error", err.message, "Não foi possível solicitar a renovação");
    }
  }

  function showDetails(l, button) {
    // O modal recebe o empréstimo selecionado e guarda o disparador para devolver
    // o foco quando for fechado.
    emprestimoModal = l;
    const modal = $("#loanModal");
    if (!modal) return;
    const fields = {
      "#modalCategory": l.categoria,
      "#modalBookTitle": l.titulo,
      "#modalAuthor": l.autor,
      "#modalYear": l.ano,
      "#modalEdition": l.edicao,
      "#modalIsbn": l.isbn,
      "#modalPages": l.paginas,
      "#modalLanguage": l.idioma,
      "#modalSummary": l.descricao,
      "#modalLoanDate": formatDate(l.dataEmprestimo),
      "#modalReturnDate": formatDate(l.dataDevolucaoPrevista),
      "#modalRemaining":
        l.status === "DEVOLVIDO"
          ? "Devolvido"
          : l.diasRestantes < 0
            ? `${Math.abs(l.diasRestantes)} dia(s) em atraso`
            : `${l.diasRestantes} dia(s) restantes`,
    };
    Object.entries(fields).forEach(([selector, value]) =>
      set(selector, value || "—"),
    );
    const cover = $("#modalCover");
    if (cover) {
      cover.src = coverUrl(l.capa);
      cover.onerror = () => {
        cover.onerror = null;
        cover.src = "/img/vazio.gif";
      };
    }

    const status = $("#modalRenewalStatus");
    const ultimo = ultimaDo(l.id);
    if (status) {
      status.hidden = !ultimo;
      status.className = `modal-renewal-status${ultimo?.status === "PENDENTE" ? " is-pending" : ""}`;
      if (ultimo?.status === "PENDENTE")
        status.textContent = `Renovação solicitada em análise. Prazo atual: ${formatDate(l.dataDevolucaoPrevista)}.`;
      else if (ultimo?.status === "APROVADA")
        status.textContent = `Última renovação aprovada. Nova devolução: ${formatDate(ultimo.novaDataDevolucao || l.dataDevolucaoPrevista)}.`;
      else if (ultimo?.status === "REJEITADA")
        status.textContent = `Última solicitação de renovação foi rejeitada${ultimo.observacao ? `: ${ultimo.observacao}` : "."}`;
    }

    const renew = modal.querySelector(".modal-renew");
    configurarBotaoRenovar(renew, l);
    if (renew) renew.onclick = () => solicitarRenovacao(l, renew);
    const cancel = modal.querySelector(".modal-cancel-loan");
    if (cancel) {
      cancel.disabled = true;
      cancel.title = "Cancelamento indisponível nesta etapa";
    }
    modal.hidden = false;
    modal.classList.add("is-open");
    modal.setAttribute("aria-hidden", "false");
    document.body.classList.add("modal-open");
    modal.querySelector(".loan-modal")?.focus();
  }

  function renderLoans(loans) {
    // Cards são construídos com APIs do DOM para que texto vindo do servidor não
    // seja interpretado como HTML.
    const list = $("#profileLoansList"),
      empty = $("#profileLoansEmpty");
    if (!list || !empty) return;
    list.replaceChildren();
    const ongoing = loans.filter(active);
    empty.hidden = ongoing.length > 0;
    const title = $("#profileLoansEmptyTitle");
    if (title) title.textContent = "Nenhum empréstimo ativo";
    const msg = empty.querySelector("p");
    if (msg) msg.textContent = "Você não possui obras emprestadas no momento.";

    ongoing.forEach((l) => {
      const card = make("article", "loan-card");
      const img = make("img", "book-cover");
      img.src = coverUrl(l.capa);
      img.alt = `Capa de ${l.titulo || "obra"}`;
      img.onerror = () => {
        img.onerror = null;
        img.src = "/img/vazio.gif";
      };
      const info = make("div", "book-info");
      info.append(
        make("h3", "", l.titulo || "Obra sem título"),
        make("p", "author", l.autor || "Autor não informado"),
        make("span", "category", l.categoria || "Obra"),
      );
      const ultimo = ultimaDo(l.id);
      if (ultimo) {
        const nota = make("p", "loan-renewal-note");
        nota.textContent =
          ultimo.status === "PENDENTE"
            ? "Renovação aguardando análise"
            : ultimo.status === "APROVADA"
              ? "Última renovação aprovada"
              : "Última renovação rejeitada";
        info.append(nota);
      }
      const due = make("div", "return-block");
      due.append(
        make(
          "div",
          "return-date",
          `Devolução prevista: ${formatDate(l.dataDevolucaoPrevista)}`,
        ),
        make(
          "div",
          l.diasRestantes < 0 ? "remaining danger" : "remaining success",
          l.diasRestantes < 0
            ? `${Math.abs(l.diasRestantes)} dia(s) em atraso`
            : `${l.diasRestantes} dia(s) restantes`,
        ),
      );
      const actions = make("div", "loan-actions");
      const details = make("button", "details-button", "Ver detalhes");
      details.type = "button";
      details.addEventListener("click", () => showDetails(l, details));
      const renew = make("button", "quick-renew-button");
      renew.type = "button";
      configurarBotaoRenovar(renew, l);
      renew.addEventListener("click", () => solicitarRenovacao(l, renew));
      actions.append(
        make(
          "span",
          l.diasRestantes < 0
            ? "status status-warning"
            : "status status-success",
          l.diasRestantes < 0 ? "Atrasado" : "Em dia",
        ),
        details,
        renew,
      );
      card.append(img, info, due, actions);
      list.append(card);
    });

    const summary = $(".summary-item.green strong");
    if (summary) summary.textContent = String(ongoing.length);
    const overdue = $(".summary-item.red strong");
    if (overdue)
      overdue.textContent = String(
        ongoing.filter((l) => l.diasRestantes < 0).length,
      );
    const usage = $(".usage-box");
    if (usage) usage.hidden = true;
  }

  async function loadRenovacoes() {
    // Pedidos são carregados antes dos empréstimos para configurar ações corretas.
    try {
      const dados = await getJSON("/api/renovacoes/me");
      renovacoes = Array.isArray(dados) ? dados : [];
    } catch (err) {
      console.error("Perfil: renovações", err);
      renovacoes = [];
    }
  }

  async function loadLoans() {
    // O carregamento principal só renderiza depois de conhecer as renovações.
    try {
      const loans = await getJSON("/api/emprestimos/me");
      if (!Array.isArray(loans))
        throw new Error("Formato de resposta inesperado");
      renderLoans(loans);
      if (emprestimoModal) {
        const atualizado = loans.find((l) => l.id === emprestimoModal.id);
        if (atualizado) emprestimoModal = atualizado;
      }
    } catch (err) {
      console.error("Perfil: empréstimos", err);
      const empty = $("#profileLoansEmpty");
      if (empty) {
        empty.hidden = false;
        const title = $("#profileLoansEmptyTitle");
        if (title) title.textContent = "Falha ao carregar empréstimos";
        const p = empty.querySelector("p");
        if (p)
          p.textContent =
            "Não foi possível carregar os empréstimos. Atualize a página para tentar novamente.";
      }
    }
  }

  const reservations = $(".summary-item.blue strong");
  if (reservations) reservations.textContent = "—";
  const usage = $(".usage-box");
  if (usage) usage.hidden = true;

  exibirRetornoDoGoogle();

  (async () => {
    await Promise.all([loadUser(), loadRenovacoes()]);
    await loadLoans();
  })();
});
