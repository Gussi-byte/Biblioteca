/** Simula os recursos do dispositivo para conferir compartilhamento e alternativa de cópia. */
import assert from "node:assert/strict";
import test from "node:test";

import { compartilharOuCopiar } from "../../../main/resources/static/js/compartilhado/utilitarios/compartilhamento.js";

const dados = {
  title: "Dom Casmurro",
  text: "Confira esta obra",
  url: "https://biblioteca.example/estante/7",
};

test("prioriza o compartilhamento nativo quando disponível", async () => {
  let recebido;

  const resultado = await compartilharOuCopiar(dados, {
    compartilhar: async (valor) => {
      recebido = valor;
    },
    copiar: async () => assert.fail("não deveria copiar o link"),
  });

  assert.equal(resultado, "compartilhado");
  assert.deepEqual(recebido, dados);
});

test("copia o link quando o compartilhamento nativo não existe", async () => {
  let linkCopiado;

  const resultado = await compartilharOuCopiar(dados, {
    copiar: async (valor) => {
      linkCopiado = valor;
    },
  });

  assert.equal(resultado, "copiado");
  assert.equal(linkCopiado, dados.url);
});
