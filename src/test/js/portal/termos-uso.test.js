/** Confere abertura, fechamento e fallback da consulta sem transformar leitura em aceite. */
import assert from "node:assert/strict";
import test from "node:test";
import { iniciarTermosUso } from "../../../main/resources/static/js/portal/componentes/termos-uso.js";

function pagina({ suportaDialogo = true, possuiDocumento = true } = {}) {
  let foco = null;
  const classes = new Set();
  const corpo = { scrollTop: 50 };
  const titulo = { focus: () => { foco = "titulo"; } };
  const eventosFechar = {};
  const fechar = { hidden: true, addEventListener: (nome, funcao) => { eventosFechar[nome] = funcao; } };
  const documento = { before: () => {}, querySelector: (seletor) =>
    seletor === "[data-terms-close]" ? fechar : seletor === ".portal-terms__body" ? corpo : titulo };
  const eventosDialogo = {};
  const dialogo = { open: false, setAttribute: () => {}, append: () => {},
    addEventListener: (nome, funcao) => { eventosDialogo[nome] = funcao; },
    close() { this.open = false; eventosDialogo.close(); } };
  if (suportaDialogo) dialogo.showModal = () => { dialogo.open = true; };
  const atalhos = ["cadastro", "faq"].map(id => ({
    atributos: {}, eventos: {}, setAttribute(nome, valor) { this.atributos[nome] = valor; },
    addEventListener(nome, funcao) { this.eventos[nome] = funcao; }, focus: () => { foco = id; }
  }));
  const raiz = { querySelector: () => possuiDocumento ? documento : null,
    querySelectorAll: () => atalhos, createElement: () => dialogo,
    body: { classList: { add: nome => classes.add(nome), remove: nome => classes.delete(nome) } } };
  let navegacaoImpedida = false;
  return { raiz, atalhos, dialogo, corpo, fechar, classes, eventosFechar,
    foco: () => foco, click: (indice = 0) => {
      atalhos[indice].eventos.click({ preventDefault: () => { navegacaoImpedida = true; } });
    }, navegacaoImpedida: () => navegacaoImpedida };
}

test("não abre automaticamente nem inicializa duas vezes o mesmo documento", () => {
  const tela = pagina();
  assert.equal(iniciarTermosUso(tela.raiz), true);
  assert.equal(tela.dialogo.open, false);
  assert.equal(iniciarTermosUso(tela.raiz), false);
});

test("abrir pela consulta leva o foco ao título e bloqueia somente a rolagem de fundo", () => {
  const tela = pagina();
  iniciarTermosUso(tela.raiz);
  tela.click();
  assert.equal(tela.dialogo.open, true);
  assert.equal(tela.corpo.scrollTop, 0);
  assert.equal(tela.foco(), "titulo");
  assert.equal(tela.atalhos[0].atributos["aria-expanded"], "true");
  assert.equal(tela.atalhos[0].atributos["aria-haspopup"], "dialog");
  assert.equal(tela.navegacaoImpedida(), true);
});

test("fechar libera a rolagem e devolve o foco ao atalho que iniciou a leitura", () => {
  const tela = pagina();
  iniciarTermosUso(tela.raiz);
  tela.click(1);
  assert.equal(tela.fechar.hidden, false);
  tela.eventosFechar.click();
  assert.equal(tela.dialogo.open, false);
  assert.equal(tela.foco(), "faq");
  assert.equal(tela.classes.size, 0);
  assert.ok(tela.atalhos.every(a => a.atributos["aria-expanded"] === "false"));
});

test("sem dialog nativo preserva o link e o documento para leitura na página", () => {
  const tela = pagina({ suportaDialogo: false });
  assert.equal(iniciarTermosUso(tela.raiz), false);
  assert.deepEqual(tela.atalhos[0].eventos, {});
  assert.equal(tela.fechar.hidden, true);
});

test("páginas sem documento não sofrem alterações", () => {
  assert.equal(iniciarTermosUso(pagina({ possuiDocumento: false }).raiz), false);
});
