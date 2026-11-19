import assert from 'node:assert/strict';
import test from 'node:test';
import { lerRespostaHttp } from '../../main/resources/static/js/compartilhado/api/http.js';
import { inicioDoDia, rotuloPeriodo, parametrosConsulta, renovarFimConsulta, formatarTempo, dataLocal } from '../../main/resources/static/js/portal/administracao/logs/formatacao.js';
import { janelaGrafico, deslocarJanela, escalaGrafico } from '../../main/resources/static/js/portal/administracao/logs/intervalo-grafico.js';
import { iniciarGrafico } from '../../main/resources/static/js/portal/administracao/logs/grafico.js';
import { iniciarDetalhesLogs } from '../../main/resources/static/js/portal/administracao/logs/detalhes.js';
import { iniciarVoltarAoTopo } from '../../main/resources/static/js/portal/componentes/voltar-ao-topo.js';
import { animarEntradaPainel, cancelarEntradaPainel } from '../../main/resources/static/js/portal/componentes/animacao-abas.js';
import { alternarMetricas, imprimirLogs, resumoImpressao } from '../../main/resources/static/js/portal/administracao/logs/acoes.js';
import { resumirArmazenamento } from '../../main/resources/static/js/portal/administracao/logs/armazenamento.js';
import { iniciarLogs } from '../../main/resources/static/js/portal/administracao/logs/painel.js';

test('painel carrega ao abrir a aba e sincroniza diário/gráfico sem aceitar resposta obsoleta', async t => {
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
  const aba = { hidden: true };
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
  await responder(chamadas[2], resposta(999, 1));
  assert.equal(chamadas.length, 4, 'Resposta abortada não dispara nova consulta do gráfico');
  assert.equal(raiz.querySelector('[data-ops-count]').textContent, '21 registros encontrados');
  await responder(chamadas[3], resposta(1));
  assert.equal(chamadas[4].url.pathname, '/portal/administracao/logs/serie');
  assert.equal(chamadas[4].url.searchParams.has('nivel'), false);
  assert.equal(chamadas[4].url.searchParams.has('metodo'), false);
  const intervalo = chamadas[4].url.searchParams;
  assert.equal(Date.parse(intervalo.get('ate')) - Date.parse(intervalo.get('de')), 3_600_000);
  await responder(chamadas[4], { requisicoes: 1, serie: [] });
  assert.equal(raiz.querySelector('[data-ops-count]').textContent, '1 registros encontrados');
  assert.equal(raiz.querySelector('[data-ops-refresh]').attrs['aria-busy'], 'false');
  assert.equal(raiz.querySelector('[data-ops-print]').disabled, false);
});

test('saúde normal do diário não exibe aviso, mas perdas e histórico parcial permanecem visíveis', () => {
  const saudavel = { persistenciaDisponivel: true, descartadosPersistencia: 0, falhasEscrita: 0, foraDaJanela: 0 };
  assert.equal(resumirArmazenamento(saudavel), '');
  assert.match(resumirArmazenamento({ ...saudavel, descartadosPersistencia: 2 }), /2 registros não foram encaminhados/);
  assert.match(resumirArmazenamento({ ...saudavel, foraDaJanela: 25 }), /Histórico parcial: 25 registros/);
  assert.match(resumirArmazenamento({ ...saudavel, falhasEscrita: 1 }), /gravação ou recuperação/);
  assert.match(resumirArmazenamento({ ...saudavel, persistenciaDisponivel: false }), /persistência está desativada, indisponível ou apresentou falha/);
});

