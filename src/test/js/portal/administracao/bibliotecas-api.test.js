/** Contrato administrativo estrito: erros e sessão expirada não são resultados vazios. */
import assert from 'node:assert/strict';
import test from 'node:test';
import { consultarBibliotecas } from '../../../../main/resources/static/js/portal/administracao/bibliotecas/api.js';
import { desenharBibliotecas } from '../../../../main/resources/static/js/portal/administracao/bibliotecas/apresentacao.js';

const item = { id: 1, nome: 'Biblioteca', visibilidade: 'PRIVADA', ativa: false, cidade: 'Recife', pais: 'Brasil' };
const pagina = () => ({ itens: [item], pagina: 0, tamanho: 12, total: 1, paginas: 1 });
const resposta = dados => new Response(JSON.stringify(dados), { headers: { 'Content-Type': 'application/json' } });
async function usandoFetch(fetchTeste, tarefa) {
  const anterior = globalThis.fetch;
  globalThis.fetch = fetchTeste;
  try { await tarefa(); } finally { globalThis.fetch = anterior; }
}

test('envia filtros parametrizados e exige leitura sem cache com sessão', async () => {
  await usandoFetch(async (url, opcoes) => {
    const consulta = new URL(url, 'https://teste.local');
    assert.equal(consulta.pathname, '/portal/administracao/bibliotecas/dados');
    assert.equal(consulta.searchParams.get('visibilidade'), 'PRIVADA');
    assert.equal(consulta.searchParams.get('ativa'), 'false');
    assert.equal(consulta.searchParams.get('tamanho'), '12');
    assert.equal(opcoes.credentials, 'same-origin');
    assert.equal(opcoes.cache, 'no-store');
    return resposta(pagina());
  }, async () => assert.equal((await consultarBibliotecas({ visibilidade: 'PRIVADA', ativa: 'false' })).itens.length, 1));
});

test('lista vazia legítima mantém total zero', async () => {
  await usandoFetch(async () => resposta({ ...pagina(), itens: [], total: 0 }), async () => {
    assert.deepEqual((await consultarBibliotecas()).itens, []);
  });
});

test('recusa falta de autorização e redirecionamento de login', async () => {
  for (const status of [401, 403]) await usandoFetch(async () => ({ status }), async () => {
    await assert.rejects(consultarBibliotecas(), /Acesso administrativo/);
  });
  await usandoFetch(async () => ({ status: 200, redirected: true, url: 'https://teste.local/login' }), async () => {
    await assert.rejects(consultarBibliotecas(), /Entre novamente/);
  });
});

test('rede indisponível e HTML de erro não viram listas vazias nem mensagens HTML', async () => {
  await usandoFetch(async () => { throw Error('Rede indisponível'); }, async () => {
    await assert.rejects(consultarBibliotecas(), /Rede indisponível/);
  });
  await usandoFetch(async () => new Response('<script>erro</script>', { status: 503 }), async () => {
    await assert.rejects(consultarBibliotecas(), erro => !erro.message.includes('<script>'));
  });
});

test('JSON inválido, página divergente e tipos inesperados não são renderizados', async () => {
  for (const dados of [null, {}, { ...pagina(), pagina: 1 }, { ...pagina(), total: -1 },
    { ...pagina(), itens: [{ ...item, ativa: 'false' }] },
    { ...pagina(), itens: Array(13).fill(item) }]) {
    await usandoFetch(async () => resposta(dados), async () => {
      await assert.rejects(consultarBibliotecas(), /listagem inválida/);
    });
  }
  await usandoFetch(async () => new Response('{', { headers: { 'Content-Type': 'application/json' } }), async () => {
    await assert.rejects(consultarBibliotecas(), /resposta inesperada/);
  });
});

test('nome e localização são texto literal; não há criação de markup a partir dos dados', () => {
  const elemento = tag => ({ tag, children: [], textContent: '', setAttribute() {}, append(...filhos) { this.children.push(...filhos); } });
  const doc = { createElement: elemento, createDocumentFragment: () => elemento('fragment') };
  const lista = { ownerDocument: doc, replaceChildren(filhos) { this.fragmento = filhos; } };
  const nome = '<img src=x onerror=alert(1)>';
  desenharBibliotecas(lista, [{ ...item, nome, cidade: '<script>cidade</script>' }]);
  const card = lista.fragmento.children[0];
  assert.equal(card.children[1].children[1].textContent, nome);
  assert.equal(card.children[2].textContent, '<script>cidade</script> · Brasil');
  assert.equal(card.children[0].children[0].textContent, 'Privada');
  assert.equal(card.children[0].children[1].textContent, 'Inativa');
});


test('consulta sem resposta libera a interface após o prazo, sem repetição automática', async contexto => {
  contexto.mock.timers.enable({ apis: ['setTimeout'] });
  let chamadas = 0;
  await usandoFetch(async (_url, { signal }) => {
    chamadas++;
    return await new Promise((_resolve, reject) => signal.addEventListener('abort', () => reject(new DOMException('Prazo', 'AbortError'))));
  }, async () => {
    const pendente = consultarBibliotecas();
    contexto.mock.timers.tick(15_000);
    await assert.rejects(pendente, /demorou mais/);
    assert.equal(chamadas, 1);
  });
});
