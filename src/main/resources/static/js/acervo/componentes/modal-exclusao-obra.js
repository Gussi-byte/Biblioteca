function criarModalExclusaoObra({ aoConfirmar }) {
  const modal = document.getElementById("modalExcluirObra");
  const dialogo = modal?.querySelector(".delete-dialog");
  const texto = document.getElementById("textoModalExcluirObra");
  const botaoCancelar = document.getElementById("cancelarExclusaoObra");
  const botaoConfirmar = document.getElementById("confirmarExclusaoObra");
  let processando = false;
  let focoRetorno = null;

  const renderizarBotao = () => {
    if (!botaoConfirmar) return;
    botaoConfirmar.replaceChildren();

    const icone = document.createElement("i");
    icone.className = processando
      ? "fa-solid fa-spinner fa-spin"
      : "fa-regular fa-trash-can";
    icone.setAttribute("aria-hidden", "true");

    const rotulo = document.createElement("span");
    rotulo.textContent = processando ? "Excluindo..." : "Excluir obra";
    botaoConfirmar.append(icone, rotulo);
  };

  const definirProcessando = (novoEstado) => {
    processando = Boolean(novoEstado);
    dialogo?.setAttribute("aria-busy", String(processando));
    if (botaoCancelar) botaoCancelar.disabled = processando;
    if (botaoConfirmar) botaoConfirmar.disabled = processando;
    renderizarBotao();
  };

  const estaAberto = () => Boolean(modal?.classList.contains("active"));

  const fechar = ({ restaurarFoco = true } = {}) => {
    if (processando) return false;
    modal?.classList.remove("active");
    modal?.setAttribute("aria-hidden", "true");
    if (restaurarFoco) focoRetorno?.focus();
    return true;
  };

  const abrir = ({ titulo, elementoRetorno }) => {
    focoRetorno = elementoRetorno || document.activeElement;
    if (texto) {
      texto.textContent = titulo
        ? `Tem certeza de que deseja excluir “${titulo}”?`
        : "Tem certeza de que deseja excluir esta obra?";
    }

    definirProcessando(false);
    modal?.classList.add("active");
    modal?.setAttribute("aria-hidden", "false");
    requestAnimationFrame(() => botaoCancelar?.focus());
  };

  botaoCancelar?.addEventListener("click", () => fechar());
  botaoConfirmar?.addEventListener("click", () => {
    if (!processando) void aoConfirmar();
  });
  modal?.addEventListener("click", (evento) => {
    if (evento.target === modal) fechar();
  });
  modal?.addEventListener("keydown", (evento) => {
    if (evento.key !== "Tab") return;

    const botoes = [botaoCancelar, botaoConfirmar].filter(
      (botao) => botao && !botao.disabled,
    );
    if (!botoes.length) {
      evento.preventDefault();
      return;
    }

    const primeiro = botoes[0];
    const ultimo = botoes[botoes.length - 1];
    if (!botoes.includes(document.activeElement)) {
      evento.preventDefault();
      primeiro.focus();
    } else if (evento.shiftKey && document.activeElement === primeiro) {
      evento.preventDefault();
      ultimo.focus();
    } else if (!evento.shiftKey && document.activeElement === ultimo) {
      evento.preventDefault();
      primeiro.focus();
    }
  });

  definirProcessando(false);
  return { abrir, definirProcessando, estaAberto, fechar };
}

export { criarModalExclusaoObra };
