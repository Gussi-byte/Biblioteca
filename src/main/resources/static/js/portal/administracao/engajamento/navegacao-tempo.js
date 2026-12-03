/** Navega em faixas de seis horas, dentro da amostra, sem consultar os dados de Logs. */
import { janelaTemporal, deslocarJanelaTemporal } from '../../componentes/janela-temporal.js';
const HORA = 60 * 60 * 1000;
const DIA = 24 * HORA;
const INTERVALO = 6 * HORA;
const dataCompleta = new Intl.DateTimeFormat('pt-BR', { day: '2-digit', month: '2-digit', year: 'numeric', timeZone: 'UTC' });
const instante = data => Date.parse(data + 'T00:00:00Z');
const hora = valor => String(new Date(valor).getUTCHours()).padStart(2, '0') + ':00';

export function criarJanelaHoras(amostra, fim) {
  const datas = (amostra.tempoUso?.dias ?? []).map(([data]) => instante(data)).filter(Number.isFinite).sort((a, b) => a - b);
  if (!datas.length) return null;
  return janelaTemporal(datas[0], datas.at(-1) + DIA, INTERVALO, fim ?? datas.at(-1) + DIA);
}
export const moverIntervalo = (janela, direcao) => deslocarJanelaTemporal(janela, direcao);

/** Cada horário conserva sua data; lacunas permanecem sem medição, nunca viram sessões inventadas. */
export function amostraDoIntervalo(amostra, janela) {
  if (!janela) return { tempoUso: { intervalos: [] } };
  const porDia = new Map((amostra.tempoUso?.porDia ?? []).map(dia => [dia.data, dia.horas]));
  const intervalos = [];
  for (let inicio = janela.de; inicio < janela.ate; inicio += HORA) {
    const data = new Date(inicio);
    const [sessoes, segundos] = porDia.get(data.toISOString().slice(0, 10))?.[data.getUTCHours()] ?? [0, 0];
    intervalos.push({ instante: inicio, sessoes, segundos });
  }
  return { intervalo: { de: janela.de, ate: janela.ate }, tempoUso: { intervalos } };
}

export function rotuloJanela(amostra, modo, janela) {
  if (modo === 'hora' && janela) {
    const inicio = dataCompleta.format(janela.de);
    const fim = dataCompleta.format(janela.ate);
    const fimMeiaNoite = new Date(janela.ate).getUTCHours() === 0;
    if (inicio === fim || (fimMeiaNoite && janela.ate - janela.de <= DIA)) {
      return inicio + ' · ' + hora(janela.de) + '–' + (fimMeiaNoite ? '24:00' : hora(janela.ate));
    }
    return inicio + ' ' + hora(janela.de) + ' — ' + fim + ' ' + hora(janela.ate);
  }
  const dias = (amostra.tempoUso?.dias ?? []).map(([data]) => instante(data)).filter(Number.isFinite).sort((a, b) => a - b);
  return dias.length ? dataCompleta.format(dias[0]) + ' — ' + dataCompleta.format(dias.at(-1)) : 'Sem período disponível';
}
