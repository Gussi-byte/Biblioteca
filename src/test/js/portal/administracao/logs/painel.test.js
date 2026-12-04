/** Carrega a aba e controla consultas concorrentes com DOM e rede simulados. */
import assert from 'node:assert/strict';
import test from 'node:test';
import { dataLocal } from '../../../../../main/resources/static/js/portal/administracao/logs/formatacao.js';
import { iniciarLogs } from '../../../../../main/resources/static/js/portal/administracao/logs/painel.js';

test('painel carrega ao abrir a aba e sincroniza diário/gráfico sem aceitar resposta obsoleta', async t => {
  // O DOM mínimo permite abrir a aba e disparar seus eventos sem navegador.
  const originais = Object.fromEntries(['document', 'window', 'fetch', 'FormData', 'MutationObserver'].map(chave => [chave, globalThis[chave]]));
  const documento = { hidden: false, defaultView: { navigator: {} }, createElement: () => no(), createElementNS: () => no() };
  function no() {
    const filhos = new Map();
    return { ownerDocument: documento, dataset: {}, attrs: {}, children: [], textContent: '', hidden: false,
      listeners: {}, classList: { toggle() {}, add() {} }, style: { setProperty() {} }, disabled: false,
      querySelector(seletor) { if (!filhos.has(seletor)) filhos.set(seletor, no()); return filhos.get(seletor); },
      setAttribute(chave, valor) { this.attrs[chave] = valor; },
      append(...itens) { this.children.push(...itens); }, replaceChildren() { this.children = []; },
      addEventListener(nome, callback) { this.listeners[nome] = callback; } };
  }
  const raiz = no();
  raiz.dataset = { endpoint: '/portal/administracao/logs/dados', serieEndpoint: '/portal/administracao/logs/serie' };
  raiz.querySelectorAll = () => [];
  const animacoes = [];
  raiz.classList.contains = classe => classe === 'ops-logs';
  raiz.children = Array.from({ length: 3 }, () => ({
    animate(quadros) { animacoes.push(quadros); return { cancel() {} }; },
  }));
  const aba = { hidden: true, children: [raiz] };
  raiz.closest = () => aba;
  const formulario = raiz.querySelector('[data-ops-filters]');
  formulario.elements = Object.fromEntries(['de', 'ate', 'nivel', 'metodo', 'busca'].map(nome => [nome, { value: '' }]));
  formulario.checkValidity = () => true;
  const eventosJanela = {};
  let observar;
  const chamadas = [];
  globalThis.document = documento;
  globalThis.window = { addEventListener(nome, callback) { eventosJanela[nome] = callback; } };
  globalThis.MutationObserver = class { constructor(callback) { observar = callback; } observe() {} };
  globalThis.FormData = class extends Map {
    constructor(form) { super(Object.entries(form.elements).map(([nome, campo]) => [nome, campo.value])); }
  };
  // As respostas ficam pendentes para o teste escolher em que ordem elas chegam.
  globalThis.fetch = (url, opcoes) => new Promise(resolve => chamadas.push({ url: new URL(url, 'http://localhost'), opcoes, resolve }));
  t.after(() => {
    eventosJanela.pagehide?.();
    for (const [chave, valor] of Object.entries(originais)) {
      if (valor === undefined) delete globalThis[chave]; else globalThis[chave] = valor;
    }
  });
  const resposta = (total, pagina = 0) => ({ consultadoEm: new Date().toISOString(), pagina, paginas: 2,
    requisicoes: total, total, itens: [], niveis: { DEBUG: total, INFO: 0, WARN: 0, ERROR: 0 },
    erros: 0, sucessoHttp: 100, taxaErros: 0, p95Ms: 10, errosUltimosCincoMinutos: 0, alerta: false,
    recorrencias: [], serie: [], armazenamento: { persistenciaDisponivel: true } });
  const responder = async (chamada, dados) => {
    chamada.resolve(new Response(JSON.stringify(dados), { headers: { 'Content-Type': 'application/json' } }));
    await new Promise(resolve => setImmediate(resolve));
  };
  // A aba escondida não consulta; ao abrir, diário e gráfico devem carregar uma vez.
  iniciarLogs(raiz);
  assert.equal(chamadas.length, 0, 'Aba oculta não consulta os logs');
  formulario.elements.de.value = dataLocal(Date.now() - 86_400_000);
  aba.hidden = false;
  observar();
  assert.equal(chamadas[0].url.pathname, '/portal/administracao/logs/dados');
  await responder(chamadas[0], resposta(21));
  assert.equal(chamadas.length, 2, raiz.querySelector('[data-ops-state]').textContent);
  assert.equal(chamadas[1].url.pathname, '/portal/administracao/logs/serie');
  await responder(chamadas[1], { requisicoes: 21, serie: [] });
  assert.equal(raiz.querySelector('[data-ops-refresh]').disabled, false);
  iniciarLogs(raiz);
  assert.equal(chamadas.length, 2, 'Inicialização repetida não duplica listeners/consultas');
  assert.equal(animacoes.length, 0, 'Carregamento inicial não repete a entrada da aba');

  // Trocar os filtros durante a paginação deve cancelar a consulta anterior.
  raiz.querySelector('[data-ops-next]').listeners.click();
  assert.equal(chamadas[2].url.searchParams.get('pagina'), '1');
  formulario.elements.nivel.value = 'ERROR';
  formulario.elements.metodo.value = 'POST';
  formulario.elements.busca.value = '<script>como dado</script>';
  formulario.listeners.submit({ preventDefault() {} });
  assert.equal(chamadas[2].opcoes.signal.aborted, true);
  assert.equal(chamadas[3].url.searchParams.get('pagina'), '0');
  assert.equal(chamadas[3].url.searchParams.get('nivel'), 'ERROR');
  assert.equal(chamadas[3].url.searchParams.get('metodo'), 'POST');
  assert.equal(chamadas[3].url.searchParams.get('busca'), '<script>como dado</script>');
  // Entrega a resposta antiga por último: ela não pode substituir os dados atuais.
  await responder(chamadas[2], resposta(999, 1));
  assert.equal(chamadas.length, 4, 'Resposta abortada não dispara nova consulta do gráfico');
  assert.equal(raiz.querySelector('[data-ops-count]').textContent, '21 registros encontrados');
  await responder(chamadas[3], resposta(1));
  assert.equal(chamadas[4].url.pathname, '/portal/administracao/logs/serie');
  assert.equal(chamadas[4].url.searchParams.has('nivel'), false);
  assert.equal(chamadas[4].url.searchParams.has('metodo'), false);
  const intervalo = chamadas[4].url.searchParams;
  assert.equal(Date.parse(intervalo.get('ate')) - Date.parse(intervalo.get('de')), 3_600_000);
  assert.equal(animacoes.length, 0, 'A entrada aguarda o gráfico e o diário terminarem');
  await responder(chamadas[4], { requisicoes: 1, serie: [] });
  assert.equal(animacoes.length, 3, 'Sincronizar repete a entrada de todos os blocos visíveis');
  assert.equal(raiz.querySelector('[data-ops-count]').textContent, '1 registros encontrados');
  assert.equal(raiz.querySelector('[data-ops-refresh]').attrs['aria-busy'], 'false');
  assert.equal(raiz.querySelector('[data-ops-print]').disabled, false);

  // Paginar atualiza o conteúdo sem repetir o efeito reservado à sincronização.
  raiz.querySelector('[data-ops-next]').listeners.click();
  await responder(chamadas[5], resposta(7, 1));
  await responder(chamadas[6], { requisicoes: 7, serie: [] });
  assert.equal(animacoes.length, 3);

  // Se a pessoa sair da aba antes da resposta, os dados atualizam sem animar a área oculta.
  formulario.listeners.submit({ preventDefault() {} });
  aba.hidden = true;
  await responder(chamadas[7], resposta(9));
  await responder(chamadas[8], { requisicoes: 9, serie: [] });
  assert.equal(raiz.querySelector('[data-ops-metric="requisicoes"]').textContent, '9');
  assert.equal(animacoes.length, 3);

  // Erros da rede preservam a leitura anterior e não simulam uma entrada bem-sucedida.
  aba.hidden = false;
  formulario.listeners.submit({ preventDefault() {} });
  chamadas[9].resolve(new Response('{}', { status: 503, headers: { 'Content-Type': 'application/json' } }));
  await new Promise(resolve => setImmediate(resolve));
  assert.equal(raiz.querySelector('[data-ops-metric="requisicoes"]').textContent, '9');
  assert.equal(animacoes.length, 3);
  assert.equal(raiz.querySelector('[data-ops-state]').hidden, false);
});
