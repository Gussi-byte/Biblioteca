/** Confere a alternância das métricas e o conteúdo selecionado para impressão. */
import assert from 'node:assert/strict';
import test from 'node:test';
import { alternarMetricas, imprimirLogs, resumoImpressao } from '../../../../../main/resources/static/js/portal/administracao/logs/acoes.js';

test('controle das métricas mantém grupos e indicação acessível sincronizados', () => {
  // O estado visível e o rótulo acessível precisam mudar juntos nas duas direções.
  let expandido = 'true';
  const label = { textContent: '' };
  const botao = { getAttribute: () => expandido, setAttribute: (_, valor) => { expandido = valor; }, querySelector: () => label };
  const grupos = [{ hidden: false }, { hidden: false }];
  alternarMetricas(grupos, botao);
  assert.ok(grupos.every(grupo => grupo.hidden));
  assert.equal(label.textContent, 'Exibir métricas');
  alternarMetricas(grupos, botao);
  assert.ok(grupos.every(grupo => !grupo.hidden));
  assert.equal(expandido, 'true');
});

test('impressão identifica apenas a página exibida e limpa o modo ao encerrar', () => {
  // A impressão é simulada para conferir o conteúdo e a limpeza das classes temporárias.
  const classes = () => { const valores = new Set(); return { add: valor => valores.add(valor), remove: valor => valores.delete(valor), contains: valor => valores.has(valor) }; };
  const raiz = { classList: classes(), ownerDocument: { body: { classList: classes() } } };
  let depois;
  const ambiente = { addEventListener: (_, callback) => { depois = callback; }, removeEventListener() {},
    print() { assert.ok(raiz.classList.contains('ops-logs--printing')); } };
  imprimirLogs(raiz, ambiente);
  depois();
  assert.ok(!raiz.ownerDocument.body.classList.contains('ops-logs-print'));
  assert.ok(!raiz.classList.contains('ops-logs--printing'));
  const resumo = resumoImpressao({ consultadoEm: '2026-11-13T12:00:00Z', pagina: 1, paginas: 3, itens: [{}, {}], total: 52 }, new URLSearchParams('nivel=ERROR'));
  assert.match(resumo, /Página 2 de 3: 2 registros impressos de 52/);
  assert.match(resumo, /Nível: ERROR/);
});
