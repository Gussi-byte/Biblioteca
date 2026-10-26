  const raiz = document.documentElement;
  const inicio = performance.now();
  const tarefas = new Set();
  const atrasoParaExibir = 120;
  const tempoMinimoVisivel = 420;
  const tempoMaximo = 12000;
  let paginaCarregada = document.readyState === "complete";
  let exibidoEm = null;
  let finalizado = false;
  let cicloExibicao = 0;
  let temporizadorSaida = null;
  let temporizadorLimite = null;

  raiz.classList.add("page-loading");
  raiz.setAttribute("aria-busy", "true");

  function elemento(seletor) {
    return document.querySelector(seletor);
  }

  function atualizarStatus(mensagem) {
    const status = elemento("[data-loader-status]");
    if (status && mensagem) status.textContent = mensagem;
  }

  function medirNavegacao() {
    const navegacao = performance.getEntriesByType?.("navigation")?.[0];
    const saida = elemento("[data-loader-latency]");
    if (!saida) return;

    if (navegacao?.responseStart > 0) {
      const resposta = Math.max(
        0,
        Math.round(navegacao.responseStart - navegacao.requestStart),
      );
      const qualidade = resposta <= 200
        ? "rápida"
        : resposta <= 600
          ? "moderada"
          : "alta";
      saida.textContent = `${resposta} ms · ${qualidade}`;
      return;
    }

    saida.textContent = `${Math.round(performance.now() - inicio)} ms`;
  }

  function medirRede() {
    const conexao = navigator.connection
      || navigator.mozConnection
      || navigator.webkitConnection;
    const saida = elemento("[data-loader-network]");
    const item = elemento("[data-loader-network-item]");

    if (!saida || !item) return;

    const partes = [];
    if (Number.isFinite(conexao?.downlink)) {
      partes.push(`~${conexao.downlink} Mb/s`);
    }
    if (Number.isFinite(conexao?.rtt)) partes.push(`RTT ${conexao.rtt} ms`);

    if (partes.length) {
      saida.textContent = partes.join(" · ");
    } else {
      item.hidden = true;
      item.parentElement?.classList.add("page-loader__metrics--single");
    }
  }

  function remover() {
    if (!paginaCarregada || tarefas.size > 0 || finalizado) return;
    finalizado = true;
    if (temporizadorLimite !== null) {
      clearTimeout(temporizadorLimite);
      temporizadorLimite = null;
    }
    raiz.classList.add("page-loader-leaving");

    temporizadorSaida = setTimeout(() => {
      raiz.classList.remove(
        "page-loading",
        "page-loader-visible",
        "page-loader-leaving",
      );
      raiz.removeAttribute("aria-busy");
      elemento("#pageLoader")?.setAttribute("aria-hidden", "true");
      temporizadorSaida = null;
    }, 240);
  }

  function cancelarSaidaPendente() {
    if (temporizadorSaida === null) return;
    clearTimeout(temporizadorSaida);
    temporizadorSaida = null;
  }

  function agendarLimiteDeSeguranca() {
    if (temporizadorLimite !== null) clearTimeout(temporizadorLimite);
    const cicloAtual = cicloExibicao;

    temporizadorLimite = setTimeout(() => {
      if (cicloAtual !== cicloExibicao || finalizado) return;
      tarefas.clear();
      paginaCarregada = true;
      atualizarStatus("Finalizando carregamento...");
      tentarFinalizar();
    }, tempoMaximo);
  }

  function tentarFinalizar() {
    if (!paginaCarregada || tarefas.size > 0 || finalizado) return;

    atualizarStatus("Conteúdo pronto.");

    if (exibidoEm === null) {
      remover();
      return;
    }

    const restante = Math.max(
      0,
      tempoMinimoVisivel - (performance.now() - exibidoEm),
    );
    cancelarSaidaPendente();
    temporizadorSaida = setTimeout(() => {
      temporizadorSaida = null;
      remover();
    }, restante);
  }

  function hold(identificador = "tarefa") {
    const token = Symbol(identificador);
    tarefas.add(token);

    return () => {
      tarefas.delete(token);
      tentarFinalizar();
    };
  }

  function exibir(mensagem, { aguardarNavegacao = false } = {}) {
    cancelarSaidaPendente();
    cicloExibicao += 1;
    finalizado = false;
    paginaCarregada = aguardarNavegacao
      ? false
      : document.readyState === "complete";
    exibidoEm = performance.now();
    raiz.classList.remove("page-loader-leaving");
    raiz.classList.add("page-loading", "page-loader-visible");
    raiz.setAttribute("aria-busy", "true");
    elemento("#pageLoader")?.removeAttribute("aria-hidden");
    atualizarStatus(mensagem);
    medirNavegacao();
    medirRede();
    agendarLimiteDeSeguranca();
  }

  /**
   * Exibe o carregamento para uma operação assíncrona e devolve a função
   * idempotente que deve encerrá-lo, preferencialmente dentro de `finally`.
   */
  function iniciarCarregamentoPagina(
    mensagem = "Carregando o restante do conteúdo...",
  ) {
    exibir(mensagem);
    const liberar = hold("carregamento-manual");
    let encerrado = false;

    return () => {
      if (encerrado) return;
      encerrado = true;
      liberar();
    };
  }

  function exibirParaNavegacao(mensagem) {
    exibir(mensagem, { aguardarNavegacao: true });
  }

  function testarCarregamentoPagina(
    mensagem = "Carregando o restante do conteúdo...",
    duracao = 4000,
  ) {
    const encerrar = iniciarCarregamentoPagina(mensagem);
    const tempo = Number.isFinite(Number(duracao))
      ? Math.max(tempoMinimoVisivel, Number(duracao))
      : 4000;
    setTimeout(encerrar, tempo);
  }

  setTimeout(() => {
    if (finalizado) return;
    exibidoEm = performance.now();
    raiz.classList.add("page-loader-visible");
    medirNavegacao();
    medirRede();
  }, atrasoParaExibir);

  window.addEventListener("load", () => {
    paginaCarregada = true;
    medirNavegacao();
    tentarFinalizar();
  }, { once: true });

  window.addEventListener("pageshow", (evento) => {
    if (evento.persisted) {
      paginaCarregada = true;
      tarefas.clear();
      remover();
    }
  });

  document.addEventListener("click", (evento) => {
    const link = evento.target.closest?.("a[href]");
    if (!link || evento.defaultPrevented || evento.button !== 0) return;
    if (evento.metaKey || evento.ctrlKey || evento.shiftKey || evento.altKey) return;
    if (link.target === "_blank" || link.hasAttribute("download")) return;

    const destino = new URL(link.href, window.location.href);
    if (destino.origin !== window.location.origin) return;
    if (
      destino.pathname === window.location.pathname
      && destino.search === window.location.search
      && destino.hash
    ) return;

    exibirParaNavegacao("Abrindo página...");
  });

  document.addEventListener("submit", (evento) => {
    if (!evento.defaultPrevented) {
      exibirParaNavegacao("Enviando informações...");
    }
  });

  agendarLimiteDeSeguranca();

export {
  atualizarStatus as atualizarStatusCarregamento,
  hold as manterCarregamentoPagina,
  iniciarCarregamentoPagina,
  testarCarregamentoPagina,
};
