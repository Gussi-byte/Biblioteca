/*
 * Fila administrativa de solicitações.
 * Reserva e renovação são carregadas em paralelo, unificadas na mesma tabela e
 * decididas em modais específicos; após cada ação a fonte é consultada de novo.
 */
document.addEventListener("DOMContentLoaded", () => {
  const API_RESERVAS = "/api/admin/reservas";
  const API_RENOVACOES = "/api/admin/renovacoes";
  const $ = (s) => document.querySelector(s);
  const abasStatus = $("#abasStatus");
  const abaSolicitacoes = abasStatus?.querySelector(
    '[data-status="SOLICITACOES"]',
  );
  const painelEmprestimos = $("#painelTabelaEmprestimos");
  const rodapeEmprestimos = $("#rodapeTabelaEmprestimos");
  const contadorEmprestimos = $("#contadorEmprestimos");
  const painelSolicitacoes = $("#painelSolicitacoes");
  const tabela = $("#tabelaSolicitacoesBody");
  const contador = $("#contadorSolicitacoes");
  const contadorAba = $("#contadorSolicitacoesAba");
  const botaoAtualizar = $("#botaoAtualizar") || $("#atualizarEmprestimos");

  const modalReserva = $("#modalSolicitacaoReserva");
  const modalRejeitarReserva = $("#modalRejeitarSolicitacao");
  const modalRenovacao = $("#modalSolicitacaoRenovacao");
  let reservas = [],
    renovacoes = [],
    selecionada = null,
    tipoSelecionado = null;
  let carregando = false,
    carregado = false;

  if (!abasStatus || !abaSolicitacoes || !painelSolicitacoes || !tabela) return;

  // Utilitários de comunicação com os componentes globais e com a API.
  function toast(tipo, mensagem, opcoes = {}) {
    if (window.toast && typeof window.toast[tipo] === "function")
      return window.toast[tipo](mensagem, opcoes);
    console.log(`[${tipo}] ${mensagem}`);
  }

  async function lerResposta(response) {
    const tipo = response.headers.get("content-type") || "";
    const body = tipo.includes("application/json")
      ? await response.json()
      : await response.text();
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

  const fmtData = (v) =>
    v
      ? new Intl.DateTimeFormat("pt-BR", { timeZone: "UTC" }).format(
          new Date(`${String(v).slice(0, 10)}T12:00:00Z`),
        )
      : "—";
  const fmtDataHora = (v) => {
    if (!v) return "—";
    const d = new Date(v);
    return Number.isNaN(d.getTime())
      ? "—"
      : new Intl.DateTimeFormat("pt-BR", {
          day: "2-digit",
          month: "2-digit",
          year: "numeric",
          hour: "2-digit",
          minute: "2-digit",
        }).format(d);
  };
  const iniciais = (nome) =>
    String(nome || "?")
      .trim()
      .split(/\s+/)
      .slice(0, 2)
      .map((p) => p[0]?.toUpperCase())
      .join("") || "?";
  const capaUrl = (nome) =>
    nome
      ? String(nome).startsWith("/uploads/")
        ? nome
        : `/uploads/${encodeURIComponent(nome)}`
      : "/img/vazio.gif";
  const reservasPendentes = () =>
    reservas.filter((r) => r.status === "PENDENTE");
  const renovacoesPendentes = () =>
    renovacoes.filter((r) => r.status === "PENDENTE");

  function estadoTabela(msg) {
    tabela.replaceChildren();
    const tr = document.createElement("tr"),
      td = document.createElement("td");
    td.colSpan = 5;
    td.className = "requests-table__state";
    td.textContent = msg;
    tr.append(td);
    tabela.append(tr);
  }

  function badgeTipo(tipo) {
    const b = document.createElement("span");
    b.className = `request-kind-badge request-kind-badge--${tipo === "RENOVACAO" ? "renewal" : "reservation"}`;
    b.innerHTML =
      tipo === "RENOVACAO"
        ? '<i class="fa-solid fa-rotate"></i> Renovação'
        : '<i class="fa-regular fa-bookmark"></i> Reserva';
    return b;
  }

  function atualizarContadores() {
    const total = reservasPendentes().length + renovacoesPendentes().length;
    if (contadorAba) {
      contadorAba.textContent = String(total);
      contadorAba.hidden = total === 0;
    }
    if (contador)
      contador.textContent =
        total === 1
          ? "Exibindo 1 solicitação pendente"
          : `Exibindo ${total} solicitações pendentes`;
  }

  function linhaReserva(r) {
    const tr = document.createElement("tr");
    tr.dataset.tipoSolicitacao = "RESERVA";
    const tdObra = document.createElement("td");
    const wrap = document.createElement("div");
    wrap.className = "requests-book";
    const img = document.createElement("img");
    img.className = "requests-book__cover";
    img.src = capaUrl(r.obra?.capa);
    img.alt = `Capa de ${r.obra?.titulo || "obra"}`;
    img.onerror = () => {
      img.onerror = null;
      img.src = "/img/vazio.gif";
    };
    const txt = document.createElement("div");
    txt.append(badgeTipo("RESERVA"));
    const strong = document.createElement("strong");
    strong.textContent = r.obra?.titulo || "Título não informado";
    const small = document.createElement("small");
    small.textContent = r.obra?.autor || "Autor não informado";
    txt.append(strong, small);
    wrap.append(img, txt);
    tdObra.append(wrap);
    const tdLeitor = document.createElement("td"),
      leitor = document.createElement("div");
    leitor.className = "requests-reader";
    const av = document.createElement("span");
    av.className = "requests-reader__avatar";
    av.textContent = iniciais(r.usuario?.nome);
    const lt = document.createElement("div"),
      ln = document.createElement("strong"),
      le = document.createElement("small");
    ln.textContent = r.usuario?.nome || "Usuário não informado";
    le.textContent = r.usuario?.email || "E-mail não informado";
    lt.append(ln, le);
    leitor.append(av, lt);
    tdLeitor.append(leitor);
    const tdData = document.createElement("td");
    tdData.textContent = fmtDataHora(r.criadoEm);
    const tdStatus = document.createElement("td");
    tdStatus.innerHTML =
      '<span class="request-pending-badge"><i class="fa-solid fa-circle"></i><span>Pendente</span></span>';
    const tdAcao = document.createElement("td"),
      btn = document.createElement("button");
    btn.type = "button";
    btn.className = "request-view-btn";
    btn.dataset.reservaId = String(r.id);
    btn.title = "Analisar reserva";
    btn.innerHTML = '<i class="fa-regular fa-eye"></i>';
    tdAcao.append(btn);
    tr.append(tdObra, tdLeitor, tdData, tdStatus, tdAcao);
    return tr;
  }

  function linhaRenovacao(r) {
    const tr = document.createElement("tr");
    tr.dataset.tipoSolicitacao = "RENOVACAO";
    const tdObra = document.createElement("td"),
      wrap = document.createElement("div");
    wrap.className = "requests-book";
    const txt = document.createElement("div");
    txt.append(badgeTipo("RENOVACAO"));
    const strong = document.createElement("strong");
    strong.textContent = r.obra || "Obra não informada";
    const small = document.createElement("small");
    small.textContent = `Empréstimo #${r.emprestimoId ?? "—"} • prazo ${fmtData(r.devolucaoAtual)}`;
    txt.append(strong, small);
    wrap.append(txt);
    tdObra.append(wrap);
    const tdLeitor = document.createElement("td"),
      leitor = document.createElement("div");
    leitor.className = "requests-reader";
    const av = document.createElement("span");
    av.className = "requests-reader__avatar";
    av.textContent = iniciais(r.usuario);
    const lt = document.createElement("div"),
      ln = document.createElement("strong"),
      le = document.createElement("small");
    ln.textContent = r.usuario || "Usuário não informado";
    le.textContent = `ID: ${r.usuarioId ?? "—"}`;
    lt.append(ln, le);
    leitor.append(av, lt);
    tdLeitor.append(leitor);
    const tdData = document.createElement("td");
    tdData.textContent = fmtDataHora(r.solicitadoEm);
    const tdStatus = document.createElement("td");
    tdStatus.innerHTML =
      '<span class="request-pending-badge"><i class="fa-solid fa-circle"></i><span>Pendente</span></span>';
    const tdAcao = document.createElement("td"),
      btn = document.createElement("button");
    btn.type = "button";
    btn.className = "request-view-btn";
    btn.dataset.renovacaoId = String(r.id);
    btn.title = "Analisar renovação";
    btn.innerHTML = '<i class="fa-regular fa-eye"></i>';
    tdAcao.append(btn);
    tr.append(tdObra, tdLeitor, tdData, tdStatus, tdAcao);
    return tr;
  }

  function renderizar() {
    // As duas origens são projetadas em linhas compatíveis e ordenadas para a
    // equipe trabalhar em uma única fila de solicitações pendentes.
    atualizarContadores();
    const itens = [
      ...reservasPendentes().map((item) => ({
        tipo: "RESERVA",
        data: item.criadoEm,
        item,
      })),
      ...renovacoesPendentes().map((item) => ({
        tipo: "RENOVACAO",
        data: item.solicitadoEm,
        item,
      })),
    ].sort((a, b) => new Date(a.data || 0) - new Date(b.data || 0));
    if (!itens.length)
      return estadoTabela("Nenhuma solicitação aguardando análise.");
    tabela.replaceChildren();
    itens.forEach((x) =>
      tabela.append(
        x.tipo === "RESERVA" ? linhaReserva(x.item) : linhaRenovacao(x.item),
      ),
    );
  }

  async function carregarSolicitacoes({ silencioso = false } = {}) {
    // Promise.all mantém reservas e renovações no mesmo instante de atualização.
    if (carregando) return;
    carregando = true;
    if (!silencioso) estadoTabela("Carregando solicitações...");
    try {
      const [rr, rn] = await Promise.all([
        fetch(API_RESERVAS, {
          headers: { Accept: "application/json" },
          credentials: "same-origin",
        }),
        fetch(`${API_RENOVACOES}/pendentes`, {
          headers: { Accept: "application/json" },
          credentials: "same-origin",
        }),
      ]);
      reservas = await lerResposta(rr);
      renovacoes = await lerResposta(rn);
      if (!Array.isArray(reservas)) reservas = [];
      if (!Array.isArray(renovacoes)) renovacoes = [];
      carregado = true;
      renderizar();
    } catch (e) {
      console.error(e);
      estadoTabela("Não foi possível carregar as solicitações.");
      toast("error", e.message, { title: "Falha ao carregar solicitações" });
    } finally {
      carregando = false;
    }
  }

  function mostrarPainel(ativo) {
    // Alterna entre a tabela principal de empréstimos e a fila de solicitações.
    painelSolicitacoes.hidden = !ativo;
    if (painelEmprestimos) {
      painelEmprestimos.hidden = ativo;
      painelEmprestimos.style.display = ativo ? "none" : "";
    }
    if (rodapeEmprestimos) {
      rodapeEmprestimos.hidden = ativo;
      rodapeEmprestimos.style.display = ativo ? "none" : "";
    }
    if (contadorEmprestimos) {
      contadorEmprestimos.hidden = ativo;
      contadorEmprestimos.style.display = ativo ? "none" : "";
    }
    document.querySelectorAll("[data-loan-only]").forEach((el) => {
      el.hidden = ativo;
      el.style.display = ativo ? "none" : "";
    });
    if (ativo && !carregado) carregarSolicitacoes();
  }

  function abrirReserva(r) {
    selecionada = r;
    tipoSelecionado = "RESERVA";
    const capa = $("#solicitacaoCapa");
    if (capa) {
      capa.src = capaUrl(r.obra?.capa);
      capa.onerror = () => {
        capa.onerror = null;
        capa.src = "/img/vazio.gif";
      };
    }
    if ($("#solicitacaoTitulo"))
      $("#solicitacaoTitulo").textContent =
        r.obra?.titulo || "Título não informado";
    if ($("#solicitacaoAutor"))
      $("#solicitacaoAutor").textContent =
        r.obra?.autor || "Autor não informado";
    if ($("#solicitacaoIsbn"))
      $("#solicitacaoIsbn").textContent =
        `ISBN: ${r.obra?.isbn || "não informado"}`;
    if ($("#solicitacaoUsuario"))
      $("#solicitacaoUsuario").textContent =
        r.usuario?.nome || "Usuário não informado";
    if ($("#solicitacaoUsuarioInfo"))
      $("#solicitacaoUsuarioInfo").textContent =
        [r.usuario?.id ? `ID: ${r.usuario.id}` : null, r.usuario?.email]
          .filter(Boolean)
          .join(" • ") || "—";
    if ($("#solicitacaoData"))
      $("#solicitacaoData").textContent = fmtDataHora(r.criadoEm);
    modalReserva?.classList.add("active");
    modalReserva?.setAttribute("aria-hidden", "false");
  }
  function fecharReserva() {
    modalReserva?.classList.remove("active");
    modalReserva?.setAttribute("aria-hidden", "true");
    if (tipoSelecionado === "RESERVA") {
      selecionada = null;
      tipoSelecionado = null;
    }
  }

  function abrirRenovacao(r) {
    selecionada = r;
    tipoSelecionado = "RENOVACAO";
    $("#renovacaoObra").textContent = r.obra || "Obra não informada";
    $("#renovacaoLeitor").textContent =
      `${r.usuario || "Usuário não informado"} • ID ${r.usuarioId ?? "—"}`;
    $("#renovacaoDataAtual").textContent = fmtData(r.devolucaoAtual);
    $("#renovacaoSolicitadaEm").textContent =
      `Solicitada em ${fmtDataHora(r.solicitadoEm)}`;
    const input = $("#renovacaoNovaData");
    if (input && r.devolucaoAtual) {
      input.min = r.dataMinimaPermitida || "";
      input.max = r.dataMaximaPermitida || "";
      input.value = r.dataMaximaPermitida || "";
    }
    if ($("#renovacaoObservacao")) $("#renovacaoObservacao").value = "";
    modalRenovacao?.classList.add("active");
    modalRenovacao?.setAttribute("aria-hidden", "false");
  }
  function fecharRenovacao() {
    modalRenovacao?.classList.remove("active");
    modalRenovacao?.setAttribute("aria-hidden", "true");
    if (tipoSelecionado === "RENOVACAO") {
      selecionada = null;
      tipoSelecionado = null;
    }
  }

  async function decidirReserva(acao) {
    // Aprovação, rejeição e cancelamento compartilham o mesmo encerramento:
    // limpar seleção, fechar o modal e buscar novamente o estado persistido.
    if (tipoSelecionado !== "RESERVA" || !selecionada) return;
    const id = selecionada.id,
      botao =
        acao === "aprovar"
          ? $("#aprovarSolicitacao")
          : $("#confirmarRejeicaoSolicitacao"),
      original = botao?.innerHTML;
    if (botao) {
      botao.disabled = true;
      botao.innerHTML =
        '<i class="fa-solid fa-spinner fa-spin"></i> Processando...';
    }
    try {
      if (typeof window.csrfFetch !== "function")
        throw new Error("Componente CSRF não disponível.");
      const response = await window.csrfFetch(`${API_RESERVAS}/${id}/${acao}`, {
        method: "PATCH",
        headers: { Accept: "application/json" },
      });
      const atualizada = await lerResposta(response);
      reservas = reservas.map((r) => (r.id === id ? atualizada : r));
      renderizar();
      modalRejeitarReserva?.classList.remove("active");
      fecharReserva();
      toast(
        "success",
        acao === "aprovar" ? "Reserva aprovada." : "Reserva rejeitada.",
        { title: "Solicitação analisada" },
      );
    } catch (e) {
      toast("error", e.message, { title: "Falha ao analisar reserva" });
    } finally {
      if (botao) {
        botao.disabled = false;
        botao.innerHTML = original;
      }
    }
  }

  async function decidirRenovacao(acao) {
    // A data/observação são enviadas somente na decisão que as utiliza.
    if (tipoSelecionado !== "RENOVACAO" || !selecionada) return;
    const botao =
        acao === "aprovar" ? $("#aprovarRenovacao") : $("#rejeitarRenovacao"),
      original = botao?.innerHTML;
    if (botao) {
      botao.disabled = true;
      botao.innerHTML =
        '<i class="fa-solid fa-spinner fa-spin"></i> Processando...';
    }
    try {
      if (typeof window.csrfFetch !== "function")
        throw new Error("Componente CSRF não disponível.");
      const body = {
        observacao: $("#renovacaoObservacao")?.value?.trim() || null,
      };
      if (acao === "aprovar")
        body.novaDataDevolucao = $("#renovacaoNovaData")?.value || null;
      const response = await window.csrfFetch(
        `${API_RENOVACOES}/${selecionada.id}/${acao}`,
        {
          method: "PATCH",
          headers: {
            Accept: "application/json",
            "Content-Type": "application/json",
          },
          body: JSON.stringify(body),
        },
      );
      const atualizada = await lerResposta(response);
      renovacoes = renovacoes.map((r) =>
        r.id === selecionada.id ? atualizada : r,
      );
      renderizar();
      fecharRenovacao();
      toast(
        "success",
        acao === "aprovar"
          ? `Renovação aprovada até ${fmtData(atualizada.novaDataDevolucao)}.`
          : "Renovação rejeitada.",
        { title: "Renovação analisada" },
      );
    } catch (e) {
      toast("error", e.message, { title: "Falha ao analisar renovação" });
    } finally {
      if (botao) {
        botao.disabled = false;
        botao.innerHTML = original;
      }
    }
  }

  abasStatus.addEventListener("click", (e) => {
    const b = e.target.closest("button[data-status]");
    if (b) mostrarPainel(b.dataset.status === "SOLICITACOES");
  });
  tabela.addEventListener("click", (e) => {
    const rb = e.target.closest("[data-reserva-id]"),
      rn = e.target.closest("[data-renovacao-id]");
    if (rb) {
      const r = reservas.find((x) => x.id === Number(rb.dataset.reservaId));
      if (r) abrirReserva(r);
    } else if (rn) {
      const r = renovacoes.find((x) => x.id === Number(rn.dataset.renovacaoId));
      if (r) abrirRenovacao(r);
    }
  });

  $("#fecharModalSolicitacao")?.addEventListener("click", fecharReserva);
  $("#voltarSolicitacao")?.addEventListener("click", fecharReserva);
  $("#aprovarSolicitacao")?.addEventListener("click", () =>
    decidirReserva("aprovar"),
  );
  $("#rejeitarSolicitacao")?.addEventListener("click", () => {
    if (!selecionada) return;
    $("#textoRejeitarSolicitacao").textContent =
      `Deseja rejeitar a reserva de \"${selecionada.obra?.titulo || "esta obra"}\"?`;
    modalRejeitarReserva?.classList.add("active");
  });
  $("#cancelarRejeicaoSolicitacao")?.addEventListener("click", () =>
    modalRejeitarReserva?.classList.remove("active"),
  );
  $("#confirmarRejeicaoSolicitacao")?.addEventListener("click", () =>
    decidirReserva("rejeitar"),
  );

  $("#fecharModalRenovacao")?.addEventListener("click", fecharRenovacao);
  $("#voltarRenovacao")?.addEventListener("click", fecharRenovacao);
  $("#aprovarRenovacao")?.addEventListener("click", () =>
    decidirRenovacao("aprovar"),
  );
  $("#rejeitarRenovacao")?.addEventListener("click", () =>
    decidirRenovacao("rejeitar"),
  );
  modalReserva?.addEventListener("click", (e) => {
    if (e.target === modalReserva) fecharReserva();
  });
  modalRenovacao?.addEventListener("click", (e) => {
    if (e.target === modalRenovacao) fecharRenovacao();
  });

  botaoAtualizar?.addEventListener("click", async () => {
    const ativa =
      abasStatus.querySelector("button[data-status].active")?.dataset.status ||
      "TODOS";
    if (ativa !== "SOLICITACOES") return;
    botaoAtualizar.disabled = true;
    try {
      await carregarSolicitacoes({ silencioso: true });
      toast("success", "Solicitações atualizadas.", {
        title: "Atualização concluída",
      });
    } catch {
    } finally {
      botaoAtualizar.disabled = false;
    }
  });
  document.addEventListener("keydown", (e) => {
    if (e.key !== "Escape") return;
    if (modalRenovacao?.classList.contains("active")) fecharRenovacao();
    else if (modalRejeitarReserva?.classList.contains("active"))
      modalRejeitarReserva.classList.remove("active");
    else if (modalReserva?.classList.contains("active")) fecharReserva();
  });

  carregarSolicitacoes({ silencioso: true });
});
