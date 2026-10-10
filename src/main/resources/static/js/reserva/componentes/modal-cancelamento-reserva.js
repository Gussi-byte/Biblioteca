function criarModalCancelamentoReserva({ aoConfirmar, aoErro }) {
  const modal = document.getElementById("reservationCancelModal");
  const dialogo = modal?.querySelector(".reservation-confirm-modal");
  const descricao = modal?.querySelector("#reservationCancelDescription");
  const botaoConfirmar = modal?.querySelector(
    "[data-reservation-cancel-confirm]",
  );
  const botoesFechar = modal?.querySelectorAll(
    "[data-reservation-cancel-close]",
  );
  let contexto = null;
  let focoAnterior = null;
  let processando = false;

  const renderizarBotao = () => {
    if (!botaoConfirmar) return;
    botaoConfirmar.replaceChildren();
    const icone = document.createElement("i");
    icone.className = processando
      ? "fa-solid fa-spinner fa-spin"
      : "fa-regular fa-circle-xmark";
    icone.setAttribute("aria-hidden", "true");
    const texto = document.createElement("span");
    texto.textContent = processando ? "Cancelando..." : "Cancelar reserva";
    botaoConfirmar.append(icone, texto);
  };

  const definirProcessando = (estado) => {
    processando = Boolean(estado);
    if (contexto?.botao) contexto.botao.disabled = processando;
    if (botaoConfirmar) {
      botaoConfirmar.disabled = processando;
      botaoConfirmar.toggleAttribute("aria-busy", processando);
    }
    renderizarBotao();
  };

  const fechar = ({ devolverFoco = true } = {}) => {
    if (!modal || modal.hidden || processando) return false;
    modal.classList.remove("is-open");
    document.body.classList.remove("reservation-modal-open");
    window.setTimeout(() => { modal.hidden = true; }, 160);
    contexto = null;
    if (devolverFoco && focoAnterior?.isConnected) focoAnterior.focus();
    return true;
  };

  const abrir = (novoContexto) => {
    if (!modal || !dialogo || !descricao || !botaoConfirmar) return false;
    contexto = novoContexto;
    focoAnterior = novoContexto.botao || document.activeElement;
    const titulo = novoContexto.reserva.obra?.titulo || "esta obra";
    descricao.textContent = `Deseja cancelar a reserva de "${titulo}"?`;
    definirProcessando(false);
    modal.hidden = false;
    document.body.classList.add("reservation-modal-open");
    requestAnimationFrame(() => {
      modal.classList.add("is-open");
      dialogo.focus();
    });
    return true;
  };

  botoesFechar?.forEach((botao) =>
    botao.addEventListener("click", () => fechar()),
  );
  modal?.addEventListener("click", (evento) => {
    if (evento.target === modal) fechar();
  });
  document.addEventListener("keydown", (evento) => {
    if (evento.key === "Escape" && !modal?.hidden) fechar();
  });
  botaoConfirmar?.addEventListener("click", async () => {
    if (!contexto || processando) return;
    definirProcessando(true);
    try {
      await aoConfirmar(contexto);
      definirProcessando(false);
      fechar({ devolverFoco: false });
    } catch (erro) {
      definirProcessando(false);
      aoErro(erro);
    }
  });

  renderizarBotao();
  return { abrir };
}

export { criarModalCancelamentoReserva };
