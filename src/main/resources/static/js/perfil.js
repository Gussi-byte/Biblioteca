/*
 * Interações do modal de empréstimo no perfil.
 * Lê os dados já renderizados nos cards, reflete o status no modal e mantém
 * foco, fechamento por teclado e mensagens acessíveis durante as ações.
 */
document.addEventListener("DOMContentLoaded", () => {
  /* ==========================================================
     ELEMENTOS PRINCIPAIS DO MODAL
     ========================================================== */

  const modal = document.getElementById("loanModal");
  const modalPanel = modal?.querySelector(".loan-modal");

  const detailsButtons = document.querySelectorAll(".details-button");

  const closeX = modal?.querySelector(".modal-close");
  const closeButton = modal?.querySelector(".modal-secondary-close");

  const renewButton = modal?.querySelector(".modal-renew");
  const cancelButton = modal?.querySelector(".modal-cancel-loan");

  /* ==========================================================
     CAMPOS QUE RECEBERÃO OS DADOS DA OBRA
     ========================================================== */

  const modalCover = document.getElementById("modalCover");
  const modalCategory = document.getElementById("modalCategory");
  const modalBookTitle = document.getElementById("modalBookTitle");
  const modalAuthor = document.getElementById("modalAuthor");

  const modalYear = document.getElementById("modalYear");
  const modalEdition = document.getElementById("modalEdition");
  const modalIsbn = document.getElementById("modalIsbn");
  const modalPages = document.getElementById("modalPages");
  const modalLanguage = document.getElementById("modalLanguage");

  const modalSummary = document.getElementById("modalSummary");

  const modalLoanDate = document.getElementById("modalLoanDate");
  const modalReturnDate = document.getElementById("modalReturnDate");
  const modalRemaining = document.getElementById("modalRemaining");

  const toast = document.getElementById("profileToast");

  /* ==========================================================
     VARIÁVEIS DE CONTROLE
     ========================================================== */

  let currentLoanCard = null;
  let lastFocusedElement = null;

  /* ==========================================================
     TOAST / MENSAGEM DE TESTE
     ========================================================== */

  function showToast(message) {
    if (!toast) {
      alert(message);
      return;
    }

    toast.textContent = message;

    toast.classList.add("is-visible");

    clearTimeout(showToast.timer);

    showToast.timer = setTimeout(() => {
      toast.classList.remove("is-visible");
    }, 2600);
  }

  /* ==========================================================
     DEFINIR COR DO STATUS
     ========================================================== */

  function setStatusStyle(card) {
    if (!modalRemaining || !card) {
      return;
    }

    modalRemaining.classList.remove("is-success", "is-warning", "is-danger");

    const status = (card.dataset.status || "").toLowerCase();

    /*
     * ATRASADO
     */

    if (status.includes("atras")) {
      modalRemaining.classList.add("is-danger");
    } else if (status.includes("vence")) {

    /*
     * VENCE EM BREVE
     */
      modalRemaining.classList.add("is-warning");
    } else {

    /*
     * EM DIA
     */
      modalRemaining.classList.add("is-success");
    }
  }

  /* ==========================================================
     PREENCHER O MODAL
     ========================================================== */

  function fillModal(card) {
    if (!card) {
      return;
    }

    /*
     * Os dados são obtidos diretamente dos atributos
     * data-* presentes em cada .loan-card do HTML.
     */

    const data = card.dataset;

    /* ----------------------------------------------------------
       CAPA
       ---------------------------------------------------------- */

    if (modalCover) {
      modalCover.src = data.cover || "";

      modalCover.alt = data.title
        ? `Capa da obra ${data.title}`
        : "Capa da obra";

      /*
       * Caso a imagem não seja encontrada,
       * o modal continua funcionando normalmente.
       */

      modalCover.onerror = () => {
        modalCover.removeAttribute("src");

        modalCover.alt = "Capa indisponível";
      };
    }

    /* ----------------------------------------------------------
       INFORMAÇÕES PRINCIPAIS
       ---------------------------------------------------------- */

    if (modalCategory) {
      modalCategory.textContent = data.category || "Livro";
    }

    if (modalBookTitle) {
      modalBookTitle.textContent = data.title || "Obra sem título";
    }

    if (modalAuthor) {
      modalAuthor.textContent = data.author || "Autor não informado";
    }

    /* ----------------------------------------------------------
       INFORMAÇÕES BIBLIOGRÁFICAS
       ---------------------------------------------------------- */

    if (modalYear) {
      modalYear.textContent = data.year || "—";
    }

    if (modalEdition) {
      modalEdition.textContent = data.edition || "—";
    }

    if (modalIsbn) {
      modalIsbn.textContent = data.isbn || "—";
    }

    if (modalPages) {
      modalPages.textContent = data.pages || "—";
    }

    if (modalLanguage) {
      modalLanguage.textContent = data.language || "—";
    }

    /* ----------------------------------------------------------
       RESUMO
       ---------------------------------------------------------- */

    if (modalSummary) {
      modalSummary.textContent = data.summary || "Resumo não informado.";
    }

    /* ----------------------------------------------------------
       DADOS DO EMPRÉSTIMO
       ---------------------------------------------------------- */

    if (modalLoanDate) {
      modalLoanDate.textContent = data.loanDate || "—";
    }

    if (modalReturnDate) {
      modalReturnDate.textContent = data.returnDate || "—";
    }

    if (modalRemaining) {
      modalRemaining.textContent = data.remaining || data.status || "—";
    }

    /*
     * Aplica a cor correspondente ao status.
     */

    setStatusStyle(card);
  }

  /* ==========================================================
     ABRIR MODAL
     ========================================================== */

  function openModal(card, triggerButton) {
    if (!modal) {
      console.error('Erro: elemento "#loanModal" não encontrado no HTML.');

      return;
    }

    if (!card) {
      console.error("Erro: não foi possível localizar o .loan-card.");

      return;
    }

    /*
     * Guarda o empréstimo atualmente selecionado.
     */

    currentLoanCard = card;

    /*
     * Guarda o botão que abriu o modal.
     * Isso permite devolver o foco ao fechar.
     */

    lastFocusedElement = triggerButton || document.activeElement;

    /*
     * Preenche o modal com os dados da obra.
     */

    fillModal(card);

    /*
     * O HTML possui:
     *
     * <div id="loanModal" hidden>
     *
     * Portanto precisamos remover o hidden
     * antes de exibir o modal.
     */

    modal.hidden = false;

    /*
     * requestAnimationFrame permite que o navegador
     * processe a remoção do hidden antes da animação.
     */

    requestAnimationFrame(() => {
      modal.classList.add("is-open");

      document.body.classList.add("modal-open");

      modal.setAttribute("aria-hidden", "false");

      /*
       * Move o foco para o popup.
       */

      modalPanel?.focus();
    });
  }

  /* ==========================================================
     FECHAR MODAL
     ========================================================== */

  function closeModal() {
    if (!modal) {
      return;
    }

    /*
     * Inicia animação de fechamento.
     */

    modal.classList.remove("is-open");

    document.body.classList.remove("modal-open");

    modal.setAttribute("aria-hidden", "true");

    /*
     * Espera a animação terminar antes
     * de aplicar hidden novamente.
     */

    setTimeout(() => {
      modal.hidden = true;

      currentLoanCard = null;

      /*
       * Retorna o foco para o botão
       * "Ver detalhes".
       */

      lastFocusedElement?.focus?.();
    }, 180);
  }

  /* ==========================================================
     BOTÕES "VER DETALHES"
     ========================================================== */

  detailsButtons.forEach((button) => {
    button.addEventListener("click", () => {
      /*
       * Procura o card correspondente ao botão clicado.
       */

      const card = button.closest(".loan-card");

      /*
       * Abre o popup usando os dados desse card.
       */

      openModal(card, button);
    });
  });

  /* ==========================================================
     FECHAR PELO X
     ========================================================== */

  closeX?.addEventListener("click", closeModal);

  /* ==========================================================
     FECHAR PELO BOTÃO "FECHAR"
     ========================================================== */

  closeButton?.addEventListener("click", closeModal);

  /* ==========================================================
     FECHAR CLICANDO FORA DO POP-UP
     ========================================================== */

  modal?.addEventListener("click", (event) => {
    /*
     * Somente fecha se o usuário clicar
     * diretamente no fundo escurecido.
     */

    if (event.target === modal) {
      closeModal();
    }
  });

  /* ==========================================================
     FECHAR COM ESC
     ========================================================== */

  document.addEventListener("keydown", (event) => {
    if (event.key === "Escape" && modal && !modal.hidden) {
      closeModal();
    }
  });

  /* ==========================================================
     RENOVAR EMPRÉSTIMO PELO POP-UP
     ========================================================== */

  renewButton?.addEventListener("click", () => {
    if (!currentLoanCard) {
      return;
    }

    const title = currentLoanCard.dataset.title || "esta obra";

    /*
     * TESTE / MOCK
     *
     * Posteriormente esta parte poderá ser
     * substituída por uma chamada ao backend:
     *
     * fetch(...)
     */

    showToast("Solicitação de renovação será disponibilizada na próxima etapa.");
  });

  /* ==========================================================
     CANCELAR EMPRÉSTIMO PELO POP-UP
     ========================================================== */

  cancelButton?.addEventListener("click", () => {
    if (!currentLoanCard) {
      return;
    }

    const title = currentLoanCard.dataset.title || "esta obra";

    const confirmed = confirm(
      `Teste: deseja realmente cancelar o empréstimo de "${title}"?`,
    );

    if (!confirmed) {
      return;
    }

    /*
     * TESTE / MOCK
     */

    showToast("Cancelamento de empréstimo ainda não está disponível.");

    /*
     * Fecha o popup após a confirmação.
     */

    closeModal();
  });

  /* ==========================================================
     BOTÃO RENOVAR DIRETAMENTE NO CARD
     ========================================================== */

  const quickRenewButtons = document.querySelectorAll(".quick-renew-button");

  quickRenewButtons.forEach((button) => {
    button.addEventListener("click", () => {
      const card = button.closest(".loan-card");

      const title = card?.dataset.title || "esta obra";

      /*
       * TESTE / MOCK
       */

      showToast("Solicitação de renovação será disponibilizada na próxima etapa.");
    });
  });

  /* ==========================================================
     DEBUG
     ========================================================== */

  console.log(
    `Perfil carregado: ${detailsButtons.length} botão(ões) "Ver detalhes" encontrado(s).`,
  );
});
