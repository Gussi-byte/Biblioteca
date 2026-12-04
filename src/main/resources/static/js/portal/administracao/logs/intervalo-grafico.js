import { janelaTemporal, deslocarJanelaTemporal } from '../../componentes/janela-temporal.js';
const HORA = 60 * 60 * 1000;
const ESCALA_MINIMA = 20;

// Mantém o contrato de Logs: janelas de até uma hora, com os mesmos limites.
export function janelaGrafico(de, ate, fim = ate) {
  return janelaTemporal(de, ate, HORA, fim);
}
export { deslocarJanelaTemporal as deslocarJanela };
export function escalaGrafico(serie) {
  const maior = Math.max(ESCALA_MINIMA, ...serie.map(ponto => Number(ponto.requisicoes) || 0));
  const passo = Math.max(1, Math.ceil(maior / 4));
  return { maximo: passo * 4, marcas: Array.from({ length: 5 }, (_, indice) => indice * passo) };
}
