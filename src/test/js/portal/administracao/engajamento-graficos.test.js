/** Confere a leitura dos gráficos, a mesma base temporal e as faixas provisórias do fluxo. */
import assert from 'node:assert/strict';
import test from 'node:test';
import { AMOSTRAS } from './fixtures/amostras.js';
import { pontosFrequencia, limiteFrequencia, mediaMinutos, resumirTempoUso, formatarTempo, colunasFrequencia } from '../../../../main/resources/static/js/portal/administracao/engajamento/frequencia.js';
import { resumirFluxo } from '../../../../main/resources/static/js/portal/administracao/engajamento/indicadores.js';
const amostra = AMOSTRAS.semana;

test('cada ponto diário informa duração média, data completa e base de sessões', () => {
  const pontos = pontosFrequencia(amostra, 'dia');
  assert.equal(pontos.length, 7);
  assert.deepEqual(pontos[0], { rotulo: '26/11', detalhe: 'Data: 26/11/2026', minutos: 5, sessoes: 24 });
  assert.equal(pontos.at(-1).rotulo, '02/12');
  assert.equal(pontos.at(-1).sessoes, 44);
});

test('dia e hora preservam a mesma base e o tempo total sem somar médias', () => {
  const diario = pontosFrequencia(amostra, 'dia');
  const horario = pontosFrequencia(amostra, 'hora');
  assert.equal(horario.length, 24);
  assert.equal(horario[8].detalhe, 'Horário: 08:00–08:59');
  assert.equal(horario[23].rotulo, '23:00');
  for (const pontos of [diario, horario]) {
    assert.equal(pontos.reduce((soma, ponto) => soma + ponto.sessoes, 0), 240);
    assert.ok(Math.abs(pontos.reduce((soma, ponto) => soma + ponto.minutos * ponto.sessoes * 60, 0) - 93180) < .00001);
  }
  assert.deepEqual(resumirTempoUso(amostra), { sessoes: 240, segundos: 93180, minutos: 93180 / 240 / 60 });
});

test('a escala em minutos comporta os valores medidos e ignora pontos sem base', () => {
  assert.equal(limiteFrequencia([{ minutos: 8 }]), 12);
  assert.equal(limiteFrequencia([]), 4);
  assert.equal(limiteFrequencia([{ minutos: null }]), 4);
  for (const minutos of [0, 1, 5, 10, 30, 60]) {
    const teto = limiteFrequencia([{ minutos }]);
    assert.ok(teto >= minutos); assert.equal(teto % 4, 0);
  }
});

test('a média geral pondera a quantidade de sessões de cada dia', () => {
  const resultado = resumirTempoUso({ tempoUso: { dias: [['2026-11-26', 1, 60], ['2026-11-27', 9, 5400]] } });
  assert.equal(resultado.minutos, 9.1);
  assert.notEqual(resultado.minutos, 5.5, 'Não usar média simples de dias com volumes distintos.');
});

test('ausência de sessões é diferente de duração realmente igual a zero', () => {
  assert.equal(mediaMinutos(0, 1), 0);
  for (const [segundos, sessoes] of [[0, 0], [60, -1], [-1, 2], [Infinity, 1], [60, 1.5]]) assert.equal(mediaMinutos(segundos, sessoes), null);
  assert.deepEqual(resumirTempoUso({}), { sessoes: 0, segundos: 0, minutos: null });
  assert.equal(pontosFrequencia({ tempoUso: { dias: [['2026-11-26', 0, 0]] } })[0].minutos, null);
  assert.equal(formatarTempo(null), 'Sem medições');
  assert.equal(formatarTempo(0), '0 min');
  assert.equal(formatarTempo(6.47), '6,5 min');
});

test('visualizações não alteram a duração média exibida no gráfico', () => {
  assert.deepEqual(pontosFrequencia({ ...amostra, serie: [['2026-11-26', 999999]] }), pontosFrequencia(amostra));
});
test('o fluxo começa no acesso à conta e conserva as etapas de autenticação até reserva', () => {
  assert.deepEqual(amostra.funil.map(e=>e.nome), ['Entrar na conta','Acessar a galeria','Entrar na biblioteca','Solicitar uma reserva']);
  assert.deepEqual(resumirFluxo(amostra.funil), { base:240, entradas:108, reservas:36, taxa:15, estado:{ chave:'razoavel', nome:'Razoável' } });
});

test('as faixas demonstrativas distinguem os limites de 10% e 25%, sem inventar taxa sem base', () => {
  const fluxo = (base, reservas) => [{quantidade:base},{quantidade:base},{quantidade:base},{quantidade:reservas}];
  for(const [reservas, estado] of [[0,'Baixo'],[9,'Baixo'],[10,'Razoável'],[24,'Razoável'],[25,'Elevado'],[100,'Elevado']]) assert.equal(resumirFluxo(fluxo(100,reservas)).estado.nome,estado);
  assert.equal(resumirFluxo(fluxo(0,0)).taxa,null);
  assert.equal(resumirFluxo(fluxo(0,0)).estado.nome,'Sem dados');
  assert.equal(resumirFluxo(fluxo(2,3)).estado.nome,'Sem dados');
});

test('colunas diárias conservam todos os dias e diferenciam ausência de um zero real', () => {
  const entrada = { tempoUso: { dias: [
    ['2026-11-26', 0, 0], ['2026-11-27', 2, 120], ['2026-11-28', 1, 0], ['2026-11-29', 1, null],
  ] } };
  const antes = structuredClone(entrada);
  const { colunas, maximo } = colunasFrequencia(entrada);
  assert.equal(colunas.length, 4);
  assert.deepEqual(colunas.map(c => c.estado), ['sem-sessoes','medido','zero','sem-medicao']);
  assert.equal(colunas[0].minutos, null);
  assert.equal(colunas[2].minutos, 0);
  assert.equal(colunas[1].altura / 100 * maximo, 1);
  assert.deepEqual(entrada, antes, 'Renderização não altera a base recebida.');
});

test('colunas horárias conservam suas datas e não criam médias nos horários vazios', () => {
  const consulta = { tempoUso: { intervalos: [
    { instante: Date.parse('2026-12-02T12:00:00Z'), sessoes: 0, segundos: 0 },
    { instante: Date.parse('2026-12-02T13:00:00Z'), sessoes: 2, segundos: 600 },
  ] } };
  const { colunas } = colunasFrequencia(consulta, 'hora');
  assert.equal(colunas[0].estado, 'sem-sessoes'); assert.equal(colunas[0].altura, 0);
  assert.equal(colunas[1].minutos, 5); assert.ok(colunas[1].detalhe.includes('13:00–13:59'));
  assert.ok(colunas.every(c => c.altura >= 0 && c.altura <= 100));
});

test('um período vazio não cria colunas; duração zero continua sendo medição válida', () => {
  assert.deepEqual(colunasFrequencia({}), { maximo: 4, colunas: [] });
  const { colunas } = colunasFrequencia({ tempoUso: { dias: [['2026-11-26', 1, 0]] } });
  assert.equal(colunas[0].estado, 'zero'); assert.equal(colunas[0].altura, 0);
});
