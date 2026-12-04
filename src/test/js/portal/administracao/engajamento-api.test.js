/** Confere a conversão do contrato real: médias ponderadas e ausência de dados não são amostras. */
import assert from 'node:assert/strict';
import test from 'node:test';
import { prepararEngajamento, consultarEngajamento } from '../../../../main/resources/static/js/portal/administracao/engajamento/api.js';
import { resumirTempoUso } from '../../../../main/resources/static/js/portal/administracao/engajamento/frequencia.js';
import { resumir } from '../../../../main/resources/static/js/portal/administracao/engajamento/indicadores.js';
const resposta = () => ({ referencia: '2026-12-03', fuso: 'America/Sao_Paulo', cadastrosSemana: 1, contas: 2, retornos: 1, entradas: 3,
  serie: [{ data: '2026-12-02', visualizacoes: 20 }, { data: '2026-12-03', visualizacoes: 10 }],
  uso: [{ data: '2026-12-02', hora: 8, sessoes: 2, segundos: 600 }, { data: '2026-12-03', hora: 12, sessoes: 1, segundos: 600 }],
  picosSimultaneos: [{ data: '2026-12-03', valores: [null, null, 0, 2, null, null] }],
  funil: [5, 4, 2, 1].map(quantidade => ({ quantidade })), paginas: [{ codigo: 'portal-inicio', visualizacoes: 30 }] });
test('mantém dados reais por hora e usa soma de segundos dividida pela soma de sessões', () => {
  const dados = prepararEngajamento(resposta());
  assert.equal(dados.tempoUso.porDia[0].horas[8][0], 2);
  assert.equal(dados.tempoUso.porDia[0].horas[9][0], 0);
  assert.equal(resumirTempoUso(dados).minutos, 1200 / 3 / 60);
  assert.equal(resumir(dados).entradas, 3, 'Entradas independem de ter percorrido o funil completo');
  assert.equal(resumir(dados).taxaRetorno, 50);
  assert.deepEqual(dados.picosSimultaneos[0].valores, [null, null, 0, 2, null, null]);
});
test('recusa resposta inválida em vez de restaurar dados fictícios', () => {
  for (const valor of [null, {}, { ...resposta(), funil: [] }, { ...resposta(), uso: null }]) assert.throws(() => prepararEngajamento(valor));
});

test('autorização negada fica identificável para limpar dados administrativos anteriores', async () => {
  const anterior = globalThis.fetch;
  try {
    for (const status of [401, 403]) {
      globalThis.fetch = async () => ({ status, redirected: false });
      await assert.rejects(consultarEngajamento(), erro => erro.status === status);
    }
  } finally { globalThis.fetch = anterior; }
});

test('visitas sem sinal não viram duração zero nem entram no denominador da média', () => {
  const dados = resposta();
  dados.uso = [{ data: '2026-12-02', hora: 8, sessoes: 0, segundos: 0, visitas: 20 }];
  let preparado = prepararEngajamento(dados);
  assert.deepEqual(preparado.tempoUso.dias[0], ['2026-12-02', 20, null]);
  assert.deepEqual(preparado.tempoUso.porDia[0].horas[8], [20, null]);
  assert.equal(resumirTempoUso(preparado).minutos, null);
  dados.uso.push({ data: '2026-12-02', hora: 9, sessoes: 1, segundos: 60, visitas: 1 });
  preparado = prepararEngajamento(dados);
  assert.deepEqual(preparado.tempoUso.dias[0], ['2026-12-02', 1, 60]);
  assert.equal(resumirTempoUso(preparado).minutos, 1);
});

test('consulta real vazia mantém zero de acessos e ausência de base nas taxas e no tempo', () => {
  const dados = resposta();
  Object.assign(dados, { contas: 0, retornos: 0, entradas: 0, uso: [], paginas: [], picosSimultaneos: [],
    serie: dados.serie.map(item => ({ ...item, visualizacoes: 0 })),
    funil: dados.funil.map(item => ({ ...item, quantidade: 0 })) });
  const preparado = prepararEngajamento(dados);
  assert.equal(resumir(preparado).visualizacoes, 0);
  assert.equal(resumir(preparado).taxaRetorno, null);
  assert.equal(resumir(preparado).conversao, null);
  assert.equal(resumirTempoUso(preparado).minutos, null);
});
