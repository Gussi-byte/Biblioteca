/** Confere cancelamento das animações e respeito à preferência de movimento reduzido. */
import assert from 'node:assert/strict';
import test from 'node:test';
import { animarEntradaPainel, cancelarEntradaPainel } from '../../../../main/resources/static/js/portal/componentes/animacao-abas.js';

test('entrada das abas respeita movimento reduzido e cancela transições antigas', () => {
  const chamadas = [];
  let canceladas = 0;
  const painel = { children: Array.from({ length: 3 }, () => ({
    animate(quadros, opcoes) { chamadas.push({ quadros, opcoes }); return { cancel() { canceladas++; } }; },
  })) };
  animarEntradaPainel(painel, { matchMedia: () => ({ matches: true }) });
  assert.equal(chamadas.length, 0);
  animarEntradaPainel(painel, { matchMedia: () => ({ matches: false }) });
  assert.equal(chamadas.length, 3);
  assert.equal(chamadas[1].opcoes.delay, 35);
  assert.equal(chamadas[0].quadros.at(-1).opacity, 1);
  cancelarEntradaPainel(painel);
  assert.equal(canceladas, 3);
});
