/** Confere a limpeza do modo de impressão compartilhado por Logs e Engajamento. */
import assert from 'node:assert/strict';
import test from 'node:test';
import { imprimirSecao } from '../../../main/resources/static/js/portal/componentes/impressao-secao.js';

function preparar(falhar = false) {
  const corpo = new Set(), secao = new Set(), eventos = new Map();
  const classes = valores => ({ add: v => valores.add(v), remove: v => valores.delete(v) });
  const raiz = { classList: classes(secao), ownerDocument: { body: { classList: classes(corpo) } } };
  const ambiente = {
    addEventListener(nome, callback) { eventos.set(nome, callback); },
    removeEventListener(nome) { eventos.delete(nome); },
    print() {
      assert.ok(corpo.has('engagement-print'));
      assert.ok(secao.has('engagement--printing'));
      if (falhar) throw new Error('Impressão indisponível');
    }
  };
  return { raiz, ambiente, corpo, secao, eventos };
}
const modo = { classePagina: 'engagement-print', classeSecao: 'engagement--printing' };

test('ao concluir a impressão, restaura a página e retira o listener temporário', () => {
  const contexto = preparar();
  imprimirSecao(contexto.raiz, modo, contexto.ambiente);
  contexto.eventos.get('afterprint')();
  assert.equal(contexto.corpo.size, 0);
  assert.equal(contexto.secao.size, 0);
  assert.equal(contexto.eventos.size, 0);
});

test('se imprimir falhar, também restaura a interface e preserva o erro', () => {
  const contexto = preparar(true);
  assert.throws(() => imprimirSecao(contexto.raiz, modo, contexto.ambiente), /Impressão indisponível/);
  assert.equal(contexto.corpo.size, 0);
  assert.equal(contexto.secao.size, 0);
  assert.equal(contexto.eventos.size, 0);
});
