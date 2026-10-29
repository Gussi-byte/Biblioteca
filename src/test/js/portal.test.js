import assert from "node:assert/strict";
import test from "node:test";

import {
  correspondeABusca,
  normalizarBusca,
  rotuloDetalhes,
} from "../../main/resources/static/js/portal/portal.js";

test("normaliza acentos e espaços na busca do portal", () => {
  assert.equal(
    normalizarBusca("  Biblioteca Dr. Cyléneo  "),
    "biblioteca dr. cyleneo",
  );
});

test("localiza biblioteca pública pelo nome sem exigir acentos", () => {
  assert.equal(
    correspondeABusca("Biblioteca Municipal Dr. Cyleneo", "municipal"),
    true,
  );
  assert.equal(
    correspondeABusca("Biblioteca Municipal Dr. Cyleneo", "tecnologia"),
    false,
  );
  assert.equal(correspondeABusca("Biblioteca Municipal", ""), true);
});

test("alterna o rótulo do painel de detalhes", () => {
  assert.equal(rotuloDetalhes(false), "Expandir");
  assert.equal(rotuloDetalhes(true), "Recolher");
});
