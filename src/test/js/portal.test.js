import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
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

test("mantém a navegação institucional dentro da biblioteca selecionada", () => {
  const template = (nome) => readFileSync(
    new URL(`../../main/resources/templates/${nome}`, import.meta.url),
    "utf8",
  );
  const header = template("fragments/header.html");
  const sidebar = template("fragments/sidebar.html");
  const barraLateralPerfil = template("perfil/partes/barra-lateral.html");

  assert.doesNotMatch(header, /th:href="@\{\/\}"/);
  assert.match(header, /th:href="@\{\/inicio\}"/);
  assert.match(header, /th:href="@\{\/inicio#servicos\}"/);
  assert.match(sidebar, /th:href="@\{\/inicio\}"/);
  assert.match(barraLateralPerfil, /th:href="@\{\/inicio\}"/);
});