test('Problem Details preserva a mensagem humana para os clientes existentes', async () => {
  const resposta = new Response(JSON.stringify({ status: 503, detail: 'Serviço indisponível.', codigo: 'BANCO_INDISPONIVEL' }),
    { status: 503, headers: { 'Content-Type': 'application/problem+json' } });
  await assert.rejects(() => lerRespostaHttp(resposta), { message: 'Serviço indisponível.' });
});
test('filtros preservam texto como dado e convertem datas para UTC', () => {
  const formulario = new Map([['de', '2026-11-13T10:00'], ['busca', '<script>&token=teste'], ['nivel', 'WARN']]);
  const consulta = parametrosConsulta(formulario, 2);
  assert.equal(consulta.get('de'), new Date('2026-11-13T10:00').toISOString());
  assert.equal(consulta.get('busca'), '<script>&token=teste');
  assert.equal(consulta.get('pagina'), '2');
  assert.equal(consulta.get('nivel'), 'WARN');
});
test('escala do gráfico usa contagens inteiras e suporta períodos sem requisições', () => {
  assert.deepEqual(escalaGrafico([]), { maximo: 20, marcas: [0, 5, 10, 15, 20] });
  assert.equal(escalaGrafico([{ requisicoes: 3 }]).maximo, 20);
  assert.equal(escalaGrafico([{ requisicoes: 20 }]).maximo, 20);
  assert.equal(escalaGrafico([{ requisicoes: 21 }]).maximo, 24);
  assert.equal(formatarTempo(undefined), '0 ms');
  assert.equal(dataLocal('inválida'), '');
  assert.throws(() => parametrosConsulta(new Map([['de', 'inválida']]), 0));
});

test('navegação por hora respeita datas, início do histórico e retorno ao último intervalo', () => {
  const de = Date.parse('2026-11-13T00:00:00Z');
  const ate = Date.parse('2026-11-13T14:20:00Z');
  const inicial = janelaGrafico(de, ate);
  assert.equal(inicial.ate - inicial.de, 3600000);
  const anterior = deslocarJanela(inicial, -1);
  assert.equal(anterior.ate, inicial.de);
  assert.deepEqual(deslocarJanela(anterior, 1), inicial);
  let primeira = inicial;
  for (let i = 0; i < 30; i++) primeira = deslocarJanela(primeira, -1);
  assert.equal(primeira.de, de);
  assert.deepEqual(deslocarJanela(primeira, -1), primeira);
  assert.deepEqual(deslocarJanela(inicial, 1), inicial);
  const curto = janelaGrafico(de, de + 600000);
  assert.equal(curto.de, de);
  assert.deepEqual(deslocarJanela(curto, -1), curto);
  assert.deepEqual(janelaGrafico(de, de), { de, ate: de, inicioPeriodo: de, fimPeriodo: de });
  assert.throws(() => janelaGrafico(ate, de));
  assert.throws(() => janelaGrafico('inválida', ate));
});

test('sincronização renova o fim ao vivo com precisão e preserva datas históricas manuais', () => {
  const formulario = { elements: { ate: { value: '2026-11-10T12:00:00' } } };
  const agora = new Date('2026-11-13T15:30:00.750Z');
  assert.equal(renovarFimConsulta(formulario, false, agora), null);
  assert.equal(formulario.elements.ate.value, '2026-11-10T12:00:00');
  assert.equal(renovarFimConsulta(formulario, true, agora), agora.toISOString());
  assert.equal(new Date(formulario.elements.ate.value).getTime(), agora.getTime() - 750);
});

