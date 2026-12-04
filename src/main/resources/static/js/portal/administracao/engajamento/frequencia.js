/** Prepara duração média por sessão, agrupada pelo dia ou pela hora de início. */
const dataCurta = new Intl.DateTimeFormat('pt-BR', { day: '2-digit', month: '2-digit', timeZone: 'UTC' });
const dataCompleta = new Intl.DateTimeFormat('pt-BR', { day: '2-digit', month: '2-digit', year: 'numeric', timeZone: 'UTC' });
const numero = new Intl.NumberFormat('pt-BR', { maximumFractionDigits: 1 });

export function mediaMinutos(segundos, sessoes) {
  if (!Number.isFinite(segundos) || segundos < 0 || !Number.isInteger(sessoes) || sessoes <= 0) return null;
  return segundos / sessoes / 60;
}

export function formatarTempo(minutos) {
  return minutos == null ? 'Sem medições' : numero.format(minutos) + ' min';
}

/** Soma numeradores e bases; não calcula a média simples das médias dos dias. */
export function resumirTempoUso(amostra) {
  const registros = amostra.tempoUso?.intervalos?.map(({ instante, sessoes, segundos }) => [instante, sessoes, segundos]) ?? amostra.tempoUso?.dias ?? [];
  const validos = registros.filter(([, sessoes, segundos]) => mediaMinutos(segundos, sessoes) != null);
  const sessoes = validos.reduce((soma, [, total]) => soma + total, 0);
  const segundos = validos.reduce((soma, [, , total]) => soma + total, 0);
  return { sessoes, segundos, minutos: mediaMinutos(segundos, sessoes) };
}

export function pontosFrequencia(amostra, modo = 'dia') {
  if (modo === 'hora' && amostra.tempoUso?.intervalos) return amostra.tempoUso.intervalos.map(({ instante, sessoes, segundos }) => {
    const data = new Date(instante);
    const hora = String(data.getUTCHours()).padStart(2, '0');
    return { rotulo: hora + ':00', detalhe: dataCompleta.format(data) + ' · Horário: ' + hora + ':00–' + hora + ':59',
      minutos: mediaMinutos(segundos, sessoes), sessoes };
  });
  if (modo === 'hora') return (amostra.tempoUso?.horas ?? []).map(([sessoes, segundos], hora) => ({
    rotulo: String(hora).padStart(2, '0') + ':00',
    detalhe: (amostra.diaSelecionado ? dataCompleta.format(new Date(amostra.diaSelecionado + 'T12:00:00Z')) + ' · ' : '') + 'Horário: ' + String(hora).padStart(2, '0') + ':00–' + String(hora).padStart(2, '0') + ':59',
    minutos: mediaMinutos(segundos, sessoes), sessoes,
  }));
  return (amostra.tempoUso?.dias ?? []).map(([data, sessoes, segundos]) => {
    const instante = new Date(data + 'T12:00:00Z');
    return { rotulo: dataCurta.format(instante), detalhe: 'Data: ' + dataCompleta.format(instante), minutos: mediaMinutos(segundos, sessoes), sessoes };
  });
}

export function limiteFrequencia(pontos) {
  const maximo = Math.max(4, ...pontos.filter(p => p.minutos != null).map(p => p.minutos));
  if (maximo <= 4) return 4;
  const ordem = 10 ** Math.floor(Math.log10(maximo));
  const limite = [1, 2, 5, 10].map(passo => passo * ordem).find(valor => valor >= maximo);
  return Math.ceil(limite / 4) * 4;
}

/** Colunas independentes mantêm cada período, inclusive sem sessões, sem inventar uma média. */
export function colunasFrequencia(amostra, modo = 'dia') {
  const pontos = pontosFrequencia(amostra, modo);
  const maximo = limiteFrequencia(pontos);
  return { maximo, colunas: pontos.map(ponto => ({ ...ponto,
    estado: ponto.minutos == null ? (ponto.sessoes === 0 ? 'sem-sessoes' : 'sem-medicao') : ponto.minutos === 0 ? 'zero' : 'medido',
    altura: ponto.minutos == null ? 0 : ponto.minutos / maximo * 100,
  })) };
}
