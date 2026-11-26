/** Simula rolagem e altura da página para conferir quando o atalho deve aparecer. */
import assert from 'node:assert/strict';
import test from 'node:test';
import { iniciarVoltarAoTopo } from '../../../../main/resources/static/js/portal/componentes/voltar-ao-topo.js';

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
