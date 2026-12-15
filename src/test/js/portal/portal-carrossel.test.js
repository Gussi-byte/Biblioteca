/** Valida ordem, controles e estados do carrossel; a animação visual exige navegador. */
import assert from "node:assert/strict";
import test from "node:test";

import {
  configurarCarrosselHero,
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

test("trocas rápidas limpam saídas antigas e preservam ordem, contador e encerramento", () => {
  const elemento = (dataset = {}) => {
    const classes = new Set();
    const atributos = new Map();
    return Object.assign(new EventTarget(), {
      dataset,
      classList: {
        contains: (nome) => classes.has(nome),
        add: (nome) => classes.add(nome),
        remove: (nome) => classes.delete(nome),
      },
      setAttribute: (nome, valor) => atributos.set(nome, valor),
      getAttribute: (nome) => atributos.get(nome),
    });
  };
  const slides = Array.from({ length: 4 }, (_, indice) => elemento({ title: String(indice) }));
  slides[0].classList.add("is-active");
  const anterior = elemento();
  const proximo = elemento();
  const posicao = elemento();
  const raiz = Object.assign(elemento(), {
    querySelectorAll: () => slides,
    querySelector: (seletor) => ({
      "[data-hero-previous]": anterior,
      "[data-hero-next]": proximo,
      "[data-hero-position]": posicao,
    })[seletor] ?? null,
  });
  const intervalos = new Map();
  const esperas = new Map();
  let sequencia = 0;
  const ambiente = {
    document: Object.assign(new EventTarget(), { hidden: false }),
    setInterval: (acao) => { intervalos.set(++sequencia, acao); return sequencia; },
    clearInterval: (id) => intervalos.delete(id),
    setTimeout: (acao) => { esperas.set(++sequencia, acao); return sequencia; },
    clearTimeout: (id) => esperas.delete(id),
  };
  const encerrar = configurarCarrosselHero(raiz, ambiente);
  const verificar = (ativo, saindo, contador) => {
    assert.deepEqual(slides.map((slide) => slide.classList.contains("is-active")),
      slides.map((_, indice) => indice === ativo));
    assert.deepEqual(slides.map((slide) => slide.classList.contains("is-leaving")),
      slides.map((_, indice) => indice === saindo));
    assert.deepEqual(slides.map((slide) => slide.getAttribute("aria-hidden")),
      slides.map((_, indice) => String(indice !== ativo)));
    assert.equal(posicao.textContent, contador);
  };

  verificar(0, -1, "01 / 04");
  anterior.dispatchEvent(new Event("click"));
  verificar(3, 0, "04 / 04");
  proximo.dispatchEvent(new Event("click"));
  verificar(0, 3, "01 / 04");
  proximo.dispatchEvent(new Event("click"));
  verificar(1, 0, "02 / 04");
  proximo.dispatchEvent(new Event("click"));
  verificar(2, 1, "03 / 04");
  anterior.dispatchEvent(new Event("click"));
  verificar(1, 2, "02 / 04");
  assert.equal(esperas.size, 1);
  [...esperas.values()].forEach((acao) => acao());
  verificar(1, -1, "02 / 04");
  assert.equal(esperas.size, 0);
  [...intervalos.values()].forEach((acao) => acao());
  verificar(2, 1, "03 / 04");
  encerrar();
  verificar(2, -1, "03 / 04");
  assert.equal(intervalos.size, 0);
  assert.equal(esperas.size, 0);
  proximo.dispatchEvent(new Event("click"));
  verificar(2, -1, "03 / 04");
});