test('gráfico cancela respostas antigas e navega sem alterar o filtro do diário', async () => {
  const documento = { createElementNS: () => no(), createElement: () => no() };
  function no() {
    return { ownerDocument: documento, attrs: {}, children: [], textContent: '', hidden: false, disabled: false,
      setAttribute(chave, valor) { this.attrs[chave] = valor; },
      replaceChildren() { this.children = []; }, append(...itens) { this.children.push(...itens); },
      addEventListener(nome, callback) { this[nome] = callback; } };
  }
  const seletores = new Map();
  const raiz = { dataset: { serieEndpoint: '/portal/administracao/logs/serie' },
    querySelector(seletor) { if (!seletores.has(seletor)) seletores.set(seletor, no()); return seletores.get(seletor); } };
  const original = globalThis.fetch;
  const chamadas = [];
  globalThis.fetch = (url, opcoes) => new Promise(resolve => chamadas.push({ url, opcoes, resolve }));
  const parametros = new URLSearchParams({ de: '2026-11-13T00:00:00Z', ate: '2026-11-13T14:20:00Z', busca: 'texto do diário' });
  const grafico = iniciarGrafico(raiz);
  const dados = { requisicoes: 0, serie: [] };
  const finalizar = async chamada => {
    chamada.resolve(new Response(JSON.stringify(dados), { headers: { 'Content-Type': 'application/json' } }));
    await new Promise(resolve => setImmediate(resolve));
  };
  try {
    grafico.atualizar(dados, parametros);
    const svg = raiz.querySelector('[data-ops-chart]');
    assert.equal(svg.hidden, false, 'A consulta não deve remover a área do gráfico do layout');
    grafico.atualizar(dados, parametros);
    assert.ok(chamadas[0].opcoes.signal.aborted);
    const url = new URL(chamadas[1].url, 'http://localhost');
    assert.equal(url.pathname, '/portal/administracao/logs/serie');
    assert.equal(url.searchParams.get('de'), '2026-11-13T13:20:00.000Z');
    assert.equal(url.searchParams.get('busca'), null);
    await finalizar(chamadas[1]);
    const periodo = raiz.querySelector('[data-ops-chart-period]');
    const texto = periodo.attrs['aria-label'];
    await finalizar(chamadas[0]);
    assert.equal(periodo.attrs['aria-label'], texto);
    const desenhoAnterior = [...svg.children];
    raiz.querySelector('[data-ops-chart-prev]').click();
    assert.equal(svg.hidden, false, 'A navegação deve manter o desenho anterior visível');
    assert.deepEqual(svg.children, desenhoAnterior, 'O desenho só deve ser substituído quando a resposta chegar');
    assert.equal(periodo.attrs['aria-label'], texto, 'O período visível continua correspondente ao desenho anterior');
    assert.equal(svg.attrs['aria-busy'], 'true');
    assert.equal(new URL(chamadas[2].url, 'http://localhost').searchParams.get('de'), '2026-11-13T12:20:00.000Z');
    assert.equal(parametros.get('de'), '2026-11-13T00:00:00Z');
    await finalizar(chamadas[2]);
    assert.equal(svg.attrs['aria-busy'], 'false');
    assert.equal(raiz.querySelector('[data-ops-chart-next]').disabled, false);
    const sincronizacao = grafico.atualizar(dados, parametros, { reiniciar: true });
    assert.equal(new URL(chamadas[3].url, 'http://localhost').searchParams.get('de'), '2026-11-13T13:20:00.000Z');
    await finalizar(chamadas[3]);
    await sincronizacao;
    const parametrosAtuais = new URLSearchParams(parametros);
    parametrosAtuais.set('ate', '2026-11-13T14:25:09.750Z');
    const renovacao = grafico.atualizar(dados, parametrosAtuais, { reiniciar: true });
    const consultaAtual = new URL(chamadas[4].url, 'http://localhost').searchParams;
    assert.equal(consultaAtual.get('de'), '2026-11-13T13:25:09.750Z');
    assert.equal(consultaAtual.get('ate'), '2026-11-13T14:25:09.750Z');
    await finalizar(chamadas[4]);
    await renovacao;
  } finally { grafico.cancelar(); globalThis.fetch = original; }
});

