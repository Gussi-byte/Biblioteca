/* ==========================================================
   EMPRÉSTIMOS — SOLICITAÇÕES DE RESERVA
   Arquivo complementar ao emprestimos.js atual.
   ========================================================== */

document.addEventListener("DOMContentLoaded", () => {
  const API_RESERVAS = "/api/admin/reservas";

  const abasStatus = document.querySelector("#abasStatus");
  const abaSolicitacoes = abasStatus?.querySelector(
    '[data-status="SOLICITACOES"]',
  );

  const painelEmprestimos = document.querySelector("#painelTabelaEmprestimos");
  const rodapeEmprestimos = document.querySelector("#rodapeTabelaEmprestimos");
  const contadorEmprestimos = document.querySelector("#contadorEmprestimos");
  const painelSolicitacoes = document.querySelector("#painelSolicitacoes");
  const tabelaSolicitacoes = document.querySelector("#tabelaSolicitacoesBody");
  const contadorSolicitacoes = document.querySelector("#contadorSolicitacoes");
  const contadorAba = document.querySelector("#contadorSolicitacoesAba");
  const botaoAtualizar = document.querySelector("#atualizarPainel");

  const modal = document.querySelector("#modalSolicitacaoReserva");
  const fecharModal = document.querySelector("#fecharModalSolicitacao");
  const voltarModal = document.querySelector("#voltarSolicitacao");
  const botaoAprovar = document.querySelector("#aprovarSolicitacao");
  const botaoRejeitar = document.querySelector("#rejeitarSolicitacao");

  const modalRejeitar = document.querySelector("#modalRejeitarSolicitacao");
  const cancelarRejeicao = document.querySelector(
    "#cancelarRejeicaoSolicitacao",
  );
  const confirmarRejeicao = document.querySelector(
    "#confirmarRejeicaoSolicitacao",
  );
  const textoRejeicao = document.querySelector("#textoRejeitarSolicitacao");

  const capa = document.querySelector("#solicitacaoCapa");
  const titulo = document.querySelector("#solicitacaoTitulo");
  const autor = document.querySelector("#solicitacaoAutor");
  const isbn = document.querySelector("#solicitacaoIsbn");
  const usuario = document.querySelector("#solicitacaoUsuario");
  const usuarioInfo = document.querySelector("#solicitacaoUsuarioInfo");
  const data = document.querySelector("#solicitacaoData");

  let reservas = [];
  let reservaSelecionada = null;
  let carregado = false;
  let carregando = false;

  if (
    !abasStatus ||
    !abaSolicitacoes ||
    !painelSolicitacoes ||
    !tabelaSolicitacoes
  ) {
    return;
  }

  function toast(tipo, mensagem, opcoes = {}) {
    if (window.toast && typeof window.toast[tipo] === "function") {
      window.toast[tipo](mensagem, opcoes);
      return;
    }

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

  function formatarDataHora(valor) {
    if (!valor) return "—";

    const valorNormalizado =
      typeof valor === "string" && !/[zZ]|[+-]\d\d:\d\d$/.test(valor)
        ? `${valor}`
        : valor;

    const dt = new Date(valorNormalizado);

    if (Number.isNaN(dt.getTime())) {
      return "—";
    }

    return new Intl.DateTimeFormat("pt-BR", {
      day: "2-digit",
      month: "2-digit",
      year: "numeric",
      hour: "2-digit",
      minute: "2-digit",
    }).format(dt);
  }

  function criarDataSolicitacao(valor) {
    const wrap = document.createElement("div");
    wrap.className = "request-date";

    const icon = document.createElement("span");
    icon.className = "request-date__icon";
    icon.setAttribute("aria-hidden", "true");

    const iconElement = document.createElement("i");
    iconElement.className = "fa-regular fa-calendar";
    icon.appendChild(iconElement);

    const texto = document.createElement("div");
    texto.className = "request-date__text";

    if (!valor) {
      const vazio = document.createElement("span");
      vazio.className = "request-date__day";
      vazio.textContent = "—";
      texto.appendChild(vazio);
      wrap.append(icon, texto);
      return wrap;
    }

    const valorNormalizado =
      typeof valor === "string" && !/[zZ]|[+-]\d\d:\d\d$/.test(valor)
        ? `${valor}`
        : valor;

    const dt = new Date(valorNormalizado);

    if (Number.isNaN(dt.getTime())) {
      const fallback = document.createElement("span");
      fallback.className = "request-date__day";
      fallback.textContent = formatarDataHora(valor);
      texto.appendChild(fallback);
      wrap.append(icon, texto);
      return wrap;
    }

    const dia = document.createElement("span");
    dia.className = "request-date__day";
    dia.textContent = new Intl.DateTimeFormat("pt-BR", {
      day: "2-digit",
      month: "2-digit",
      year: "numeric",
    }).format(dt);

    const hora = document.createElement("span");
    hora.className = "request-date__time";
    hora.textContent = new Intl.DateTimeFormat("pt-BR", {
      hour: "2-digit",
      minute: "2-digit",
    }).format(dt);

    texto.append(dia, hora);
    wrap.append(icon, texto);

    return wrap;
  }

  function iniciais(nome) {
    return (
      String(nome || "?")
        .trim()
        .split(/\s+/)
        .slice(0, 2)
        .map((parte) => parte.charAt(0).toUpperCase())
        .join("") || "?"
    );
  }

  function obterUrlCapa(nome) {
    const arquivo = String(nome || "").trim();
    return arquivo
      ? `/uploads/${encodeURIComponent(arquivo)}`
      : "/img/vazio.gif";
  }

  function reservasPendentes() {
    return reservas.filter((reserva) => reserva.status === "PENDENTE");
  }

  function atualizarContadores() {
    const total = reservasPendentes().length;

    contadorAba.textContent = String(total);
    contadorAba.hidden = total === 0;

    if (contadorSolicitacoes) {
      contadorSolicitacoes.textContent =
        total === 1
          ? "Exibindo 1 solicitação pendente"
          : `Exibindo ${total} solicitações pendentes`;
    }
  }

  function criarEstadoTabela(mensagem) {
    tabelaSolicitacoes.replaceChildren();

    const tr = document.createElement("tr");
    const td = document.createElement("td");

    td.colSpan = 5;
    td.className = "requests-table__state";
    td.textContent = mensagem;

    tr.appendChild(td);
    tabelaSolicitacoes.appendChild(tr);
  }

  function renderizarSolicitacoes() {
    const lista = reservasPendentes();

    atualizarContadores();

    if (!lista.length) {
      criarEstadoTabela("Nenhuma solicitação de reserva aguardando aprovação.");
      return;
    }

    tabelaSolicitacoes.replaceChildren();

    lista.forEach((reserva) => {
      const tr = document.createElement("tr");

      // Obra
      const tdObra = document.createElement("td");
      const obraWrap = document.createElement("div");
      obraWrap.className = "requests-book";

      const img = document.createElement("img");
      img.className = "requests-book__cover";
      img.src = obterUrlCapa(reserva.obra?.capa);
      img.alt = reserva.obra?.titulo
        ? `Capa da obra ${reserva.obra.titulo}`
        : "Capa da obra";
      img.addEventListener(
        "error",
        () => {
          img.src = "/img/vazio.gif";
        },
        { once: true },
      );

      const obraTexto = document.createElement("div");
      const obraTitulo = document.createElement("strong");
      obraTitulo.textContent = reserva.obra?.titulo || "Título não informado";
      const obraAutor = document.createElement("small");
      obraAutor.textContent = reserva.obra?.autor || "Autor não informado";
      obraTexto.append(obraTitulo, obraAutor);
      obraWrap.append(img, obraTexto);
      tdObra.appendChild(obraWrap);

      // Leitor
      const tdLeitor = document.createElement("td");
      const leitorWrap = document.createElement("div");
      leitorWrap.className = "requests-reader";

      const avatar = document.createElement("span");
      avatar.className = "requests-reader__avatar";
      avatar.textContent = iniciais(reserva.usuario?.nome);

      const leitorTexto = document.createElement("div");
      const leitorNome = document.createElement("strong");
      leitorNome.textContent = reserva.usuario?.nome || "Usuário não informado";
      const leitorEmail = document.createElement("small");
      leitorEmail.textContent =
        reserva.usuario?.email || "E-mail não informado";
      leitorTexto.append(leitorNome, leitorEmail);
      leitorWrap.append(avatar, leitorTexto);
      tdLeitor.appendChild(leitorWrap);

      // Data
      const tdData = document.createElement("td");
      tdData.className = "requests-table__date-cell";
      tdData.appendChild(criarDataSolicitacao(reserva.criadoEm));

      // Status
      const tdStatus = document.createElement("td");
      const badge = document.createElement("span");
      badge.className = "request-pending-badge";
      const dot = document.createElement("i");
      dot.className = "fa-solid fa-circle";
      dot.setAttribute("aria-hidden", "true");
      const badgeText = document.createElement("span");
      badgeText.textContent = "Pendente";
      badge.append(dot, badgeText);
      tdStatus.appendChild(badge);

      // Ações
      const tdAcoes = document.createElement("td");
      const visualizar = document.createElement("button");
      visualizar.type = "button";
      visualizar.className = "request-view-btn";
      visualizar.dataset.reservaId = String(reserva.id);
      visualizar.title = "Analisar solicitação";
      visualizar.setAttribute(
        "aria-label",
        `Analisar reserva de ${reserva.obra?.titulo || "obra"}`,
      );

      const eye = document.createElement("i");
      eye.className = "fa-regular fa-eye";
      eye.setAttribute("aria-hidden", "true");
      visualizar.appendChild(eye);
      tdAcoes.appendChild(visualizar);

      tr.append(tdObra, tdLeitor, tdData, tdStatus, tdAcoes);
      tabelaSolicitacoes.appendChild(tr);
    });
  }

  async function carregarSolicitacoes({ silencioso = false } = {}) {
    if (carregando) return;

    carregando = true;

    if (!silencioso) {
      criarEstadoTabela("Carregando solicitações...");
    }

    try {
      const response = await fetch(API_RESERVAS, {
        headers: { Accept: "application/json" },
        credentials: "same-origin",
      });

      reservas = await lerResposta(response);
      carregado = true;
      renderizarSolicitacoes();
    } catch (erro) {
      console.error("Erro ao carregar solicitações:", erro);
      criarEstadoTabela("Não foi possível carregar as solicitações.");
      toast("error", erro.message, {
        title: "Falha ao carregar reservas",
      });
    } finally {
      carregando = false;
    }
  }

  function mostrarPainelSolicitacoes(ativo) {
    painelSolicitacoes.hidden = !ativo;

    if (painelEmprestimos) {
      painelEmprestimos.hidden = ativo;
    }

    if (rodapeEmprestimos) {
      rodapeEmprestimos.hidden = ativo;
      rodapeEmprestimos.style.display = ativo ? "none" : "";
    }

    if (contadorEmprestimos) {
      contadorEmprestimos.hidden = ativo;
      contadorEmprestimos.style.display = ativo ? "none" : "";
    }

    document.querySelectorAll("[data-loan-only]").forEach((elemento) => {
      elemento.hidden = ativo;
      elemento.style.display = ativo ? "none" : "";
    });

    if (ativo && !carregado) {
      carregarSolicitacoes();
    }
  }

  function preencherModal(reserva) {
    reservaSelecionada = reserva;

    capa.src = obterUrlCapa(reserva.obra?.capa);
    capa.alt = reserva.obra?.titulo
      ? `Capa da obra ${reserva.obra.titulo}`
      : "Capa da obra";

    capa.onerror = () => {
      capa.onerror = null;
      capa.src = "/img/vazio.gif";
    };

    titulo.textContent = reserva.obra?.titulo || "Título não informado";
    autor.textContent = reserva.obra?.autor || "Autor não informado";
    isbn.textContent = `ISBN: ${reserva.obra?.isbn || "não informado"}`;

    usuario.textContent = reserva.usuario?.nome || "Usuário não informado";

    const detalhesUsuario = [];
    if (reserva.usuario?.id) detalhesUsuario.push(`ID: ${reserva.usuario.id}`);
    if (reserva.usuario?.email) detalhesUsuario.push(reserva.usuario.email);

    usuarioInfo.textContent = detalhesUsuario.join(" • ") || "—";
    data.textContent = formatarDataHora(reserva.criadoEm);
  }

  function abrirModalReserva(reserva) {
    preencherModal(reserva);
    modal?.classList.add("active");
    modal?.setAttribute("aria-hidden", "false");
  }

  function fecharModalReserva() {
    modal?.classList.remove("active");
    modal?.setAttribute("aria-hidden", "true");
    reservaSelecionada = null;
  }

  function abrirConfirmacaoRejeicao() {
    if (!reservaSelecionada) return;

    textoRejeicao.textContent = `Deseja rejeitar a reserva de "${reservaSelecionada.obra?.titulo || "esta obra"}"?`;

    modalRejeitar?.classList.add("active");
    modalRejeitar?.setAttribute("aria-hidden", "false");
  }

  function fecharConfirmacaoRejeicao() {
    modalRejeitar?.classList.remove("active");
    modalRejeitar?.setAttribute("aria-hidden", "true");
  }

  async function alterarStatus(acao) {
    if (!reservaSelecionada) return;

    const id = reservaSelecionada.id;
    const botao = acao === "aprovar" ? botaoAprovar : confirmarRejeicao;
    const original = botao.innerHTML;

    botao.disabled = true;
    botao.innerHTML =
      '<i class="fa-solid fa-spinner fa-spin"></i> Processando...';

    try {
      if (typeof window.csrfFetch !== "function") {
        throw new Error("O componente de segurança CSRF não está disponível.");
      }

      const response = await window.csrfFetch(`${API_RESERVAS}/${id}/${acao}`, {
        method: "PATCH",
        headers: { Accept: "application/json" },
      });

      const atualizada = await lerResposta(response);

      reservas = reservas.map((reserva) =>
        reserva.id === id ? atualizada : reserva,
      );

      renderizarSolicitacoes();

      if (acao === "rejeitar") {
        fecharConfirmacaoRejeicao();
      }

      fecharModalReserva();

      toast(
        "success",
        acao === "aprovar"
          ? "A reserva foi aprovada e o prazo para retirada começou a contar."
          : "A solicitação foi rejeitada e a obra voltou a ficar disponível.",
        {
          title:
            acao === "aprovar" ? "Reserva aprovada" : "Solicitação rejeitada",
        },
      );
    } catch (erro) {
      console.error(`Erro ao ${acao} reserva:`, erro);

      toast("error", erro.message, {
        title: acao === "aprovar" ? "Falha ao aprovar" : "Falha ao rejeitar",
      });
    } finally {
      botao.disabled = false;
      botao.innerHTML = original;
    }
  }

  abasStatus.addEventListener("click", (event) => {
    const botao = event.target.closest("button[data-status]");
    if (!botao) return;

    mostrarPainelSolicitacoes(botao.dataset.status === "SOLICITACOES");
  });

  tabelaSolicitacoes.addEventListener("click", (event) => {
    const botao = event.target.closest("[data-reserva-id]");
    if (!botao) return;

    const id = Number(botao.dataset.reservaId);
    const reserva = reservas.find((item) => item.id === id);

    if (reserva) {
      abrirModalReserva(reserva);
    }
  });

  botaoAtualizar?.addEventListener("click", async () => {
    if (botaoAtualizar.disabled) {
      return;
    }

    const abaAtiva = abasStatus.querySelector("button[data-status].active");

    const statusAtivo = abaAtiva?.dataset.status || "TODOS";

    botaoAtualizar.disabled = true;
    botaoAtualizar.classList.add("is-loading");
    botaoAtualizar.setAttribute("aria-busy", "true");

    try {
      if (statusAtivo === "SOLICITACOES") {
        await carregarSolicitacoes({ silencioso: true });
      } else if (typeof window.carregarEmprestimos === "function") {
        await window.carregarEmprestimos();
      } else if (typeof carregarEmprestimos === "function") {
        await carregarEmprestimos();
      } else {
        throw new Error(
          "A rotina de atualização dos empréstimos não está disponível.",
        );
      }

      toast("success", "Dados atualizados.", {
        title: "Atualização concluída",
        duration: 2500,
      });
    } catch (erro) {
      console.error("Erro ao atualizar a aba atual:", erro);

      toast("error", erro.message || "Não foi possível atualizar os dados.", {
        title: "Falha ao atualizar",
      });
    } finally {
      botaoAtualizar.disabled = false;
      botaoAtualizar.classList.remove("is-loading");
      botaoAtualizar.removeAttribute("aria-busy");
    }
  });

  fecharModal?.addEventListener("click", fecharModalReserva);
  voltarModal?.addEventListener("click", fecharModalReserva);

  modal?.addEventListener("click", (event) => {
    if (event.target === modal) {
      fecharModalReserva();
    }
  });

  botaoAprovar?.addEventListener("click", () => alterarStatus("aprovar"));
  botaoRejeitar?.addEventListener("click", abrirConfirmacaoRejeicao);

  cancelarRejeicao?.addEventListener("click", fecharConfirmacaoRejeicao);

  modalRejeitar?.addEventListener("click", (event) => {
    if (event.target === modalRejeitar) {
      fecharConfirmacaoRejeicao();
    }
  });

  confirmarRejeicao?.addEventListener("click", () => alterarStatus("rejeitar"));

  document.addEventListener("keydown", (event) => {
    if (event.key !== "Escape") return;

    if (modalRejeitar?.classList.contains("active")) {
      fecharConfirmacaoRejeicao();
      return;
    }

    if (modal?.classList.contains("active")) {
      fecharModalReserva();
    }
  });

  carregarSolicitacoes({ silencioso: true });
});
