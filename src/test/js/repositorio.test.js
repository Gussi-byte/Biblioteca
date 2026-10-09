import assert from "node:assert/strict";
import test from "node:test";

import {
  extrairNomes,
  normalizarCategorias,
  validarArquivoCapa,
} from "../../main/resources/static/js/funcionalidades/repositorio/regras-formulario-obra.js";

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

test("aceita somente imagens dentro do limite de tamanho", () => {
  assert.deepEqual(
    validarArquivoCapa({ type: "image/png", size: 1024 }),
    { valido: true },
  );
  assert.equal(
    validarArquivoCapa({ type: "application/pdf", size: 1024 }).motivo,
    "tipo",
  );
  assert.equal(
    validarArquivoCapa({ type: "image/jpeg", size: 6 * 1024 * 1024 }).motivo,
    "tamanho",
  );
});