test('gráfico adapta largura e altura sem perder a hora consultada ou truncar picos', async t => {
  let redimensionar;
  let tamanho = { width: 288, height: 272 };
  const original = globalThis.ResizeObserver;
  globalThis.ResizeObserver = class {
    constructor(callback) { redimensionar = callback; }
    observe() {} disconnect() {}
  };
  t.after(() => {
    if (original === undefined) delete globalThis.ResizeObserver;
    else globalThis.ResizeObserver = original;
  });
  const documento = { createElement: tag => no(tag), createElementNS: (_, tag) => no(tag) };
  function no(tag) {
    return { tag, ownerDocument: documento, attrs: {}, children: [],
      setAttribute(chave, valor) { this.attrs[chave] = valor; },
      append(...filhos) { this.children.push(...filhos); },
      replaceChildren(...filhos) { this.children = filhos; },
      addEventListener() {}, getBoundingClientRect: () => tamanho };
  }
  const nos = new Map();
  const raiz = { querySelector(seletor) {
    if (!nos.has(seletor)) nos.set(seletor, no());
    return nos.get(seletor);
  } };
  const inicio = Date.parse('2026-11-19T15:00:00Z');
  const parametros = new URLSearchParams({ de: new Date(inicio).toISOString(), ate: new Date(inicio + 3_600_000).toISOString() });
  const serie = Array.from({ length: 24 }, (_, i) => ({ instante: new Date(inicio + i * 150_000).toISOString(), requisicoes: i === 12 ? 30 : 0, erros: i === 12 ? 2 : 0 }));
  const grafico = iniciarGrafico(raiz);
  try {
    // Período completo fornecido: uma nova chamada HTTP seria erro neste fixture.
    await grafico.atualizar({ requisicoes: 30, serie }, parametros);
    const svg = nos.get('[data-ops-chart]');
    assert.equal(svg.attrs.viewBox, '0 0 288 272');
    const linhas = svg.children.filter(n => n.tag === 'polyline');
    assert.equal(linhas.length, 2);
    for (const linha of linhas) {
      const pontos = linha.attrs.points.split(' ').map(p => p.split(',').map(Number));
      assert.equal(pontos.length, 24, 'zeros continuam incluídos nas séries');
      assert.ok(pontos.every(([x, y]) => x >= 30 && x <= 276 && y >= 12 && y <= 238));
    }
    assert.equal(svg.children.filter(n => n.tag === 'circle').length, 2, 'marcadores não se acumulam sobre o zero');
    assert.match(svg.attrs['aria-label'], /Escala de zero a 32/);
    const datas = nos.get('[data-ops-chart-period]').children.filter(n => n.tag === 'time');
    assert.deepEqual(datas.map(n => n.dateTime), [parametros.get('de'), parametros.get('ate')]);
    tamanho = { width: 640, height: 240 };
    redimensionar([{ contentRect: tamanho }]);
    assert.equal(svg.attrs.viewBox, '0 0 640 240');
    tamanho = { width: 640, height: 320 };
    redimensionar([{ contentRect: tamanho }]);
    assert.equal(svg.attrs.viewBox, '0 0 640 320', 'altura também atualiza sem buscar novos dados');
  } finally { grafico.encerrar(); }
});

test('tag Do dia acompanha o calendário local e não rotula outros períodos como hoje', () => {
  const agora = new Date(2026, 10, 13, 12, 30);
  const inicio = inicioDoDia(agora);
  assert.equal(inicio, '2026-11-13T00:00:00');
  assert.equal(rotuloPeriodo(inicio, dataLocal(agora), agora), 'Do dia');
  assert.equal(rotuloPeriodo('2026-11-12T00:00:00', dataLocal(agora), agora), 'Período selecionado');
  assert.equal(rotuloPeriodo('2026-11-13T10:00:00', dataLocal(agora), agora), 'Período selecionado');
  assert.equal(rotuloPeriodo('inválida', dataLocal(agora), agora), 'Período selecionado');
});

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

