/** Confirmação compartilhada; o diálogo nativo mantém foco e fundo inerte. */
function criarModalCancelamentoReserva({ aoConfirmar, aoErro, restaurarFoco }) {
  const modal = document.getElementById("reservationCancelModal");
  const descricao = modal?.querySelector("#reservationCancelDescription");
  const confirmar = modal?.querySelector("[data-reservation-cancel-confirm]");
  const erroVisivel = modal?.querySelector("[data-reservation-cancel-error]");
  const fecharBotoes = [...(modal?.querySelectorAll("[data-reservation-cancel-close]") || [])];
  let contexto = null, focoAnterior = null, encerramento = null, processando = false;

  function definirProcessando(valor) {
    processando = valor;
    modal?.setAttribute("closedby", valor ? "none" : "closerequest");
    if (contexto?.botao?.isConnected) contexto.botao.disabled = valor;
    for (const botao of fecharBotoes) botao.disabled = valor;
    if (!confirmar) return;
    confirmar.disabled = valor;
    confirmar.toggleAttribute("aria-busy", valor);
    const icone = confirmar.querySelector("i"), texto = confirmar.querySelector("span");
    if (icone) icone.className = valor ? "fa-solid fa-spinner fa-spin" : "fa-regular fa-circle-xmark";
    if (texto) texto.textContent = valor ? "Cancelando..." : "Cancelar reserva";
  }
  function fechar(confirmado = false) {
    if (!modal?.open || processando) return false;
    encerramento = { contexto, confirmado };
    modal.close();
    return true;
  }
  modal?.addEventListener("close", () => {
    document.body.classList.remove("reservation-modal-open");
    const fechamento = encerramento || { contexto, confirmado: false };
    contexto = null;
    encerramento = null;
    if ((fechamento.confirmado || !focoAnterior?.isConnected) && restaurarFoco) restaurarFoco(fechamento.contexto);
    else if (focoAnterior?.isConnected) focoAnterior.focus({ preventScroll: true });
    focoAnterior = null;
  });
  modal?.addEventListener("cancel", evento => {
    if (processando) evento.preventDefault();
    else encerramento = { contexto, confirmado: false };
  });
  modal?.addEventListener("keydown", evento => {
    if (evento.key === "Escape" && processando) {
      evento.preventDefault();
      return;
    }
    if (evento.key !== "Tab") return;
    const botoes = [...modal.querySelectorAll("button:not(:disabled)")];
    const destino = evento.shiftKey ? botoes.at(-1) : botoes[0];
    const limite = evento.shiftKey ? botoes[0] : botoes.at(-1);
    if (!destino || document.activeElement === limite) {
      evento.preventDefault();
      destino?.focus();
    }
  });
  fecharBotoes.forEach(botao => botao.addEventListener("click", () => fechar()));
  modal?.addEventListener("click", evento => {
    if (evento.target !== modal) return;
    const caixa = modal.getBoundingClientRect();
    if (evento.clientX < caixa.left || evento.clientX > caixa.right
        || evento.clientY < caixa.top || evento.clientY > caixa.bottom) fechar();
  });
  confirmar?.addEventListener("click", async () => {
    if (!contexto || processando) return;
    if (erroVisivel) { erroVisivel.hidden = true; erroVisivel.textContent = ""; }
    definirProcessando(true);
    try {
      await aoConfirmar(contexto);
      definirProcessando(false);
      fechar(true);
    } catch (erro) {
      definirProcessando(false);
      if (erroVisivel) {
        erroVisivel.textContent = erro instanceof Error ? erro.message : "Não foi possível cancelar a reserva.";
        erroVisivel.hidden = false;
      }
      aoErro?.(erro);
    }
  });
  return {
    abrir(novoContexto) {
      if (!modal || typeof modal.showModal !== "function" || !descricao || !confirmar
          || modal.open || encerramento || processando) return false;
      contexto = novoContexto;
      focoAnterior = novoContexto.botao || document.activeElement;
      descricao.textContent = 'Deseja cancelar a reserva de "' + (novoContexto.reserva.obra?.titulo || "esta obra") + '"?';
      if (erroVisivel) { erroVisivel.hidden = true; erroVisivel.textContent = ""; }
      definirProcessando(false);
      document.body.classList.add("reservation-modal-open");
      modal.showModal();
      return true;
    },
  };
}
export { criarModalCancelamentoReserva };
