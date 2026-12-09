/** Valida o significado dos indicadores e a coerência das amostras, sem afirmar coleta real. */
import assert from 'node:assert/strict';
import test from 'node:test';
import { AMOSTRAS } from './fixtures/amostras.js';
import { percentual, resumir, linhasCalor, rotulosRetorno } from '../../../../main/resources/static/js/portal/administracao/engajamento/indicadores.js';

test('a semana separa visualizações, contas e sessões do funil', () => {
  const resultado = resumir(AMOSTRAS.semana);
  assert.equal(resultado.visualizacoes, 840);
  assert.equal(resultado.contas, 196);
  assert.equal(resultado.cadastrosSemana, 42);
  assert.equal(resultado.entradas, 108);
  assert.equal(resultado.retornos, 68);
  assert.equal(resultado.conversao, 15);
  assert.ok(Math.abs(resultado.taxaRetorno - 34.693877551) < .00001);
});

test('lista de páginas preserva visualizações e o funil mantém a ordem de avanço', () => {
  for (const amostra of Object.values(AMOSTRAS)) {
    const total = resumir(amostra).visualizacoes;
    assert.equal(amostra.paginas.reduce((soma, [, valor]) => soma + valor, 0), total);
    assert.ok(amostra.funil.every((etapa, i, etapas) => !i || etapa.quantidade <= etapas[i - 1].quantidade));
  }
});

test('sem registros apresenta totais zerados e não inventa taxa de retorno ou conversão', () => {
  const vazio = { referencia: "2026-12-02", contas: 0, cadastrosSemana: 0, retornos: 0, serie: [], picosSimultaneos: [],
    funil: [{ quantidade: 0 }, { quantidade: 0 }, { quantidade: 0 }, { quantidade: 0 }] };
  assert.deepEqual(resumir(vazio), { visualizacoes: 0, contas: 0, cadastrosSemana: 0, retornos: 0, taxaRetorno: null, entradas: 0, conversao: null });
  assert.equal(linhasCalor(vazio).length, 7);
  assert.ok(linhasCalor(vazio).every(linha => linha.valores.every(valor => valor === null)));
});

test('percentual distingue falta de base, zero real e entradas inválidas', () => {
  assert.equal(percentual(0, 10), 0);
  assert.equal(percentual(10, 10), 100);
  for (const [parte, total] of [[0, 0], [1, 0], [-1, 3], [4, 3], [NaN, 3], [2, Infinity]]) assert.equal(percentual(parte, total), null);
});

// O rótulo descreve a base medida, sem confundir retorno com cadastro novo.
test("retorno informa a base de visitas com versões completa e curta", () => {
  const r = rotulosRetorno(1, 5);
  assert.equal(r.completo, "1 de 5 contas com acesso no período retornou ao sistema nos últimos 7 dias.");
  assert.equal(r.curto, "1 de 5 contas retornou em 7 dias.");
  assert.match(r.criterio, /novas e antigas/);
  assert.match(r.criterio, /recarregar a página não conta/);
  assert.match(rotulosRetorno(2, 5).curto, /retornaram/);
  assert.equal(rotulosRetorno(0, 0).curto, "Sem contas medidas em 7 dias.");
});
