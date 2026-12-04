/** Confere a ordem semanal e impede que visualizações sejam apresentadas como simultaneidade. */
import assert from 'node:assert/strict';
import test from 'node:test';
import { AMOSTRAS } from './fixtures/amostras.js';
import { desenharCalor } from '../../../../main/resources/static/js/portal/administracao/engajamento/graficos.js';
import { linhasCalor } from '../../../../main/resources/static/js/portal/administracao/engajamento/indicadores.js';

const amostra = AMOSTRAS.semana;

test('ordena domingo a sábado sem deslocar os picos de suas datas', () => {
  const linhas = linhasCalor(amostra);
  assert.deepEqual(linhas.map(linha => linha.dia), ['Dom · 29/11', 'Seg · 30/11', 'Ter · 01/12', 'Qua · 02/12', 'Qui · 26/11', 'Sex · 27/11', 'Sáb · 28/11']);
  assert.deepEqual(linhas[0].valores, [0, 2, 5, 6, 4, 2]);
  assert.deepEqual(linhas[4].valores, amostra.picosSimultaneos[0].valores);
  assert.ok(linhas.every(linha => linha.valores.length === 6 && linha.valores.every(valor => Number.isInteger(valor) && valor >= 0)));
});

test('picos não são calculados pelas visualizações e a ordenação não altera a amostra', () => {
  const linhas = linhasCalor(amostra);
  const picosAntes = structuredClone(amostra.picosSimultaneos);
  assert.deepEqual(linhasCalor({ ...amostra, serie: [['2026-11-26', 999999]] }), linhas);
  linhas[0].valores[0] = 999;
  assert.deepEqual(amostra.picosSimultaneos, picosAntes);
});

test('ausência de medições é diferente de picos realmente iguais a zero', () => {
  assert.deepEqual(linhasCalor({ serie: amostra.serie }), []);
  assert.deepEqual(linhasCalor({ picosSimultaneos: [] }), []);
  assert.deepEqual(linhasCalor({ picosSimultaneos: [{ data: '2026-11-29', valores: [0, 0, 0, 0, 0, 0] }] }), [{ dia: 'Dom · 29/11', valores: [0, 0, 0, 0, 0, 0] }]);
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
  const dados = { picosSimultaneos: [{ data: '2026-12-03', valores: [null, 0, 2, null, 0, 1] }] };
  const antes = structuredClone(dados);
  const celulas = mapaRenderizado(dados)[0].children.slice(1);
  assert.deepEqual(celulas.map(c => c.textContent), ['0', '0', '2', '0', '0', '1']);
  assert.match(celulas[0].attrs['aria-label'], /sem medição registrada/);
  assert.match(celulas[1].attrs['aria-label'], /0 sessões simultâneas/);
  assert.equal(celulas[0].title, celulas[0].attrs['aria-label']);
  assert.equal(celulas[2].className, 'engagement__heat-cell engagement__heat-cell--4');
  assert.deepEqual(dados, antes);
});

test('sem amostras o mapa conserva os dias consultados e todas as células mostram zero', () => {
  const linhas = mapaRenderizado({ serie: [['2026-11-29', 0], ['2026-11-30', 0]], picosSimultaneos: [] });
  assert.equal(linhas.length, 2);
  assert.ok(linhas.every(l => l.children.length === 7));
  const celulas = linhas.flatMap(l => l.children.slice(1));
  assert.ok(celulas.every(c => c.textContent === '0' && c.title.includes('sem medição registrada')));
});
