/** Simula respostas fora de ordem e redimensionamento para conferir a estabilidade do gráfico. */
import assert from 'node:assert/strict';
import test from 'node:test';
import { iniciarGrafico } from '../../../../../main/resources/static/js/portal/administracao/logs/grafico.js';

test('gráfico cancela respostas antigas e navega sem alterar o filtro do diário', async () => {
  // Guarda os nós e as requisições para observar o desenho e controlar a ordem das respostas.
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
    // A consulta cancelada não pode trocar o período que já foi exibido.
    await finalizar(chamadas[0]);
    assert.equal(periodo.attrs['aria-label'], texto);
    const desenhoAnterior = [...svg.children];
    // Enquanto a nova hora carrega, mantém o desenho anterior para evitar tremedeira.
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
  // Simula uma tela estreita e depois muda suas dimensões sem fazer uma nova consulta.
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
    // Confere os pontos e seus limites, inclusive os intervalos sem requisições.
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
