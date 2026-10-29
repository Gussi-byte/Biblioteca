import assert from "node:assert/strict";
import test from "node:test";

import {
  CHAVE_ULTIMA_VERSAO,
  deveExibirChangelog,
  registrarVisualizacao,
} from "../../main/resources/static/js/compartilhado/componentes/changelog.js";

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
