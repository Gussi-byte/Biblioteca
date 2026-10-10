const FORMATOS_RECORTE = Object.freeze({
  free: Object.freeze({
    ratio: Number.NaN,
    label: "Proporção livre",
    shape: "free",
  }),
  horizontal: Object.freeze({
    ratio: 3,
    label: "Cabeçalho e rodapé",
    shape: "horizontal",
  }),
  square: Object.freeze({
    ratio: 1,
    label: "Menu e ícones",
    shape: "square",
  }),
  circle: Object.freeze({
    ratio: 1,
    label: "Avatares e selos",
    shape: "circle",
  }),
});

const SELETOR_FOCAVEL = [
  "button:not([disabled])",
  "input:not([disabled])",
  "textarea:not([disabled])",
  "select:not([disabled])",
  "[href]",
  "[tabindex]:not([tabindex='-1'])",
].join(",");

function calcularTamanhoPrevia(selecao, formato) {
  const proporcao = Math.max(0.05, selecao.width / selecao.height);
  const quadrado = formato === "square" || formato === "circle";
  const larguraMaxima = quadrado ? 72 : 176;
  const alturaMaxima = quadrado ? 72 : 54;
  const largura = Math.min(larguraMaxima, alturaMaxima * proporcao);

  return {
    width: Math.max(1, Math.round(largura)),
    height: Math.max(1, Math.round(largura / proporcao)),
  };
}

function calcularTamanhoSaida(selecao, formato, dimensoesOriginais) {
  const proporcao = Math.max(0.05, selecao.width / selecao.height);
  const larguraOriginal = Math.max(dimensoesOriginais.width || 0, 1);
  const alturaOriginal = Math.max(dimensoesOriginais.height || 0, 1);
  const limite = formato === "square" || formato === "circle" ? 900 : 1200;

  if (proporcao >= 1) {
    const largura = Math.min(
      limite,
      larguraOriginal,
      alturaOriginal * proporcao,
    );
    return {
      width: Math.max(1, Math.round(largura)),
      height: Math.max(1, Math.round(largura / proporcao)),
    };
  }

  const altura = Math.min(limite, alturaOriginal, larguraOriginal / proporcao);
  return {
    width: Math.max(1, Math.round(altura * proporcao)),
    height: Math.max(1, Math.round(altura)),
  };
}

function criarCanvasNoFormato(canvasOrigem, formato) {
  if (formato !== "circle") return canvasOrigem;

  const canvasCircular = document.createElement("canvas");
  canvasCircular.width = canvasOrigem.width;
  canvasCircular.height = canvasOrigem.height;
  const contexto = canvasCircular.getContext("2d");
  if (!contexto) return canvasOrigem;

  const raio = Math.min(canvasCircular.width, canvasCircular.height) / 2;
  contexto.beginPath();
  contexto.arc(
    canvasCircular.width / 2,
    canvasCircular.height / 2,
    raio,
    0,
    Math.PI * 2,
  );
  contexto.clip();
  contexto.drawImage(canvasOrigem, 0, 0);
  return canvasCircular;
}

function canvasParaBlob(canvas) {
  return new Promise((resolve, reject) => {
    canvas.toBlob(
      (blob) =>
        blob ? resolve(blob) : reject(new Error("Falha ao gerar o recorte")),
      "image/png",
    );
  });
}

