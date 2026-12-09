const DURACAO = 380;

/** Mantém o details nativo e anima sua altura para a prévia acompanhar a expansão. */
export function iniciarSecoesExpansiveis(raiz) {
  const preferencia = window.matchMedia("(prefers-reduced-motion: reduce)");
  const controles = new Map([...raiz.querySelectorAll("[data-create-disclosure]")]
    .map(secao => [secao, criarControle(secao, preferencia)]));
  preferencia.addEventListener("change", () => {
    if (preferencia.matches) controles.forEach(controle => controle.concluir());
  });
  return { abrir: secao => controles.get(secao)?.definir(true) ?? Promise.resolve(false) };
}

function criarControle(secao, preferencia) {
  const resumo = secao.querySelector(":scope > summary");
  const conteudo = secao.querySelector("[data-disclosure-content]");
  let movimento = null;
  let destino = secao.open;
  let alturaAlvo = 0;
  let resolver = null;
  let promessa = null;
  conteudo.inert = !destino;

  function concluir() {
    const anterior = movimento;
    movimento = null;
    secao.open = destino;
    anterior?.cancel();
    secao.style.removeProperty("overflow");
    conteudo.inert = !destino;
    resolver?.(true);
    resolver = promessa = null;
  }

  function desenhar(duracao) {
    const inicio = secao.getBoundingClientRect().height;
    movimento?.cancel();
    secao.open = true;
    conteudo.inert = !destino;
    const estilo = getComputedStyle(secao);
    alturaAlvo = resumo.getBoundingClientRect().height + parseFloat(estilo.borderTopWidth)
      + parseFloat(estilo.borderBottomWidth) + (destino ? conteudo.getBoundingClientRect().height : 0);
    secao.style.overflow = "hidden";
    const atual = secao.animate([{ height: inicio + "px" }, { height: alturaAlvo + "px" }],
      { duration: duracao, easing: "cubic-bezier(.2,.7,.2,1)" });
    movimento = atual;
    atual.onfinish = () => { if (movimento === atual) concluir(); };
  }

  function definir(aberto) {
    if (movimento && destino === aberto) return promessa;
    if (!movimento && secao.open === aberto) {
      destino = aberto;
      conteudo.inert = !aberto;
      return Promise.resolve(true);
    }
    resolver?.(false);
    destino = aberto;
    if (preferencia.matches || typeof secao.animate !== "function") {
      concluir();
      return Promise.resolve(true);
    }
    promessa = new Promise(resolve => { resolver = resolve; });
    desenhar(DURACAO);
    return promessa;
  }

  resumo.addEventListener("click", evento => {
    if (evento.defaultPrevented) return;
    evento.preventDefault();
    definir(!destino);
  });
  secao.addEventListener("toggle", () => {
    if (!movimento) { destino = secao.open; conteudo.inert = !destino; }
  });
  // Redimensionamento ou mensagem de validação não devem causar um salto ao final.
  const observador = typeof ResizeObserver === "function" ? new ResizeObserver(() => {
    if (!movimento) return;
    const estilo = getComputedStyle(secao);
    const altura = resumo.getBoundingClientRect().height + parseFloat(estilo.borderTopWidth)
      + parseFloat(estilo.borderBottomWidth) + (destino ? conteudo.getBoundingClientRect().height : 0);
    if (Math.abs(altura - alturaAlvo) > .5) {
      desenhar(Math.max(120, DURACAO - Number(movimento.currentTime || 0)));
    }
  }) : null;
  observador?.observe(conteudo);
  observador?.observe(resumo);
  window.addEventListener("pagehide", evento => {
    resolver?.(false);
    resolver = promessa = null;
    concluir();
    if (!evento.persisted) observador?.disconnect();
  });
  return { definir, concluir };
}
