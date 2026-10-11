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

function canvasParaBlob(canvas, mensagemErro = "Falha ao gerar o recorte") {
  return new Promise((resolve, reject) => {
    canvas.toBlob(
      (blob) => blob ? resolve(blob) : reject(new Error(mensagemErro)),
      "image/png",
    );
  });
}

export {
  calcularTamanhoPrevia,
  calcularTamanhoSaida,
  canvasParaBlob,
  criarCanvasNoFormato,
};