function criarEditorRecorte({ modalPai, aoConcluir, aoIndisponivel }) {
  const modal = document.getElementById("modalRecorteMarca");
  const dialogo = modal?.querySelector(".image-crop-modal");
  const area = document.getElementById("areaRecorteMarca");
  const imagemOrigem = document.getElementById("imagemOriginalRecorteMarca");
  const previa = document.getElementById("previewRecorteMarca");
  const descricaoFormato = document.getElementById("descricaoFormatoRecorte");
  const status = document.getElementById("statusRecorteMarca");
  const botaoAplicar = document.getElementById("aplicarRecorteMarca");
  const botoesFechar = [
    document.getElementById("fecharRecorteMarca"),
    document.getElementById("cancelarRecorteMarca"),
  ].filter(Boolean);
  const opcoesFormato = Array.from(
    modal?.querySelectorAll("input[name='formatoRecorteMarca']") || [],
  );
  const botoesFerramenta = Array.from(
    modal?.querySelectorAll("[data-crop-action]") || [],
  );

  let recortador = null;
  let contextoAtual = null;
  let focoAnterior = null;
  let revisaoFormato = 0;
  let revisaoPrevia = 0;
  let quadroPrevia = null;

  const formatoSelecionado = () =>
    opcoesFormato.find((opcao) => opcao.checked)?.value || "horizontal";

  const definirStatus = (mensagem = "", erro = false) => {
    if (!status) return;
    status.textContent = mensagem;
    status.classList.toggle("has-error", erro);
  };

  const destruirRecortador = () => {
    revisaoFormato += 1;
    revisaoPrevia += 1;
    if (quadroPrevia !== null) {
      window.cancelAnimationFrame(quadroPrevia);
      quadroPrevia = null;
    }
    recortador?.destroy();
    recortador = null;
    previa?.replaceChildren();
  };

  const renderizarPrevia = async (revisao) => {
    const recortadorAtivo = recortador;
    if (!previa || !recortadorAtivo) return;

    const selecao = recortadorAtivo.getCropperSelection();
    if (!selecao || selecao.width <= 0 || selecao.height <= 0) return;

    const formato = formatoSelecionado();
    try {
      const canvasOrigem = await selecao.$toCanvas(
        calcularTamanhoPrevia(selecao, formato),
      );
      if (revisao !== revisaoPrevia || recortador !== recortadorAtivo) return;

      const canvasPrevia = criarCanvasNoFormato(canvasOrigem, formato);
      canvasPrevia.setAttribute("aria-hidden", "true");
      previa.replaceChildren(canvasPrevia);
    } catch {
      if (revisao === revisaoPrevia) previa.replaceChildren();
    }
  };

  const agendarPrevia = () => {
    if (!previa || !recortador) return;
    revisaoPrevia += 1;
    const revisao = revisaoPrevia;
    if (quadroPrevia !== null) window.cancelAnimationFrame(quadroPrevia);
    quadroPrevia = window.requestAnimationFrame(() => {
      quadroPrevia = null;
      void renderizarPrevia(revisao);
    });
  };

  const aplicarFormato = async () => {
    const recortadorAtivo = recortador;
    const selecao = recortadorAtivo?.getCropperSelection();
    if (!selecao) return;

    revisaoFormato += 1;
    const revisao = revisaoFormato;
    const chaveFormato = formatoSelecionado();
    const formato = FORMATOS_RECORTE[chaveFormato] || FORMATOS_RECORTE.horizontal;
    selecao.aspectRatio = formato.ratio;
    selecao.dataset.shape = formato.shape;
    if (previa) previa.dataset.shape = formato.shape;
    if (descricaoFormato) descricaoFormato.textContent = formato.label;

    await selecao.$nextTick();
    if (revisao !== revisaoFormato || recortador !== recortadorAtivo) return;

    const canvas = recortadorAtivo.getCropperCanvas();
    const larguraCanvas = canvas?.clientWidth || 0;
    const alturaCanvas = canvas?.clientHeight || 0;
    if (larguraCanvas <= 0 || alturaCanvas <= 0) return;

    const proporcaoOrigem =
      (contextoAtual?.sourceWidth || 1) / (contextoAtual?.sourceHeight || 1);
    const proporcaoLayout = Number.isFinite(formato.ratio)
      ? formato.ratio
      : Math.max(0.05, proporcaoOrigem);
    const larguraMaxima = larguraCanvas * 0.74;
    const alturaMaxima = alturaCanvas * 0.74;
    let largura = larguraMaxima;
    let altura = largura / proporcaoLayout;
    if (altura > alturaMaxima) {
      altura = alturaMaxima;
      largura = altura * proporcaoLayout;
    }

    selecao.$change(
      (larguraCanvas - largura) / 2,
      (alturaCanvas - altura) / 2,
      largura,
      altura,
      formato.ratio,
      true,
    );

    if (chaveFormato === "free") {
      definirStatus("Livre — arraste qualquer borda ou canto");
    } else if (chaveFormato === "circle") {
      definirStatus("Circular — a área externa ficará transparente");
    } else {
      definirStatus("Arraste, redimensione ou use as setas para ajustar");
    }
    agendarPrevia();
  };

  const reiniciar = () => {
    const imagem = recortador?.getCropperImage();
    if (!imagem) return;

    imagem
      .$ready(() => {
        imagem.$resetTransform();
        imagem.$center("contain");
        window.requestAnimationFrame(aplicarFormato);
        definirStatus("Imagem centralizada");
      })
      .catch(() => {
        definirStatus("Não foi possível centralizar a imagem", true);
      });
  };

  const inicializar = () => {
    if (
      !contextoAtual
      || contextoAtual.initialized
      || !imagemOrigem
      || !area
    ) {
      return;
    }

    const ConstrutorCropper = window.Cropper?.default;
    if (typeof ConstrutorCropper !== "function") {
      definirStatus("Editor de recorte indisponível", true);
      return;
    }

    contextoAtual.initialized = true;
    destruirRecortador();
    recortador = new ConstrutorCropper(imagemOrigem, { container: area });
    const selecao = recortador.getCropperSelection();
    if (selecao) {
      selecao.id = "selecaoRecorteMarca";
      selecao.keyboard = true;
      selecao.zoomable = true;
      const guiaCircular = document.createElement("span");
      guiaCircular.className = "crop-circle-guide";
      guiaCircular.setAttribute("aria-hidden", "true");
      selecao.append(guiaCircular);
      selecao.addEventListener("change", agendarPrevia);
    }
    recortador.getCropperImage()?.addEventListener("transform", agendarPrevia);
    window.requestAnimationFrame(() => void aplicarFormato());
  };

  const fechar = ({ descartarPendente = true } = {}) => {
    const contexto = contextoAtual;
    destruirRecortador();
    contextoAtual = null;
    if (descartarPendente && contexto?.isNew && contexto.originalObjectUrl) {
      URL.revokeObjectURL(contexto.originalObjectUrl);
    }
    if (imagemOrigem) {
      imagemOrigem.onload = null;
      imagemOrigem.onerror = null;
      imagemOrigem.removeAttribute("src");
      imagemOrigem.alt = "";
    }
    modal?.classList.remove("is-open");
    modal?.setAttribute("aria-hidden", "true");
    if (modalPai) modalPai.inert = false;
    document.body.classList.remove("image-crop-modal-open");
    focoAnterior?.focus();
  };

  const abrir = (contexto) => {
    if (!modal || !imagemOrigem || !window.Cropper?.default) {
      if (contexto.isNew && contexto.originalObjectUrl) {
        URL.revokeObjectURL(contexto.originalObjectUrl);
      }
      aoIndisponivel?.("Editor de recorte indisponível");
      return false;
    }

    focoAnterior = document.activeElement;
    contextoAtual = { ...contexto, initialized: false };
    const formatoInicial = contexto.asset?.cropShape || "horizontal";
    opcoesFormato.forEach((opcao) => {
      opcao.checked = opcao.value === formatoInicial;
    });
    if (!opcoesFormato.some((opcao) => opcao.checked)) {
      const horizontal = opcoesFormato.find(
        (opcao) => opcao.value === "horizontal",
      );
      if (horizontal) horizontal.checked = true;
    }

    definirStatus("Arraste, redimensione ou use as setas para ajustar");
    modal.classList.add("is-open");
    modal.setAttribute("aria-hidden", "false");
    if (modalPai) modalPai.inert = true;
    document.body.classList.add("image-crop-modal-open");

    imagemOrigem.onload = inicializar;
    imagemOrigem.onerror = () => {
      definirStatus("Não foi possível carregar a imagem", true);
      if (botaoAplicar) botaoAplicar.disabled = true;
    };
    imagemOrigem.src = contexto.source;
    imagemOrigem.alt = `Imagem original de ${contexto.name}`;
    if (imagemOrigem.complete && imagemOrigem.naturalWidth > 0) {
      window.requestAnimationFrame(inicializar);
    }
    if (botaoAplicar) botaoAplicar.disabled = false;
    window.requestAnimationFrame(() => dialogo?.focus());
    return true;
  };

  const aplicar = async () => {
    const selecao = recortador?.getCropperSelection();
    const contexto = contextoAtual;
    if (!selecao || !contexto || selecao.width <= 0 || selecao.height <= 0) {
      definirStatus("Selecione uma área válida", true);
      return;
    }

    const formato = formatoSelecionado();
    const tamanho = calcularTamanhoSaida(selecao, formato, {
      width: contexto.sourceWidth,
      height: contexto.sourceHeight,
    });
    if (botaoAplicar) botaoAplicar.disabled = true;
    definirStatus("Gerando recorte");

    let urlRecortada = null;
    try {
      const canvasOrigem = await selecao.$toCanvas(tamanho);
      const canvas = criarCanvasNoFormato(canvasOrigem, formato);
      const blob = await canvasParaBlob(canvas);
      urlRecortada = URL.createObjectURL(blob);
      await aoConcluir({
        contexto,
        urlRecortada,
        formato,
        largura: canvas.width,
        altura: canvas.height,
      });
      fechar({ descartarPendente: false });
    } catch (erro) {
      if (urlRecortada) URL.revokeObjectURL(urlRecortada);
      definirStatus(
        erro instanceof Error ? erro.message : "Não foi possível gerar o recorte",
        true,
      );
    } finally {
      if (botaoAplicar) botaoAplicar.disabled = false;
    }
  };

  botoesFechar.forEach((botao) =>
    botao.addEventListener("click", () => fechar()),
  );
  modal?.addEventListener("click", (evento) => {
    if (evento.target === modal) fechar();
  });
  opcoesFormato.forEach((opcao) =>
    opcao.addEventListener("change", aplicarFormato),
  );
  botoesFerramenta.forEach((botao) => {
    botao.addEventListener("click", () => {
      const acao = botao.dataset.cropAction;
      const imagem = recortador?.getCropperImage();
      const selecao = recortador?.getCropperSelection();
      if (!imagem || !selecao) return;
      if (acao === "zoom-in") imagem.$zoom(0.1);
      if (acao === "zoom-out") imagem.$zoom(-0.1);
      if (acao === "reset") reiniciar();
    });
  });
  botaoAplicar?.addEventListener("click", aplicar);

  modal?.addEventListener("keydown", (evento) => {
    if (evento.key === "Escape") {
      evento.preventDefault();
      fechar();
      return;
    }
    if (evento.key !== "Tab") return;

    const focaveis = Array.from(modal.querySelectorAll(SELETOR_FOCAVEL)).filter(
      (elemento) => elemento.offsetParent !== null,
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

  return { abrir, fechar };
}

export {
  calcularTamanhoPrevia,
  calcularTamanhoSaida,
  criarEditorRecorte,
};
