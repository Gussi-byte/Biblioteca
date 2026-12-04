/** Cálculos da prévia; nenhuma função conhece DOM, sessão, banco ou rede. */
export function percentual(parte, total) {
  if (!Number.isFinite(parte) || !Number.isFinite(total) || total <= 0 || parte < 0 || parte > total) return null;
  return parte / total * 100;
}

export function resumir(amostra) {
  const fluxo = resumirFluxo(amostra.funil);
  return {
    visualizacoes: amostra.serie.reduce((soma, [, quantidade]) => soma + quantidade, 0),
    contas: amostra.contas,
    cadastrosSemana: amostra.cadastrosSemana,
    retornos: amostra.retornos,
    taxaRetorno: percentual(amostra.retornos, amostra.contas),
    entradas: amostra.entradas ?? fluxo.entradas,
    conversao: fluxo.taxa,
  };
}

/** Ordena domingo–sábado e conserva o pico observado; máximos não são somados. */
export function linhasCalor(amostra) {
  const dias = ['Dom', 'Seg', 'Ter', 'Qua', 'Qui', 'Sex', 'Sáb'];
  const formatar = new Intl.DateTimeFormat('pt-BR', { day: '2-digit', month: '2-digit', timeZone: 'UTC' });
  return (amostra.picosSimultaneos ?? []).map(({ data, valores }) => {
    const instante = new Date(data + 'T12:00:00Z');
    const ordem = instante.getUTCDay();
    return { ordem, dia: dias[ordem] + ' · ' + formatar.format(instante), valores: [...valores] };
  }).sort((a, b) => a.ordem - b.ordem).map(({ dia, valores }) => ({ dia, valores }));
}

/** Faixas visuais provisórias; não são metas validadas de desempenho ou usabilidade. */
export function resumirFluxo(etapas) {
  const base = etapas[0]?.quantidade ?? 0;
  const entradas = etapas[2]?.quantidade ?? 0;
  const reservas = etapas.at(-1)?.quantidade ?? 0;
  const taxa = percentual(reservas, base);
  const estado = taxa == null ? { chave: 'vazio', nome: 'Sem dados' }
    : taxa < 10 ? { chave: 'baixo', nome: 'Baixo' }
    : taxa < 25 ? { chave: 'razoavel', nome: 'Razoável' }
    : { chave: 'elevado', nome: 'Elevado' };
  return { base, entradas, reservas, taxa, estado };
}
