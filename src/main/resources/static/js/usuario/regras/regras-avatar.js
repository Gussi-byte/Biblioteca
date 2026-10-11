const DIMENSAO_MAXIMA_IMAGEM = 6000;
const PIXELS_MAXIMOS_IMAGEM = 25_000_000;

function dimensoesImagemPermitidas(largura, altura) {
  return (
    Number.isFinite(largura) &&
    Number.isFinite(altura) &&
    largura > 0 &&
    altura > 0 &&
    largura <= DIMENSAO_MAXIMA_IMAGEM &&
    altura <= DIMENSAO_MAXIMA_IMAGEM &&
    largura * altura <= PIXELS_MAXIMOS_IMAGEM
  );
}

function limitarSelecaoAoRetangulo(selecao, limites) {
  const larguraDisponivel = Math.max(0, limites.right - limites.left);
  const alturaDisponivel = Math.max(0, limites.bottom - limites.top);
  const tamanho = Math.min(
    Math.max(0, selecao.width),
    Math.max(0, selecao.height),
    larguraDisponivel,
    alturaDisponivel,
  );
  const maxX = limites.right - tamanho;
  const maxY = limites.bottom - tamanho;

  return {
    x: Math.min(Math.max(selecao.x, limites.left), maxX),
    y: Math.min(Math.max(selecao.y, limites.top), maxY),
    width: tamanho,
    height: tamanho,
  };
}

export {
  DIMENSAO_MAXIMA_IMAGEM,
  PIXELS_MAXIMOS_IMAGEM,
  dimensoesImagemPermitidas,
  limitarSelecaoAoRetangulo,
};
