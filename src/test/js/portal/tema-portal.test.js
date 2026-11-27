/** Simula armazenamento, sessão e elementos da página para conferir a escolha de tema. */
import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { runInNewContext } from 'node:vm';
import test from 'node:test';
import { iniciarTemaPortal } from '../../../main/resources/static/js/portal/componentes/tema-portal.js';

const bootstrap = readFileSync(new URL('../../../main/resources/static/js/portal/tema-inicial.js', import.meta.url), 'utf8');

function contexto({ salvo = null, escuro = false, bloqueado = false, portal = true, conta = null, temaConta = null } = {}) {
  const eventos = {};
  const botoes = Array.from({ length: 2 }, () => ({ hidden: true, inert: true, atributos: {},
    setAttribute(chave, valor) { this.atributos[chave] = valor; },
    addEventListener(nome, acao) { this[nome] = acao; }
  }));
  const pagina = { dataset: {}, hasAttribute: () => portal };
  const configuracao = conta ? { dataset: { portalThemeOwner: conta, portalThemePreference: temaConta } } : null;
  const raiz = { documentElement: pagina, querySelectorAll: () => botoes,
    querySelector: () => configuracao, currentScript: configuracao,
    addEventListener(nome, acao) { eventos[nome] = acao; } };
  const sistema = { matches: escuro, addEventListener(nome, acao) { this[nome] = acao; } };
  const armazenamento = {
    getItem(chave) { assert.equal(chave, conta ? `portal-tema:conta:${conta}` : 'portal-tema'); if (bloqueado) throw Error('Bloqueado'); return salvo; },
    setItem(chave, valor) { assert.equal(chave, conta ? `portal-tema:conta:${conta}` : 'portal-tema'); if (bloqueado) throw Error('Bloqueado'); salvo = valor; }
  };
  const ambiente = { localStorage: armazenamento, matchMedia: () => sistema,
    addEventListener(nome, acao) { eventos[nome] = acao; } };
  return { raiz, pagina, botoes, sistema, ambiente, eventos, salvo: () => salvo };
}

test('bootstrap aplica a preferência salva antes da inicialização dos controles', () => {
  for (const salvo of ['dark', 'light']) {
    const c = contexto({ salvo, escuro: salvo === 'light' });
    runInNewContext(bootstrap, { document: c.raiz, localStorage: c.ambiente.localStorage, matchMedia: c.ambiente.matchMedia });
    assert.equal(c.pagina.dataset.portalTheme, salvo);
  }
});

test('sistema define o tema inicial quando a preferência não existe ou é inválida', () => {
  for (const salvo of [null, 'valor-invalido']) {
    const c = contexto({ salvo, escuro: true });
    iniciarTemaPortal(c.raiz, c.ambiente);
    assert.equal(c.pagina.dataset.portalTheme, 'dark');
    c.sistema.matches = false;
    c.sistema.change();
    assert.equal(c.pagina.dataset.portalTheme, 'light');
  }
});

test('clique sincroniza controles, acessibilidade e preferência entre páginas', () => {
  const c = contexto();
  iniciarTemaPortal(c.raiz, c.ambiente);
  c.botoes[0].click();
  assert.equal(c.salvo(), 'dark');
  for (const botao of c.botoes) {
    assert.equal(botao.hidden, false);
    assert.equal(botao.inert, false);
    assert.equal(botao.atributos['aria-pressed'], 'true');
    assert.equal(botao.atributos['data-portal-theme-hint'], 'Ativar modo claro');
  }
  const outraPagina = contexto({ salvo: c.salvo() });
  iniciarTemaPortal(outraPagina.raiz, outraPagina.ambiente);
  assert.equal(outraPagina.pagina.dataset.portalTheme, 'dark');
  c.sistema.matches = false;
  c.sistema.change();
  assert.equal(c.pagina.dataset.portalTheme, 'dark');
  c.botoes[1].click();
  assert.equal(c.salvo(), 'light');
  assert.equal(c.botoes[0].atributos['aria-pressed'], 'false');
  assert.equal(c.botoes[0].atributos['data-portal-theme-hint'], 'Ativar modo escuro');
});

test('alterações em outra aba sincronizam a aparência e a remoção restaura o padrão do sistema', () => {
  const c = contexto({ salvo: 'light', escuro: true });
  iniciarTemaPortal(c.raiz, c.ambiente);
  c.eventos.storage({ key: 'outra-chave', newValue: 'dark' });
  assert.equal(c.pagina.dataset.portalTheme, 'light');
  c.eventos.storage({ key: 'portal-tema', newValue: 'dark' });
  assert.equal(c.pagina.dataset.portalTheme, 'dark');
  c.eventos.storage({ key: 'portal-tema', newValue: null });
  assert.equal(c.pagina.dataset.portalTheme, 'dark');
  c.sistema.matches = false;
  c.sistema.change();
  assert.equal(c.pagina.dataset.portalTheme, 'light');
});

test('armazenamento bloqueado não impede o bootstrap ou a alternância nesta página', () => {
  const c = contexto({ bloqueado: true });
  runInNewContext(bootstrap, { document: c.raiz, localStorage: c.ambiente.localStorage });
  assert.equal(c.pagina.dataset.portalTheme, 'light');
  iniciarTemaPortal(c.raiz, c.ambiente);
  c.botoes[0].click();
  assert.equal(c.pagina.dataset.portalTheme, 'dark');
});

