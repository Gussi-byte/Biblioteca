/** Valida a apresentação do acervo e a seleção de imagens sem iniciar o servidor. */
import assert from "node:assert/strict";
import test from "node:test";

import {
  abrirSecaoExclusiva,
  calcularRolagemDaSecao,
  extrairNomes,
  normalizarCategorias,
  validarArquivoCapa,
} from "../../../main/resources/static/js/acervo/regras/regras-obras.js";

test("extrai nomes de objetos, textos e valores alternativos", () => {
  assert.deepEqual(
    extrairNomes([{ nome: "Machado de Assis" }, "José de Alencar"]),
    ["Machado de Assis", "José de Alencar"],
  );
  assert.deepEqual(extrairNomes(null, "Clarice Lispector, Lima Barreto"), [
    "Clarice Lispector",
    "Lima Barreto",
  ]);
});

test("normaliza categorias sem vazios ou duplicidades", () => {
  assert.deepEqual(
    normalizarCategorias(["Romance", " Romance ", "", "Literatura"]),
    ["Romance", "Literatura"],
  );
});

test("mantem somente a secao escolhida aberta", () => {
  const secoes = [{ open: true }, { open: false }, { open: true }];

  abrirSecaoExclusiva(secoes, secoes[1]);

  assert.deepEqual(
    secoes.map((secao) => secao.open),
    [false, true, false],
  );
});

test("calcula a rolagem para revelar o final da secao aberta", () => {
  assert.equal(
    calcularRolagemDaSecao({
      rolagemAtual: 100,
      topoVisivel: 200,
      baseVisivel: 700,
      topoSecao: 400,
      baseSecao: 950,
    }),
    350,
  );
});

test("calcula a rolagem para uma secao acima da area visivel", () => {
  assert.equal(
    calcularRolagemDaSecao({
      rolagemAtual: 500,
      topoVisivel: 200,
      baseVisivel: 700,
      topoSecao: 50,
      baseSecao: 400,
    }),
    350,
  );
});

test("aceita somente imagens dentro do limite de tamanho", () => {
  assert.deepEqual(validarArquivoCapa({ type: "image/png", size: 1024 }), {
    valido: true,
  });
  assert.equal(
    validarArquivoCapa({ type: "application/pdf", size: 1024 }).motivo,
    "tipo",
  );
  assert.equal(
    validarArquivoCapa({ type: "image/jpeg", size: 6 * 1024 * 1024 }).motivo,
    "tamanho",
  );
});
