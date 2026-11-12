import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import test from "node:test";

import { rotuloDetalhes } from "../../main/resources/static/js/portal/portal.js";
import { iniciarMenuPortal } from "../../main/resources/static/js/portal/componentes/menu-portal.js";

test("menu mobile mantém foco, ARIA e rolagem consistentes ao fechar ou mudar para desktop", () => {
  const eventos = {};
  const classes = new Set();
  let abrir;
  let fechar;
  let aoRedimensionar;
  let abrirConta;
  let focosPerfil = 0;
  let focos = 0;
  let expandido = "false";
  const desktop = { matches: false, addEventListener: (_, acao) => { aoRedimensionar = acao; } };
  const perfil = { open: true, querySelector: () => ({ focus: () => { focosPerfil += 1; } }) };
  const botao = { addEventListener: (_, acao) => { abrir = acao; },
    setAttribute: (_, valor) => { expandido = valor; }, focus: () => { focos += 1; } };
  const menu = { open: false,
    querySelectorAll: () => [],
    querySelector: (seletor) => ({ addEventListener: (_, acao) => {
      if (seletor === "[data-portal-account]") abrirConta = acao;
      else fechar = acao;
    } }),
    addEventListener: (nome, acao) => { eventos[nome] = acao; },
    showModal: () => { menu.open = true; },
    close: () => { menu.open = false; eventos.close(); } };
  const raiz = { body: { classList: { add: (nome) => classes.add(nome), remove: (nome) => classes.delete(nome) } },
    querySelector: (seletor) => seletor === "[data-portal-menu]" ? menu
      : seletor === "[data-portal-menu-toggle]" ? botao : perfil };
  iniciarMenuPortal(raiz, { matchMedia: () => desktop });
  abrir();
  assert.equal(menu.open, true);
  assert.equal(perfil.open, false);
  assert.equal(expandido, "true");
  assert.equal(classes.has("portal-menu-open"), true);
  fechar();
  assert.equal(expandido, "false");
  assert.equal(classes.size, 0);
  assert.equal(focos, 1);
  abrir();
  eventos.click({ target: { closest: () => ({}) } });
  assert.equal(menu.open, false);
  abrir();
  desktop.matches = true;
  aoRedimensionar();
  assert.equal(menu.open, false);
  assert.equal(classes.size, 0);
  assert.equal(focos, 2);
  abrir();
  assert.equal(menu.open, false);
  desktop.matches = false;
  abrir();
  abrirConta();
  assert.equal(menu.open, false);
  assert.equal(perfil.open, true);
  assert.equal(focosPerfil, 1);
  assert.equal(classes.size, 0);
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
  const barraLateralPerfil = template(
    "biblioteca/usuario/perfil/partes/barra-lateral.html",
  );

  assert.doesNotMatch(header, /th:href="@\{\/\}"/);
  assert.match(header, /th:href="@\{\/inicio\}"/);
  assert.match(header, /th:href="@\{\/inicio#servicos\}"/);
  assert.match(sidebar, /th:href="@\{\/inicio\}"/);
  assert.match(barraLateralPerfil, /th:href="@\{\/inicio\}"/);
});
