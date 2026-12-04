/** Detecta telas completas fora do catálogo e preserva páginas sem acessos no ranking. */
import assert from 'node:assert/strict';
import { readdirSync, readFileSync } from 'node:fs';
import test from 'node:test';
import { PAGINAS, listarPaginas } from '../../../../main/resources/static/js/portal/administracao/engajamento/paginas.js';
import { AMOSTRAS } from './fixtures/amostras.js';

test('o catálogo abrange todas as páginas completas atuais do portal e das bibliotecas', () => {
  const telas = readdirSync(new URL('../../../../main/resources/templates/', import.meta.url), { recursive: true })
    .map(nome => nome.replaceAll('\\', '/'))
    .filter(nome => /^(portal|biblioteca)\//.test(nome) && nome.endsWith('.html') && !nome.includes('/partes/'));
  assert.deepEqual(PAGINAS.map(pagina => pagina.template).sort(), telas.sort(), 'Uma tela nova deve ser revisada e incluída no catálogo.');
  assert.equal(new Set(PAGINAS.map(pagina => pagina.id)).size, PAGINAS.length);
  assert.equal(new Set(PAGINAS.map(pagina => pagina.rota)).size, PAGINAS.length);
  assert.equal(PAGINAS.find(pagina => pagina.id === 'biblioteca-perfil').rota, '/perfil');
});

test('o ranking ordena os acessos, inclui o perfil e não esconde páginas sem visualizações', () => {
  const registros = [['biblioteca-perfil', 10], ['biblioteca-acervo', 20]];
  const lista = listarPaginas(registros);
  assert.equal(lista.length, PAGINAS.length);
  assert.equal(lista[0].id, 'biblioteca-acervo');
  assert.equal(lista[1].id, 'biblioteca-perfil');
  assert.equal(lista.filter(pagina => pagina.quantidade === 0).length, PAGINAS.length - 2);
  assert.equal(lista.reduce((total, pagina) => total + pagina.quantidade, 0), 30);
  assert.deepEqual(registros, [['biblioteca-perfil', 10], ['biblioteca-acervo', 20]]);
});

test('a amostra usa identificadores conhecidos e mantém o total de visualizações', () => {
  const ids = new Set(PAGINAS.map(pagina => pagina.id));
  const registros = AMOSTRAS.semana.paginas;
  assert.ok(registros.every(([id]) => ids.has(id)));
  assert.equal(new Set(registros.map(([id]) => id)).size, registros.length);
  assert.equal(listarPaginas(registros).reduce((total, pagina) => total + pagina.quantidade, 0), 840);
  assert.ok(listarPaginas().every(pagina => pagina.quantidade === 0));
});

// O catálogo Java que conta páginas e o catálogo visual devem permanecer equivalentes.
test('códigos e templates da coleta no servidor correspondem ao ranking visual', () => {
  const java = readFileSync(new URL('../../../../main/java/com/library/demo/engajamento/dominio/PaginaEngajamento.java', import.meta.url), 'utf8');
  const pares = [...java.matchAll(/\("([^"]+)", "([^"]+)"\)/g)].map(([, id, template]) => [id, template + '.html']);
  assert.deepEqual(pares.sort(), PAGINAS.map(p => [p.id, p.template]).sort());
});