test('bibliotecas não recebem tema do portal e inicialização repetida não duplica listeners', () => {
  const biblioteca = contexto({ portal: false, salvo: 'dark' });
  runInNewContext(bootstrap, { document: biblioteca.raiz });
  iniciarTemaPortal(biblioteca.raiz, biblioteca.ambiente);
  assert.deepEqual(biblioteca.pagina.dataset, {});
  assert.equal(biblioteca.botoes[0].hidden, true);
  const c = contexto();
  iniciarTemaPortal(c.raiz, c.ambiente);
  const listener = c.botoes[0].click;
  iniciarTemaPortal(c.raiz, c.ambiente);
  assert.equal(c.botoes[0].click, listener);
});

const concluir = () => new Promise(resolve => setImmediate(resolve));

test('conta usa preferência do servidor antes do desenho e não herda escolha do visitante', () => {
  for (const temaConta of ['dark', null]) {
    const c = contexto({ conta: '7', temaConta, salvo: 'dark' });
    runInNewContext(bootstrap, { document: c.raiz, localStorage: c.ambiente.localStorage, matchMedia: c.ambiente.matchMedia });
    assert.equal(c.pagina.dataset.portalTheme, temaConta ?? 'light');
    iniciarTemaPortal(c.raiz, c.ambiente, {});
    assert.equal(c.pagina.dataset.portalTheme, temaConta ?? 'light');
  }
});

test('escolha autenticada salva na conta e só então publica o cache separado para outras abas', async () => {
  const c = contexto({ conta: '7', temaConta: 'light' });
  const chamadas = [];
  iniciarTemaPortal(c.raiz, c.ambiente, { salvar: async (tema, conta) => {
    chamadas.push([tema, conta]); return { tema, contaId: 7 };
  }});
  c.botoes[0].click();
  assert.equal(c.pagina.dataset.portalTheme, 'dark');
  assert.equal(c.salvo(), null);
  await concluir();
  assert.deepEqual(chamadas, [['dark', '7']]);
  assert.equal(c.salvo(), 'dark');
});

test('cliques rápidos mantêm a ordem de gravação sem atrasar a aparência', async () => {
  const c = contexto({ conta: '7', temaConta: 'light' });
  const chamadas = [], liberar = [];
  iniciarTemaPortal(c.raiz, c.ambiente, { salvar: (tema) => {
    chamadas.push(tema); return new Promise(resolve => liberar.push(() => resolve({ tema, contaId: 7 })));
  }});
  c.botoes[0].click();c.botoes[0].click();
  assert.equal(c.pagina.dataset.portalTheme, 'light');
  await concluir();assert.deepEqual(chamadas, ['dark']);
  liberar.shift()();await concluir();assert.deepEqual(chamadas, ['dark', 'light']);
  liberar.shift()();await concluir();assert.equal(c.salvo(), 'light');
});

test('falha de rede mantém aparência e informa que a conta não foi atualizada', async () => {
  const c = contexto({ conta: '7', temaConta: 'light' });let avisos=0;
  iniciarTemaPortal(c.raiz, c.ambiente, { salvar: async () => {throw Error('offline');}, avisar: () => avisos++ });
  c.botoes[0].click();await concluir();
  assert.equal(c.pagina.dataset.portalTheme, 'dark');assert.equal(c.salvo(), null);assert.equal(avisos,1);
});

test('ao voltar à página a escolha de outro dispositivo é consultada sem trocar a navegação', async () => {
  const c = contexto({ conta: '7', temaConta: 'light' });
  iniciarTemaPortal(c.raiz, c.ambiente, { consultar: async () => ({tema:'dark',contaId:7}) });
  await c.eventos.focus();assert.equal(c.pagina.dataset.portalTheme,'dark');
  c.eventos.storage({key:'portal-tema',newValue:'light'});
  c.eventos.storage({key:'portal-tema:conta:8',newValue:'light'});
  assert.equal(c.pagina.dataset.portalTheme,'dark');
  c.eventos.storage({key:'portal-tema:conta:7',newValue:'light'});
  assert.equal(c.pagina.dataset.portalTheme,'light');
});

test('consulta antiga e resposta de outra conta não substituem o clique atual', async () => {
  const c = contexto({conta:'7',temaConta:'light'});let resolver;
  iniciarTemaPortal(c.raiz,c.ambiente,{consultar:()=>new Promise(r=>{resolver=r;}),salvar:async tema=>({tema,contaId:7})});
  const consulta=c.eventos.focus();c.botoes[0].click();await concluir();
  resolver({tema:'light',contaId:7});await consulta;
  assert.equal(c.pagina.dataset.portalTheme,'dark');
  const outra=contexto({conta:'7',temaConta:'light'});
  iniciarTemaPortal(outra.raiz,outra.ambiente,{consultar:async()=>({tema:'dark',contaId:8})});
  await outra.eventos.focus();assert.equal(outra.pagina.dataset.portalTheme,'light');
});

test('visitante relê a escolha mais recente ao voltar pelo histórico ou focar outra página', () => {
  const c = contexto({ salvo: 'light', escuro: true });
  iniciarTemaPortal(c.raiz, c.ambiente);
  // Simula a escolha feita em outra tela, com esta página preservada pelo navegador.
  c.ambiente.localStorage.setItem('portal-tema', 'dark');
  c.eventos.pageshow({ persisted: true });
  assert.equal(c.pagina.dataset.portalTheme, 'dark');
  c.ambiente.localStorage.setItem('portal-tema', 'light');
  c.eventos.focus();
  assert.equal(c.pagina.dataset.portalTheme, 'light');
  assert.equal(c.botoes[0].atributos['aria-pressed'], 'false');
});

test('retorno à página preserva a escolha local quando o armazenamento está bloqueado', () => {
  const c = contexto({ bloqueado: true });
  iniciarTemaPortal(c.raiz, c.ambiente);
  c.botoes[0].click();
  c.eventos.pageshow({ persisted: true });
  c.eventos.focus();
  assert.equal(c.pagina.dataset.portalTheme, 'dark');
});
