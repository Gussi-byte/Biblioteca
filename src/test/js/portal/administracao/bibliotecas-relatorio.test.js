/** Impressão usa somente a página consultada e limpa o estado ao concluir ou falhar. */
import assert from 'node:assert/strict';
import test from 'node:test';
import { resumoRelatorio, imprimirBibliotecas } from '../../../../main/resources/static/js/portal/administracao/bibliotecas/relatorio.js';
const classes = () => { const valores = new Set(); return { add: v => valores.add(v), remove: v => valores.delete(v), contains: v => valores.has(v) }; };
const raizTeste = () => ({ classList: classes(), ownerDocument: { body: { classList: classes() } } });

test('relatório identifica filtros, página atual e total sem sugerir exportação completa', () => {
  const texto = resumoRelatorio({ pagina: 1, paginas: 3, itens: [{}, {}], total: 26 },
    new URLSearchParams('visibilidade=PRIVADA&ativa=false'), new Date('2026-12-10T16:00:00-03:00'));
  assert.match(texto, /Visibilidade: Privadas/);
  assert.match(texto, /Situação: Inativas/);
  assert.match(texto, /Página 2 de 3: 2 bibliotecas exibidas de 26 encontradas/);
  assert.match(texto, /Ordenação: nome, de A a Z/);
  const vazio = resumoRelatorio({ pagina: 0, paginas: 1, itens: [], total: 0 }, new URLSearchParams());
  assert.match(vazio, /Visibilidade: Todas. Situação: Todas/);
  assert.match(vazio, /0 bibliotecas exibidas de 0/);
});

test('impressão restringe a seção e limpa as classes depois do diálogo', () => {
  const raiz = raizTeste();
  let depois;
  const ambiente = { addEventListener: (_, callback) => { depois = callback; }, removeEventListener() {},
    print() {
      assert.ok(raiz.classList.contains('admin-libraries--printing'));
      assert.ok(raiz.ownerDocument.body.classList.contains('admin-libraries-print'));
    } };
  imprimirBibliotecas(raiz, ambiente);
  depois();
  assert.equal(raiz.classList.contains('admin-libraries--printing'), false);
  assert.equal(raiz.ownerDocument.body.classList.contains('admin-libraries-print'), false);
});

test('falha ao abrir a impressão também restaura a página', () => {
  const raiz = raizTeste();
  let removeu = false;
  const ambiente = { addEventListener() {}, removeEventListener() { removeu = true; }, print() { throw Error('Impressora indisponível'); } };
  assert.throws(() => imprimirBibliotecas(raiz, ambiente), /Impressora indisponível/);
  assert.equal(raiz.classList.contains('admin-libraries--printing'), false);
  assert.equal(raiz.ownerDocument.body.classList.contains('admin-libraries-print'), false);
  assert.equal(removeu, true);
});

test('página esvaziada por mudança externa não informa um número maior que o total de páginas', () => {
  const texto = resumoRelatorio({ pagina: 2, paginas: 1, itens: [], total: 1 }, new URLSearchParams());
  assert.match(texto, /Página fora do resultado atual: 0 bibliotecas exibidas de 1/);
  assert.doesNotMatch(texto, /Página 3 de 1/);
});

test('relatório identifica busca e ordenação efetivamente aplicadas', () => {
  const texto = resumoRelatorio({ pagina: 0, paginas: 1, itens: [], total: 0 },
    new URLSearchParams({ busca: '<img src=x>', ordem: 'RECENTES' }));
  assert.match(texto, /Busca: <img src=x>/);
  assert.match(texto, /Ordenação: atualização mais recente/);
});
