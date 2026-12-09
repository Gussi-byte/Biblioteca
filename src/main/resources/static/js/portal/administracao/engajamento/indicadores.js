/** Cálculos do painel; nenhuma função conhece DOM, sessão, banco ou rede. */
import { semanaCivil } from "./periodos.js";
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

/** Semana civil da referência: datas contínuas e picos associados à data real. */
export function linhasCalor(amostra) {
  const { inicio } = semanaCivil(amostra.referencia);
  const dias = ['Dom', 'Seg', 'Ter', 'Qua', 'Qui', 'Sex', 'Sáb'];
  const formatar = new Intl.DateTimeFormat('pt-BR', { day: '2-digit', month: '2-digit', timeZone: 'UTC' });
  const picos = new Map((amostra.picosSimultaneos ?? []).map(({ data, valores }) => [data, valores]));
  return Array.from({ length: 7 }, (_, ordem) => {
    const instante = new Date(inicio + 'T12:00:00Z');
    instante.setUTCDate(instante.getUTCDate() + ordem);
    const data = instante.toISOString().slice(0, 10);
    const futuro = data > amostra.referencia;
    const valores = futuro ? null : picos.get(data);
    return { dia: dias[ordem] + ' · ' + formatar.format(instante),
      valores: valores ? [...valores] : Array(6).fill(null), futuro };
  });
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

/** A base são contas com visitas medidas no período, independentemente da data de cadastro. */
export function rotulosRetorno(retornos, contas) {
  const verbo = retornos === 1 ? "retornou" : "retornaram";
  return {
    completo: contas === 0 ? "Nenhuma conta com acesso medido nos últimos 7 dias." : retornos + " de " + contas + " contas com acesso no período " + verbo + " ao sistema nos últimos 7 dias.",
    curto: contas === 0 ? "Sem contas medidas em 7 dias." : retornos + " de " + contas + " contas " + verbo + " em 7 dias.",
    criterio: "Inclui contas novas e antigas com visitas autenticadas medidas. Uma nova visita começa após 30 minutos sem atividade ou ao iniciar outra sessão, com duração máxima de 24 horas por visita; recarregar a página não conta como retorno.",
  };
}
