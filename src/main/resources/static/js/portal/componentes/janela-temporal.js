/** Janela limitada ao período disponível; não consulta dados nem conhece o painel consumidor. */
export function janelaTemporal(de, ate, larguraMaxima, fim = ate) {
  const inicioPeriodo = new Date(de).getTime();
  const fimPeriodo = new Date(ate).getTime();
  const fimDesejado = new Date(fim).getTime();
  if (![inicioPeriodo, fimPeriodo, fimDesejado, larguraMaxima].every(Number.isFinite)
      || inicioPeriodo > fimPeriodo || larguraMaxima <= 0) throw new Error('Informe um período válido para o gráfico.');
  const largura = Math.min(larguraMaxima, fimPeriodo - inicioPeriodo);
  const termino = Math.max(inicioPeriodo + largura, Math.min(fimPeriodo, fimDesejado));
  return { de: termino - largura, ate: termino, inicioPeriodo, fimPeriodo };
}

export function deslocarJanelaTemporal(janela, direcao) {
  const passo = Math.max(1, janela.ate - janela.de);
  return janelaTemporal(janela.inicioPeriodo, janela.fimPeriodo, passo, janela.ate + Math.sign(direcao) * passo);
}