test('controle das métricas mantém grupos e indicação acessível sincronizados', () => {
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

function modalDeTeste() {
  const campo = { textContent: '', focus() {} };
  const botao = { disabled: false, addEventListener(nome, callback) { this[nome] = callback; } };
  const aviso = { textContent: '' };
  let selecionado;
  const documento = { defaultView: { navigator: {} },
    createRange: () => ({ selectNodeContents(no) { selecionado = no; } }),
    getSelection: () => ({ removeAllRanges() {}, addRange() {} }) };
  const dialogo = { ownerDocument: documento, open: false,
    querySelector: seletor => ({ '[data-ops-detail]': campo, '[data-ops-copy]': botao, '[data-ops-copy-status]': aviso })[seletor],
    addEventListener(nome, callback) { this[nome] = callback; },
    showModal() { this.open = true; } };
  return { dialogo, campo, botao, aviso, selecionado: () => selecionado };
}

test('atalho de topo aparece apenas perto do fim e acompanha mudanças de altura', () => {
  const eventos = {};
  let mudouAltura;
  const ambiente = { scrollY: 0, innerHeight: 800,
    addEventListener(nome, callback) { eventos[nome] = callback; },
    ResizeObserver: class { constructor(callback) { mudouAltura = callback; } observe() {} } };
  const criados = [];
  const documento = { scrollingElement: { scrollHeight: 3000 }, body: { append() {} },
    createElement() {
      const classes = new Set();
      const elemento = { setAttribute() {}, append() {}, addEventListener() {},
        classList: { toggle(nome, valor) { if (valor) classes.add(nome); else classes.delete(nome); }, contains: nome => classes.has(nome) } };
      criados.push(elemento);
      return elemento;
    } };
  iniciarVoltarAoTopo(documento, ambiente);
  const botao = criados[0];
  const visivel = () => botao.classList.contains('portal-back-top--visible');
  assert.equal(visivel(), false);
  ambiente.scrollY = 600;
  eventos.scroll();
  assert.equal(visivel(), false);
  ambiente.scrollY = 1960;
  eventos.scroll();
  assert.equal(visivel(), true);
  assert.equal(botao.tabIndex, 0);
  documento.scrollingElement.scrollHeight = 4000;
  mudouAltura();
  assert.equal(visivel(), false);
  assert.equal(botao.tabIndex, -1);
  ambiente.scrollY = 3200;
  eventos.resize();
  assert.equal(visivel(), true);
  ambiente.scrollY = 0;
  eventos.scroll();
  assert.equal(visivel(), false);
});

test('copiar log envia exatamente o texto exibido e confirma somente após sucesso', async () => {
  const modal = modalDeTeste();
  let conteudo;
  const detalhes = iniciarDetalhesLogs(modal.dialogo, { async writeText(texto) { conteudo = texto; } });
  detalhes.abrir({ id: 'teste', descricao: '<script>texto</script>' });
  const operacao = modal.botao.click();
  assert.equal(modal.aviso.textContent, '');
  assert.equal(modal.botao.disabled, true);
  await operacao;
  assert.equal(conteudo, modal.campo.textContent);
  assert.match(modal.aviso.textContent, /Log copiado/);
  assert.equal(modal.botao.disabled, false);
  assert.equal(modal.dialogo.open, true);
});

test('permissão de cópia negada seleciona o registro e orienta a cópia manual', async () => {
  const modal = modalDeTeste();
  iniciarDetalhesLogs(modal.dialogo, { async writeText() { throw new Error('NotAllowedError'); } }).abrir({ id: 'teste' });
  await modal.botao.click();
  assert.equal(modal.selecionado(), modal.campo);
  assert.match(modal.aviso.textContent, /Cópia automática indisponível/);
  assert.doesNotMatch(modal.aviso.textContent, /Log copiado/);
  assert.equal(modal.botao.disabled, false);
});

test('conclusão de cópia antiga não altera uma nova abertura do modal', async () => {
  const modal = modalDeTeste();
  let concluir;
  const detalhes = iniciarDetalhesLogs(modal.dialogo, { writeText: () => new Promise(resolve => { concluir = resolve; }) });
  detalhes.abrir({ id: 'anterior' });
  const operacao = modal.botao.click();
  modal.dialogo.open = false;
  modal.dialogo.close();
  detalhes.abrir({ id: 'atual' });
  concluir();
  await operacao;
  assert.equal(modal.campo.textContent, JSON.stringify({ id: 'atual' }, null, 2));
  assert.equal(modal.aviso.textContent, '');
  assert.equal(modal.botao.disabled, false);
});
