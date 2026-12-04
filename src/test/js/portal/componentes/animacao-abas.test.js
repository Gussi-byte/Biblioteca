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

// Sincronizar reutiliza a entrada; animações antigas precisam ser canceladas sem esconder o conteúdo.
test('repetir a entrada cancela a anterior e ignora blocos ocultos de Logs', () => {
  let iniciadas = 0, canceladas = 0;
  const bloco = () => ({ animate() { iniciadas++; return { cancel() { canceladas++; } }; } });
  const raiz = { classList: { contains: nome => nome === 'ops-logs' },
    children: [bloco(), { ...bloco(), hidden: true }, bloco()] };
  const painel = { children: [raiz] };
  animarEntradaPainel(painel);
  assert.equal(iniciadas, 2);
  animarEntradaPainel(painel);
  assert.equal(iniciadas, 4);
  assert.equal(canceladas, 2);
  cancelarEntradaPainel(painel);
  assert.equal(canceladas, 4);
});

test('resposta tardia não anima uma aba oculta nem uma página em segundo plano', () => {
  let iniciadas = 0;
  const painel = { hidden: true, children: [{ animate() { iniciadas++; } }] };
  animarEntradaPainel(painel);
  painel.hidden = false;
  animarEntradaPainel(painel, { document: { hidden: true } });
  assert.equal(iniciadas, 0);
});
