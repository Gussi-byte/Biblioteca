/** Confere identificação de versões e regras de exibição do aviso de novidades. */
import assert from "node:assert/strict";
import test from "node:test";

import {
  CHAVE_ULTIMA_VERSAO,
  deveExibirChangelog,
  registrarVisualizacao,
} from "../../../main/resources/static/js/compartilhado/componentes/changelog.js";

function criarArmazenamento() {
  const dados = new Map();
  return {
    getItem: (chave) => dados.get(chave) ?? null,
    setItem: (chave, valor) => dados.set(chave, valor),
  };
}

test("exibe cada versão somente uma vez no navegador", () => {
  const armazenamento = criarArmazenamento();

  assert.equal(deveExibirChangelog(armazenamento, "0.1.0"), true);
  assert.equal(registrarVisualizacao(armazenamento, "0.1.0"), true);
  assert.equal(
    armazenamento.getItem(CHAVE_ULTIMA_VERSAO),
    "0.1.0",
  );
  assert.equal(deveExibirChangelog(armazenamento, "0.1.0"), false);
  assert.equal(deveExibirChangelog(armazenamento, "0.3.0"), true);
});

test("não abre o changelog sem uma versão definida", () => {
  assert.equal(deveExibirChangelog(criarArmazenamento(), ""), false);
});

test("mostra a release 0.5.0 uma vez mesmo após registrar a versão anterior", () => {
  const armazenamento = criarArmazenamento();
  registrarVisualizacao(armazenamento, "0.4.3");
  assert.equal(deveExibirChangelog(armazenamento, "0.5.0"), true);
  registrarVisualizacao(armazenamento, "0.5.0");
  assert.equal(deveExibirChangelog(armazenamento, "0.5.0"), false);
});

test("primeiro acesso ao portal mostra novidades mesmo após visualização na biblioteca", () => {
  const armazenamento = criarArmazenamento();
  armazenamento.setItem("biblioteca.changelog.ultima-versao", "0.3.1");
  assert.equal(deveExibirChangelog(armazenamento, "0.3.1"), true);
  registrarVisualizacao(armazenamento, "0.3.1");
  assert.equal(deveExibirChangelog(armazenamento, "0.3.1"), false);
});
