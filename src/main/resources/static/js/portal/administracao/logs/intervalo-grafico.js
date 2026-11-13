const HORA = 60 * 60 * 1000;
const ESCALA_MINIMA = 20;

// A navegação do gráfico permanece dentro das datas consultadas no painel.
export function janelaGrafico(de, ate, fim = ate) {
  const inicioPeriodo = new Date(de).getTime();
  const fimPeriodo = new Date(ate).getTime();
  const fimDesejado = new Date(fim).getTime();
  if (![inicioPeriodo, fimPeriodo, fimDesejado].every(Number.isFinite) || inicioPeriodo > fimPeriodo) {
    throw new Error('Informe um período válido para o gráfico.');
  }
  const largura = Math.min(HORA, fimPeriodo - inicioPeriodo);
  const termino = Math.max(inicioPeriodo + largura, Math.min(fimPeriodo, fimDesejado));
  return { de: termino - largura, ate: termino, inicioPeriodo, fimPeriodo };
}

export function deslocarJanela(janela, direcao) {
  const passo = Math.max(1, janela.ate - janela.de);
  return janelaGrafico(janela.inicioPeriodo, janela.fimPeriodo, janela.ate + Math.sign(direcao) * passo);
}

export function escalaGrafico(serie) {
  const maior = Math.max(ESCALA_MINIMA, ...serie.map(ponto => Number(ponto.requisicoes) || 0));
  const passo = Math.max(1, Math.ceil(maior / 4));
  return { maximo: passo * 4, marcas: Array.from({ length: 5 }, (_, indice) => indice * passo) };
}
