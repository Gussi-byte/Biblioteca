/** Preserva a aritmética reutilizada de Logs para janelas de uma hora ou um dia. */
import assert from 'node:assert/strict';
import test from 'node:test';
import { janelaTemporal, deslocarJanelaTemporal } from '../../../main/resources/static/js/portal/componentes/janela-temporal.js';

test('usa a largura pedida e limita os deslocamentos ao período autorizado', () => {
  for (const largura of [3_600_000, 86_400_000]) {
    const janela = janelaTemporal(0, largura * 3, largura);
    assert.equal(janela.ate - janela.de, largura);
    assert.deepEqual(deslocarJanelaTemporal(janela, 1), janela);
    const anterior = deslocarJanelaTemporal(janela, -1);
    assert.deepEqual(deslocarJanelaTemporal(anterior, 1), janela);
    assert.equal(janelaTemporal(0, largura / 2, largura).de, 0);
    assert.deepEqual(janelaTemporal(0, 0, largura), { de: 0, ate: 0, inicioPeriodo: 0, fimPeriodo: 0 });
  }
});

test('rejeita datas e larguras inválidas', () => {
  for (const largura of [0, -1, Infinity, NaN]) assert.throws(() => janelaTemporal(0, 10, largura));
  assert.throws(() => janelaTemporal(10, 0, 1));
  assert.throws(() => janelaTemporal('inválida', 10, 1));
});
