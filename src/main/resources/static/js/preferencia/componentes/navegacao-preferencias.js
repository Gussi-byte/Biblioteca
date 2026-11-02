function criarNavegacaoPreferencias({
  modal,
  dialogo,
  botaoAbrir,
  botoesFechar,
  abas,
  paineis,
  aoAbrir,
  aoFechar,
}) {
  let focoAnterior = null;
  const seletorFoco = [
    "button:not([disabled])",
    "input:not([disabled])",
    "textarea:not([disabled])",
    "select:not([disabled])",
    "[href]",
    "[tabindex]:not([tabindex='-1'])",
  ].join(",");

  function selecionarAba(abaSelecionada, moverFoco = false) {
    const nomeSelecionado = abaSelecionada.dataset.preferencesTab;
    abas.forEach((aba) => {
      const selecionada = aba === abaSelecionada;
      aba.classList.toggle("is-active", selecionada);
      aba.setAttribute("aria-selected", String(selecionada));
      aba.setAttribute("tabindex", selecionada ? "0" : "-1");
    });
    paineis.forEach((painel) => {
      const selecionado = painel.dataset.preferencesPanel === nomeSelecionado;
      painel.classList.toggle("is-active", selecionado);
      painel.hidden = !selecionado;
    });
    if (moverFoco) abaSelecionada.focus();
  }

  function abrir() {
    focoAnterior = document.activeElement;
    aoAbrir?.();
    modal.classList.add("is-open");
    modal.setAttribute("aria-hidden", "false");
    document.body.classList.add("preferences-modal-open");
    window.requestAnimationFrame(() => dialogo?.focus());
  }

  function fechar(opcoes = {}) {
    aoFechar?.({
      restaurarTema: opcoes.restaurarTema ?? true,
      restaurarImagens: opcoes.restaurarImagens ?? true,
    });
    modal.classList.remove("is-open");
    modal.setAttribute("aria-hidden", "true");
    document.body.classList.remove("preferences-modal-open");
    focoAnterior?.focus();
  }

  botaoAbrir.addEventListener("click", abrir);
  botoesFechar.forEach((botao) => {
    botao.addEventListener("click", () => fechar());
  });
  modal.addEventListener("click", (evento) => {
    if (evento.target === modal) fechar();
  });

  abas.forEach((aba, indice) => {
    aba.addEventListener("click", () => selecionarAba(aba));
    aba.addEventListener("keydown", (evento) => {
      const teclas = [
        "ArrowLeft",
        "ArrowRight",
        "ArrowUp",
        "ArrowDown",
        "Home",
        "End",
      ];
      if (!teclas.includes(evento.key)) return;
      evento.preventDefault();
      let proximoIndice = indice;
      if (["ArrowRight", "ArrowDown"].includes(evento.key)) {
        proximoIndice = (indice + 1) % abas.length;
      }
      if (["ArrowLeft", "ArrowUp"].includes(evento.key)) {
        proximoIndice = (indice - 1 + abas.length) % abas.length;
      }
      if (evento.key === "Home") proximoIndice = 0;
      if (evento.key === "End") proximoIndice = abas.length - 1;
      selecionarAba(abas[proximoIndice], true);
    });
  });

  modal.addEventListener("keydown", (evento) => {
    if (evento.key === "Escape") {
      evento.preventDefault();
      fechar();
      return;
    }
    if (evento.key !== "Tab") return;
    const focaveis = Array.from(modal.querySelectorAll(seletorFoco)).filter(
      (elemento) => !elemento.closest("[hidden]") && elemento.offsetParent !== null,
    );
    if (!focaveis.length) return;
    const primeiro = focaveis[0];
    const ultimo = focaveis[focaveis.length - 1];
    if (evento.shiftKey && document.activeElement === primeiro) {
      evento.preventDefault();
      ultimo.focus();
    } else if (!evento.shiftKey && document.activeElement === ultimo) {
      evento.preventDefault();
      primeiro.focus();
    }
  });

  return Object.freeze({ abrir, fechar, selecionarAba });
}

export { criarNavegacaoPreferencias };
