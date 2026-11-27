/** Valida a ordem e o movimento do carrossel sem depender da animação de um navegador. */
import assert from "node:assert/strict";
import test from "node:test";

import {
  indiceSlideAnterior,
  proximoIndiceSlide,
  rotuloControleCarrossel,
} from "../../../main/resources/static/js/portal/carrossel-hero.js";

test("avanca e reinicia o ciclo visual do hero", () => {
  assert.equal(proximoIndiceSlide(0, 4), 1);
  assert.equal(proximoIndiceSlide(3, 4), 0);
  assert.equal(proximoIndiceSlide(0, 0), 0);
});

test("retrocede e reinicia o ciclo visual do hero", () => {
  assert.equal(indiceSlideAnterior(3, 4), 2);
  assert.equal(indiceSlideAnterior(0, 4), 3);
  assert.equal(indiceSlideAnterior(0, 0), 0);
});

test("informa a ação disponível no controle de reprodução", () => {
  assert.equal(rotuloControleCarrossel(false), "Pausar animação");
  assert.equal(rotuloControleCarrossel(true), "Reproduzir animação");
});
