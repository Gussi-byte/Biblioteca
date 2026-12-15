const INTERVALO_SLIDE_MS = 9000;
const DURACAO_TRANSICAO_MS = 900;

export function proximoIndiceSlide(indiceAtual, quantidade) {
  if (!Number.isInteger(quantidade) || quantidade <= 0) {
    return 0;
  }

  const indiceSeguro = Number.isInteger(indiceAtual) ? indiceAtual : 0;
  return (indiceSeguro + 1) % quantidade;
}

export function indiceSlideAnterior(indiceAtual, quantidade) {
  if (!Number.isInteger(quantidade) || quantidade <= 0) {
    return 0;
  }

  const indiceSeguro = Number.isInteger(indiceAtual) ? indiceAtual : 0;
  return (indiceSeguro - 1 + quantidade) % quantidade;
}

export function rotuloControleCarrossel(pausado) {
  return pausado ? "Reproduzir animação" : "Pausar animação";
}

export function configurarCarrosselHero(raiz, ambiente = globalThis) {
  const slides = [...(raiz?.querySelectorAll("[data-hero-slide]") ?? [])];

  if (slides.length < 2) {
    return () => {};
  }

  const botaoAnterior = raiz.querySelector("[data-hero-previous]");
  const botaoProximo = raiz.querySelector("[data-hero-next]");
  const botaoAlternar = raiz.querySelector("[data-hero-toggle]");
  const iconeAlternar = raiz.querySelector("[data-hero-toggle-icon]");
  const rotuloAlternar = raiz.querySelector("[data-hero-toggle-label]");
  const posicao = raiz.querySelector("[data-hero-position]");
  const kicker = raiz.querySelector("[data-hero-kicker]");
  const titulo = raiz.querySelector("[data-hero-title]");
  const descricao = raiz.querySelector("[data-hero-description]");
  const regiaoAoVivo = raiz.querySelector("[data-hero-live]");
  const reduzirMovimento = ambiente.matchMedia?.(
    "(prefers-reduced-motion: reduce)",
  )?.matches ?? false;

  let indiceAtual = Math.max(
    0,
    slides.findIndex((slide) => slide.classList.contains("is-active")),
  );
  let pausadoPeloUsuario = reduzirMovimento;
  let cursorSobre = false;
  let focoDentro = false;
  let temporizador;
  let limpezaTransicao;

  const atualizarControle = () => {
    const rotulo = rotuloControleCarrossel(pausadoPeloUsuario);
    botaoAlternar?.setAttribute("aria-pressed", String(pausadoPeloUsuario));
    botaoAlternar?.setAttribute("aria-label", rotulo);

    if (rotuloAlternar) {
      rotuloAlternar.textContent = rotulo;
    }
    iconeAlternar?.classList.toggle("fa-play", pausadoPeloUsuario);
    iconeAlternar?.classList.toggle("fa-pause", !pausadoPeloUsuario);
  };

  const atualizarConteudo = (slide, anunciar) => {
    const kickerAtual = slide.dataset.kicker ?? "";
    const tituloAtual = slide.dataset.title ?? "";
    const descricaoAtual = slide.dataset.description ?? "";

    if (kicker) kicker.textContent = kickerAtual;
    if (titulo) titulo.textContent = tituloAtual;
    if (descricao) descricao.textContent = descricaoAtual;
    if (posicao) {
      posicao.textContent = `${String(indiceAtual + 1).padStart(2, "0")} / ${String(slides.length).padStart(2, "0")}`;
    }
    if (anunciar && regiaoAoVivo) {
      regiaoAoVivo.textContent = tituloAtual;
    }
  };

  const limparTransicao = () => {
    ambiente.clearTimeout(limpezaTransicao);
    limpezaTransicao = undefined;
    slides.forEach((slide) => slide.classList.remove("is-leaving"));
  };

  const ativar = (indice, anunciar = false) => {
    const indiceNormalizado = ((indice % slides.length) + slides.length) % slides.length;
    const atual = slides[indiceAtual];
    const proximo = slides[indiceNormalizado];

    if (indiceNormalizado !== indiceAtual) {
      limparTransicao();
      atual.classList.remove("is-active");
      atual.classList.add("is-leaving");
      proximo.classList.add("is-active");
      indiceAtual = indiceNormalizado;

      limpezaTransicao = ambiente.setTimeout(limparTransicao, DURACAO_TRANSICAO_MS);
    }

    slides.forEach((slide, indiceSlide) => {
      slide.setAttribute("aria-hidden", String(indiceSlide !== indiceAtual));
    });
    atualizarConteudo(proximo, anunciar);
  };

  const pausarTemporizador = () => {
    if (temporizador !== undefined) {
      ambiente.clearInterval(temporizador);
      temporizador = undefined;
    }
  };

  const sincronizarTemporizador = () => {
    pausarTemporizador();
    const paginaOculta = ambiente.document?.hidden ?? false;

    if (!pausadoPeloUsuario && !cursorSobre && !focoDentro && !paginaOculta) {
      temporizador = ambiente.setInterval(() => {
        ativar(proximoIndiceSlide(indiceAtual, slides.length));
      }, INTERVALO_SLIDE_MS);
    }
  };

  const mostrarAnterior = () => {
    ativar(indiceSlideAnterior(indiceAtual, slides.length), true);
    sincronizarTemporizador();
  };

  const mostrarProximo = () => {
    ativar(proximoIndiceSlide(indiceAtual, slides.length), true);
    sincronizarTemporizador();
  };

  const alternarReproducao = () => {
    pausadoPeloUsuario = !pausadoPeloUsuario;
    atualizarControle();
    sincronizarTemporizador();
  };

  const entrarComPonteiro = () => {
    cursorSobre = true;
    sincronizarTemporizador();
  };

  const sairComPonteiro = () => {
    cursorSobre = false;
    sincronizarTemporizador();
  };

  const receberFoco = () => {
    focoDentro = true;
    sincronizarTemporizador();
  };

  const perderFoco = (evento) => {
    focoDentro = raiz.contains(evento.relatedTarget);
    sincronizarTemporizador();
  };

  const observarVisibilidade = () => sincronizarTemporizador();

  botaoAnterior?.addEventListener("click", mostrarAnterior);
  botaoProximo?.addEventListener("click", mostrarProximo);
  botaoAlternar?.addEventListener("click", alternarReproducao);
  raiz.addEventListener("mouseenter", entrarComPonteiro);
  raiz.addEventListener("mouseleave", sairComPonteiro);
  raiz.addEventListener("focusin", receberFoco);
  raiz.addEventListener("focusout", perderFoco);
  ambiente.document?.addEventListener("visibilitychange", observarVisibilidade);

  ativar(indiceAtual);
  atualizarControle();
  sincronizarTemporizador();

  return () => {
    pausarTemporizador();
    limparTransicao();
    botaoAnterior?.removeEventListener("click", mostrarAnterior);
    botaoProximo?.removeEventListener("click", mostrarProximo);
    botaoAlternar?.removeEventListener("click", alternarReproducao);
    raiz.removeEventListener("mouseenter", entrarComPonteiro);
    raiz.removeEventListener("mouseleave", sairComPonteiro);
    raiz.removeEventListener("focusin", receberFoco);
    raiz.removeEventListener("focusout", perderFoco);
    ambiente.document?.removeEventListener("visibilitychange", observarVisibilidade);
  };
}
