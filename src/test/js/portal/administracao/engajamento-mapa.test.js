/** Confere a ordem semanal e impede que visualizações sejam apresentadas como simultaneidade. */
import assert from 'node:assert/strict';
import test from 'node:test';
import { AMOSTRAS } from './fixtures/amostras.js';
import { desenharCalor } from '../../../../main/resources/static/js/portal/administracao/engajamento/graficos.js';
import { linhasCalor } from '../../../../main/resources/static/js/portal/administracao/engajamento/indicadores.js';

const amostra = AMOSTRAS.semana;

test('ordena domingo a sábado sem deslocar os picos de suas datas', () => {
  const linhas = linhasCalor(amostra);
  assert.deepEqual(linhas.map(linha => linha.dia), ['Dom · 29/11', 'Seg · 30/11', 'Ter · 01/12', 'Qua · 02/12', 'Qui · 03/12', 'Sex · 04/12', 'Sáb · 05/12']);
  assert.deepEqual(linhas[0].valores, [0, 2, 5, 6, 4, 2]);
  assert.deepEqual(linhas[4].valores, Array(6).fill(null));
  assert.equal(linhas[4].futuro, true);
  assert.ok(linhas.every(linha => linha.valores.length === 6 && linha.valores.every(valor => valor === null || Number.isInteger(valor) && valor >= 0)));
});

test('picos não são calculados pelas visualizações e a ordenação não altera a amostra', () => {
  const linhas = linhasCalor(amostra);
  const picosAntes = structuredClone(amostra.picosSimultaneos);
  assert.deepEqual(linhasCalor({ ...amostra, serie: [['2026-11-26', 999999]] }), linhas);
  linhas[0].valores[0] = 999;
  assert.deepEqual(amostra.picosSimultaneos, picosAntes);
});

test('ausência de medições preserva sete datas sem inventar medições iguais a zero', () => {
  const vazio = linhasCalor({ referencia: '2026-11-29', picosSimultaneos: [] });
  assert.equal(vazio.length, 7);
  assert.ok(vazio.every(linha => linha.valores.every(valor => valor === null)));
  const medido = linhasCalor({ referencia: '2026-11-29', picosSimultaneos: [{ data: '2026-11-29', valores: [0, 0, 0, 0, 0, 0] }] });
  assert.deepEqual(medido[0].valores, [0, 0, 0, 0, 0, 0]);
  assert.equal(medido[0].futuro, false);
});

test('quarta 09/12 é seguida por quinta 10/12 sem reaproveitar os picos de 03/12', () => {
  const picoAntigo = [9, 9, 9, 9, 9, 9];
  const dados = { referencia: '2026-12-09', picosSimultaneos: [
    { data: '2026-12-03', valores: picoAntigo },
    { data: '2026-12-09', valores: [0, 0, 1, 1, 0, 0] },
    { data: '2026-12-10', valores: picoAntigo },
  ] };
  const linhas = linhasCalor(dados);
  assert.deepEqual(linhas.map(l => l.dia), ['Dom · 06/12', 'Seg · 07/12', 'Ter · 08/12', 'Qua · 09/12', 'Qui · 10/12', 'Sex · 11/12', 'Sáb · 12/12']);
  assert.deepEqual(linhas[3].valores, [0, 0, 1, 1, 0, 0]);
  assert.deepEqual(linhas[4].valores, Array(6).fill(null));
  assert.equal(linhas[4].futuro, true);
  assert.deepEqual(linhasCalor({ ...dados, referencia: '2026-12-10' })[4].valores, picoAntigo);
});

test('a semana avança no domingo e mantém a sequência na virada do ano', () => {
  const domingo = linhasCalor({ referencia: '2026-12-13', picosSimultaneos: [{ data: '2026-12-06', valores: [9, 9, 9, 9, 9, 9] }] });
  assert.equal(domingo[0].dia, 'Dom · 13/12');
  assert.deepEqual(domingo[0].valores, Array(6).fill(null));
  const ano = linhasCalor({ referencia: '2027-01-01', picosSimultaneos: [] });
  assert.deepEqual(ano.map(l => l.dia), ['Dom · 27/12', 'Seg · 28/12', 'Ter · 29/12', 'Qua · 30/12', 'Qui · 31/12', 'Sex · 01/01', 'Sáb · 02/01']);
});

// A apresentação usa zero sem transformar ausência de coleta em uma medição real.
function mapaRenderizado(amostra) {
  function no() {
    return { children: [], attrs: {}, textContent: '',
      append(...filhos) { this.children.push(...filhos); },
      replaceChildren(...filhos) { this.children = filhos; },
      setAttribute(nome, valor) { this.attrs[nome] = valor; } };
  }
  const corpo = no();
  desenharCalor({ ownerDocument: { createElement: no }, querySelector: () => corpo }, amostra);
  return corpo.children;
}

test('células sem medição exibem zero, preservando o pico e a indicação acessível', () => {
  const dados = { referencia: '2026-12-03', picosSimultaneos: [{ data: '2026-12-03', valores: [null, 0, 2, null, 0, 1] }] };
  const antes = structuredClone(dados);
  const linhas = mapaRenderizado(dados);
  const celulas = linhas[4].children.slice(1);
  assert.match(linhas[5].children[1].title, /data futura/);
  assert.deepEqual(celulas.map(c => c.textContent), ['0', '0', '2', '0', '0', '1']);
  assert.match(celulas[0].attrs['aria-label'], /sem medição registrada/);
  assert.match(celulas[1].attrs['aria-label'], /0 sessões simultâneas/);
  assert.equal(celulas[0].title, celulas[0].attrs['aria-label']);
  assert.equal(celulas[2].className, 'engagement__heat-cell engagement__heat-cell--4');
  assert.deepEqual(dados, antes);
});

test('sem amostras o mapa conserva os dias consultados e todas as células mostram zero', () => {
  const linhas = mapaRenderizado({ referencia: '2026-12-05', serie: [['2026-11-29', 0], ['2026-11-30', 0]], picosSimultaneos: [] });
  assert.equal(linhas.length, 7);
  assert.ok(linhas.every(l => l.children.length === 7));
  const celulas = linhas.flatMap(l => l.children.slice(1));
  assert.ok(celulas.every(c => c.textContent === '0' && c.title.includes('sem medição registrada')));
});
