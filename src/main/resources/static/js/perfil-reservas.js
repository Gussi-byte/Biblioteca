/* ==========================================================
   PERFIL — MINHAS RESERVAS
   Responsável por:
   - Buscar as reservas do usuário autenticado
   - Exibir PENDENTE e APROVADA
   - Cancelar reservas
   - Tratar loading, vazio e erro
   - Evitar inserção insegura de conteúdo no DOM
   ========================================================== */

document.addEventListener("DOMContentLoaded", () => {
  const painel = document.querySelector('[data-profile-panel="reservas"]');

  if (!painel) {
    return;
  }

  const container = painel.querySelector("[data-reservas-container]");

  if (!container) {
    console.warn("Perfil: container de reservas não encontrado.");
    return;
  }

  const cancelModal = document.querySelector("#reservationCancelModal");
  const cancelModalDialog = cancelModal?.querySelector(
    ".reservation-confirm-modal",
  );
  const cancelModalDescription = cancelModal?.querySelector(
    "#reservationCancelDescription",
  );
  const cancelModalConfirm = cancelModal?.querySelector(
    "[data-reservation-cancel-confirm]",
  );
  const cancelModalCloseButtons = cancelModal?.querySelectorAll(
    "[data-reservation-cancel-close]",
  );

  let carregado = false;
  let carregando = false;
  let cancelamentoPendente = null;
  let ultimoBotaoCancelamento = null;

  /* ========================================================
     INTEGRAÇÃO COM AS ABAS
     ======================================================== */

  document.addEventListener("profile:tabchange", (event) => {
    if (event.detail?.tab !== "reservas") {
      return;
    }

    if (!carregado && !carregando) {
      carregarReservas();
    }
  });

  /*
   * Caso a página seja aberta diretamente em:
   *
   * /perfil#reservas
   *
   * o evento inicial pode ter ocorrido antes deste módulo
   * terminar de carregar.
   */
  if (window.location.hash === "#reservas") {
    carregarReservas();
  }

  /* ========================================================
     CARREGAMENTO
     ======================================================== */

  async function carregarReservas() {
    // O controle carregando evita chamadas concorrentes ao trocar rapidamente de aba.
    if (carregando) {
      return;
    }

    carregando = true;
    mostrarCarregando();

    try {
      const response = await fetch("/api/reservas/minhas", {
        method: "GET",
        headers: {
          Accept: "application/json",
        },
        credentials: "same-origin",
      });

      if (!response.ok) {
        throw new Error(
          `Não foi possível carregar as reservas. HTTP ${response.status}`,
        );
      }

      const reservas = await response.json();

      carregado = true;
      renderizarReservas(reservas);
    } catch (error) {
      console.error("Erro ao carregar reservas:", error);
      mostrarErro();
    } finally {
      carregando = false;
    }
  }

  /* ========================================================
     RENDERIZAÇÃO
     ======================================================== */

  function renderizarReservas(reservas) {
    // O backend informa permissões como podeCancelar; a interface apenas reflete
    // a decisão e não tenta reproduzir todas as transições do domínio.
    limparContainer();

    if (!Array.isArray(reservas)) {
      mostrarErro();
      return;
    }

    const reservasAtivas = reservas.filter((reserva) =>
      ["PENDENTE", "APROVADA"].includes(reserva.status),
    );

    if (reservasAtivas.length === 0) {
      mostrarVazio();
      return;
    }

    const lista = document.createElement("div");
    lista.className = "reservation-list";

    reservasAtivas.forEach((reserva) => {
      lista.appendChild(criarCardReserva(reserva));
    });

    container.appendChild(lista);
  }

  function criarCardReserva(reserva) {
    const card = document.createElement("article");
    card.className = "reservation-card";
    card.dataset.reservaId = reserva.id;

    /* ---------------- CAPA ---------------- */

    const coverWrapper = document.createElement("div");
    coverWrapper.className = "reservation-card__cover";

    const cover = document.createElement("img");

    cover.src = obterUrlCapa(reserva.obra?.capa);
    cover.alt = reserva.obra?.titulo
      ? `Capa da obra ${reserva.obra.titulo}`
      : "Capa da obra";

    cover.loading = "lazy";

    cover.addEventListener(
      "error",
      () => {
        cover.src = "/img/vazio.gif";
      },
      { once: true },
    );

    coverWrapper.appendChild(cover);

    /* ---------------- CONTEÚDO ---------------- */

    const content = document.createElement("div");
    content.className = "reservation-card__content";

    const header = document.createElement("div");
    header.className = "reservation-card__header";

    const titleGroup = document.createElement("div");

    const titulo = document.createElement("h3");

    /*
     * IMPORTANTE:
     * textContent é proposital.
     *
     * Não utilizamos innerHTML com dados vindos da API.
     */
    titulo.textContent = reserva.obra?.titulo || "Título não informado";

    const autor = document.createElement("p");
    autor.className = "reservation-card__author";
    autor.textContent = reserva.obra?.autor || "Autor não informado";

    titleGroup.append(titulo, autor);

    const status = criarStatus(reserva);

    header.append(titleGroup, status);

    /* ---------------- INFORMAÇÕES ---------------- */

    const info = document.createElement("div");
    info.className = "reservation-card__info";

    if (reserva.status === "PENDENTE") {
      const mensagem = document.createElement("p");

      mensagem.textContent =
        "Sua solicitação foi enviada e aguarda confirmação da biblioteca.";

      const detalhe = document.createElement("p");
      detalhe.className = "reservation-card__muted";

      detalhe.textContent =
        "O prazo para retirada começará somente após a aprovação.";

      info.append(mensagem, detalhe);
    }

    if (reserva.status === "APROVADA") {
      const mensagem = document.createElement("p");
      mensagem.textContent =
        "Sua reserva foi aprovada. A obra já pode ser retirada na biblioteca.";

      info.appendChild(mensagem);

      if (reserva.expiraEm) {
        const retirada = document.createElement("p");

        retirada.textContent = `Retire até ${formatarDataHora(reserva.expiraEm)}.`;

        info.appendChild(retirada);
      }

      if (
        reserva.diasRestantes !== null &&
        reserva.diasRestantes !== undefined
      ) {
        const dias = document.createElement("p");
        dias.className = "reservation-card__remaining";

        dias.textContent = formatarDiasRestantes(reserva.diasRestantes);

        info.appendChild(dias);
      }
    }

    /* ---------------- METADADOS ---------------- */

    const metadata = document.createElement("div");
    metadata.className = "reservation-card__metadata";

    if (reserva.criadoEm) {
      metadata.appendChild(
        criarMeta("Solicitada em", formatarData(reserva.criadoEm)),
      );
    }

    if (reserva.obra?.isbn) {
      metadata.appendChild(criarMeta("ISBN", reserva.obra.isbn));
    }

    /* ---------------- AÇÕES ---------------- */

    const actions = document.createElement("div");
    actions.className = "reservation-card__actions";

    if (reserva.podeCancelar) {
      const cancelar = document.createElement("button");

      cancelar.type = "button";
      cancelar.className = "btn-reservation btn-reservation--danger";

      cancelar.textContent = "Cancelar reserva";

      cancelar.addEventListener("click", () => {
        abrirModalCancelamento(reserva, card, cancelar);
      });

      actions.appendChild(cancelar);
    }

    content.append(header, info, metadata, actions);

    card.append(coverWrapper, content);

    return card;
  }

  /* ========================================================
     STATUS
     ======================================================== */

  function criarStatus(reserva) {
    const badge = document.createElement("span");

    badge.className = `reservation-status reservation-status--${reserva.status.toLowerCase()}`;

    if (reserva.status === "PENDENTE") {
      badge.textContent = "Aguardando aprovação";
      return badge;
    }

    if (reserva.status === "APROVADA") {
      badge.textContent = "Reserva aprovada";
      return badge;
    }

    badge.textContent = reserva.status;

    return badge;
  }

  /* ========================================================
     CANCELAMENTO
     ======================================================== */

  function abrirModalCancelamento(reserva, card, button) {
    // Guarda contexto e foco para concluir a ação ou cancelar sem perder navegação.
    if (
      !cancelModal ||
      !cancelModalDialog ||
      !cancelModalDescription ||
      !cancelModalConfirm
    ) {
      console.error("Modal de cancelamento de reserva não encontrado.");
      mostrarToast(
        "Não foi possível abrir a confirmação de cancelamento.",
        "error",
      );
      return;
    }

    cancelamentoPendente = { reserva, card, button };
    ultimoBotaoCancelamento = button;

    const titulo = reserva.obra?.titulo || "esta obra";
    cancelModalDescription.textContent = `Deseja cancelar a reserva de "${titulo}"?`;

    cancelModal.hidden = false;
    document.body.classList.add("reservation-modal-open");

    requestAnimationFrame(() => {
      cancelModal.classList.add("is-open");
      cancelModalDialog.focus();
    });
  }

  function fecharModalCancelamento({ devolverFoco = true } = {}) {
    if (!cancelModal || cancelModal.hidden) {
      return;
    }

    cancelModal.classList.remove("is-open");
    document.body.classList.remove("reservation-modal-open");

    window.setTimeout(() => {
      cancelModal.hidden = true;
    }, 160);

    cancelamentoPendente = null;

    if (
      devolverFoco &&
      ultimoBotaoCancelamento &&
      ultimoBotaoCancelamento.isConnected
    ) {
      ultimoBotaoCancelamento.focus();
    }
  }

  cancelModalCloseButtons?.forEach((button) => {
    button.addEventListener("click", () => fecharModalCancelamento());
  });

  cancelModal?.addEventListener("click", (event) => {
    if (event.target === cancelModal) {
      fecharModalCancelamento();
    }
  });

  document.addEventListener("keydown", (event) => {
    if (
      event.key === "Escape" &&
      cancelModal &&
      !cancelModal.hidden &&
      !cancelModalConfirm?.disabled
    ) {
      fecharModalCancelamento();
    }
  });

  cancelModalConfirm?.addEventListener("click", async () => {
    if (!cancelamentoPendente) {
      return;
    }

    const { reserva, card, button } = cancelamentoPendente;
    await cancelarReserva(reserva, card, button);
  });

  async function cancelarReserva(reserva, card, button) {
    // Após o DELETE, o card é atualizado/removido conforme a resposta confirmada.
    if (!cancelModalConfirm) {
      return;
    }

    button.disabled = true;
    cancelModalConfirm.disabled = true;
    cancelModalConfirm.setAttribute("aria-busy", "true");
    cancelModalConfirm.replaceChildren();

    const spinner = document.createElement("i");
    spinner.className = "fa-solid fa-spinner fa-spin";
    spinner.setAttribute("aria-hidden", "true");

    const label = document.createElement("span");
    label.textContent = "Cancelando...";
    cancelModalConfirm.append(spinner, label);

    try {
      if (typeof window.csrfFetch !== "function") {
        throw new Error("O componente de segurança CSRF não está disponível.");
      }

      const response = await window.csrfFetch(
        `/api/reservas/${reserva.id}/cancelar`,
        {
          method: "PATCH",
          headers: { Accept: "application/json" },
        },
      );

      if (!response.ok) {
        throw new Error(await obterMensagemErro(response));
      }

      const reservaAtualizada = await response.json();

      fecharModalCancelamento({ devolverFoco: false });
      card.remove();

      mostrarToast("A reserva foi cancelada com sucesso.", "success", {
        title: "Reserva cancelada",
      });

      if (!container.querySelector(".reservation-card")) {
        mostrarVazio();
      }

      document.dispatchEvent(
        new CustomEvent("profile:reservationchanged", {
          detail: {
            reservaId: reserva.id,
            status: reservaAtualizada?.status || "CANCELADA",
          },
        }),
      );
    } catch (error) {
      console.error("Erro ao cancelar reserva:", error);

      mostrarToast(
        error.message || "Não foi possível cancelar a reserva.",
        "error",
        { title: "Falha ao cancelar" },
      );

      button.disabled = false;
    } finally {
      cancelModalConfirm.disabled = false;
      cancelModalConfirm.removeAttribute("aria-busy");
      cancelModalConfirm.replaceChildren();

      const icon = document.createElement("i");
      icon.className = "fa-regular fa-circle-xmark";
      icon.setAttribute("aria-hidden", "true");

      const text = document.createElement("span");
      text.textContent = "Cancelar reserva";

      cancelModalConfirm.append(icon, text);
    }
  }

  /* ========================================================
     ESTADOS DA INTERFACE
     ======================================================== */

  function mostrarCarregando() {
    limparContainer();

    const state = criarEstado(
      "fa-solid fa-spinner fa-spin",
      "Carregando reservas",
      "Aguarde enquanto buscamos suas reservas.",
    );

    container.appendChild(state);
  }

  function mostrarVazio() {
    limparContainer();

    const state = criarEstado(
      "fa-regular fa-bookmark",
      "Nenhuma reserva ativa",
      "Você não possui reservas pendentes ou aprovadas no momento.",
    );

    container.appendChild(state);
  }

  function mostrarErro() {
    limparContainer();

    const state = criarEstado(
      "fa-solid fa-triangle-exclamation",
      "Não foi possível carregar suas reservas",
      "Tente novamente em alguns instantes.",
    );

    const button = document.createElement("button");

    button.type = "button";
    button.className = "btn-reservation";
    button.textContent = "Tentar novamente";

    button.addEventListener("click", () => {
      carregado = false;
      carregarReservas();
    });

    const content = state.querySelector(".profile-empty-state__content");

    content?.appendChild(button);

    container.appendChild(state);
  }

  function criarEstado(iconClass, title, message) {
    const wrapper = document.createElement("div");
    wrapper.className = "profile-empty-state";

    const content = document.createElement("div");
    content.className = "profile-empty-state__content";

    const iconWrapper = document.createElement("div");
    iconWrapper.className = "profile-empty-state__icon";
    iconWrapper.setAttribute("aria-hidden", "true");

    const icon = document.createElement("i");
    icon.className = iconClass;

    const heading = document.createElement("h2");
    heading.textContent = title;

    const paragraph = document.createElement("p");
    paragraph.textContent = message;

    iconWrapper.appendChild(icon);

    content.append(iconWrapper, heading, paragraph);

    wrapper.appendChild(content);

    return wrapper;
  }

  /* ========================================================
     HELPERS DE DOM
     ======================================================== */

  function criarMeta(label, value) {
    const item = document.createElement("span");
    item.className = "reservation-card__meta-item";

    const strong = document.createElement("strong");
    strong.textContent = `${label}: `;

    const text = document.createTextNode(value || "-");

    item.append(strong, text);

    return item;
  }

  function limparContainer() {
    /*
     * replaceChildren() remove os filhos existentes
     * sem interpretar HTML vindo de fontes externas.
     */
    container.replaceChildren();
  }

  /* ========================================================
     FORMATAÇÃO
     ======================================================== */

  function formatarData(value) {
    const data = new Date(value);

    if (Number.isNaN(data.getTime())) {
      return "-";
    }

    return new Intl.DateTimeFormat("pt-BR", {
      day: "2-digit",
      month: "2-digit",
      year: "numeric",
    }).format(data);
  }

  function formatarDataHora(value) {
    const data = new Date(value);

    if (Number.isNaN(data.getTime())) {
      return "-";
    }

    return new Intl.DateTimeFormat("pt-BR", {
      day: "2-digit",
      month: "2-digit",
      year: "numeric",
      hour: "2-digit",
      minute: "2-digit",
    }).format(data);
  }

  function formatarDiasRestantes(dias) {
    const quantidade = Number(dias);

    if (!Number.isFinite(quantidade)) {
      return "";
    }

    if (quantidade <= 0) {
      return "Último dia para retirada.";
    }

    if (quantidade === 1) {
      return "1 dia restante para retirada.";
    }

    return `${quantidade} dias restantes para retirada.`;
  }

  function obterUrlCapa(capa) {
    if (!capa) {
      return "/img/vazio.gif";
    }

    /*
     * Se o backend já retornar um caminho absoluto da aplicação,
     * preservamos.
     */
    if (capa.startsWith("/")) {
      return capa;
    }

    /*
     * Mantém o mesmo padrão usado pelo acervo.js:
     * /uploads/{nomeArquivoCapa}
     */
    return `/uploads/${encodeURIComponent(capa)}`;
  }

  /* ========================================================
     ERROS / TOAST
     ======================================================== */

  async function obterMensagemErro(response) {
    try {
      const contentType = response.headers.get("content-type") || "";

      if (contentType.includes("application/json")) {
        const body = await response.json();

        return (
          body.message ||
          body.mensagem ||
          body.error ||
          "Não foi possível concluir a operação."
        );
      }

      const text = await response.text();

      return text || "Não foi possível concluir a operação.";
    } catch {
      return "Não foi possível concluir a operação.";
    }
  }

  function mostrarToast(message, type = "info", options = {}) {
    if (window.toast && typeof window.toast[type] === "function") {
      window.toast[type](message, options);
      return;
    }

    console.log(`[${type}] ${message}`);
  }
});
