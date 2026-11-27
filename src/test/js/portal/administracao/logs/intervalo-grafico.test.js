/** Verifica limites da escala e navegação no histórico; não mede latência real. */
import assert from 'node:assert/strict';
import test from 'node:test';
import { parametrosConsulta, formatarTempo, dataLocal } from '../../../../../main/resources/static/js/portal/administracao/logs/formatacao.js';
import { janelaGrafico, deslocarJanela, escalaGrafico } from '../../../../../main/resources/static/js/portal/administracao/logs/intervalo-grafico.js';

test('escala do gráfico usa contagens inteiras e suporta períodos sem requisições', () => {
  assert.deepEqual(escalaGrafico([]), { maximo: 20, marcas: [0, 5, 10, 15, 20] });
  assert.equal(escalaGrafico([{ requisicoes: 3 }]).maximo, 20);
  assert.equal(escalaGrafico([{ requisicoes: 20 }]).maximo, 20);
  assert.equal(escalaGrafico([{ requisicoes: 21 }]).maximo, 24);
  assert.equal(formatarTempo(undefined), '0 ms');
  assert.equal(dataLocal('inválida'), '');
  assert.throws(() => parametrosConsulta(new Map([['de', 'inválida']]), 0));
});

test('navegação por hora respeita datas, início do histórico e retorno ao último intervalo', () => {
  const de = Date.parse('2026-11-13T00:00:00Z');
  const ate = Date.parse('2026-11-13T14:20:00Z');
  const inicial = janelaGrafico(de, ate);
  assert.equal(inicial.ate - inicial.de, 3600000);
  const anterior = deslocarJanela(inicial, -1);
  assert.equal(anterior.ate, inicial.de);
  assert.deepEqual(deslocarJanela(anterior, 1), inicial);
  let primeira = inicial;
  for (let i = 0; i < 30; i++) primeira = deslocarJanela(primeira, -1);
  assert.equal(primeira.de, de);
  assert.deepEqual(deslocarJanela(primeira, -1), primeira);
  assert.deepEqual(deslocarJanela(inicial, 1), inicial);
  const curto = janelaGrafico(de, de + 600000);
  assert.equal(curto.de, de);
  assert.deepEqual(deslocarJanela(curto, -1), curto);
  assert.deepEqual(janelaGrafico(de, de), { de, ate: de, inicioPeriodo: de, fimPeriodo: de });
  assert.throws(() => janelaGrafico(ate, de));
  assert.throws(() => janelaGrafico('inválida', ate));
});
