/** Simula navegação e abas e inspeciona contratos dos templates; não comprova renderização visual. */
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import test from "node:test";

import { rotuloDetalhes } from "../../../main/resources/static/js/portal/portal.js";
import { iniciarMenuPortal } from "../../../main/resources/static/js/portal/componentes/menu-portal.js";
import { iniciarAbasAdministracao } from "../../../main/resources/static/js/portal/componentes/abas-administracao.js";


test("abas administrativas alternam painéis locais com ARIA, foco e teclado", () => {
  const nomes = ['visao-geral', 'usuarios', 'bibliotecas', 'relatorios', 'engajamento'];
  const abas = nomes.map(nome => {
    const atributos = { 'aria-selected': nome === nomes[0] ? 'true' : 'false' };
    return { dataset: { adminTab: nome }, eventos: {}, focos: 0,
      setAttribute: (chave, valor) => { atributos[chave] = valor; },
      getAttribute: chave => atributos[chave],
      addEventListener(tipo, acao) { this.eventos[tipo] = acao; },
      focus() { this.focos++; } };
  });
  const paineis = nomes.map(nome => ({ dataset: { adminPanel: nome }, hidden: nome !== nomes[0],
    valorDoFiltro: '2020-02' }));
  const atalho = { dataset: { adminOpen: 'relatorios' },
    addEventListener(_, acao) { this.abrir = acao; } };
  const raiz = { querySelectorAll: seletor => seletor === '[data-admin-tab]' ? abas
    : seletor === '[data-admin-panel]' ? paineis : [atalho] };
  iniciarAbasAdministracao(raiz);
  abas[1].eventos.click();
  assert.deepEqual(paineis.map(p => p.hidden), [true, false, true, true, true]);
  assert.equal(abas[1].getAttribute('aria-selected'), 'true');
  assert.equal(abas[1].tabIndex, 0);
  assert.equal(abas[0].tabIndex, -1);
  let prevenidos = 0;
  const tecla = key => ({ key, preventDefault() { prevenidos++; } });
  abas[1].eventos.keydown(tecla('ArrowLeft'));
  assert.equal(abas[0].getAttribute('aria-selected'), 'true');
  assert.equal(abas[0].focos, 1);
  abas[0].eventos.keydown(tecla('ArrowLeft'));
  assert.equal(abas[4].getAttribute('aria-selected'), 'true');
  abas[4].eventos.keydown(tecla('Home'));
  assert.equal(abas[0].getAttribute('aria-selected'), 'true');
  abas[0].eventos.keydown(tecla('End'));
  assert.equal(abas[4].getAttribute('aria-selected'), 'true');
  atalho.abrir();
  assert.equal(abas[3].getAttribute('aria-selected'), 'true');
  assert.equal(abas[3].focos, 1);
  assert.equal(prevenidos, 4);
  assert.equal(paineis[0].valorDoFiltro, '2020-02');
  assert.equal(paineis.filter(p => !p.hidden).length, 1);
  assert.doesNotThrow(() => iniciarAbasAdministracao(null));
});

test("abas em preparação recebem foco explicativo sem abrir painéis por clique, teclado ou atalho", () => {
  const nomes = ['visao-geral', 'usuarios', 'bibliotecas', 'relatorios', 'logs', 'engajamento'];
  const indisponiveis = new Set(['usuarios', 'bibliotecas']);
  const abas = nomes.map(nome => {
    const atributos = { 'aria-selected': nome === 'usuarios' ? 'true' : 'false',
      'aria-disabled': String(indisponiveis.has(nome)) };
    return { dataset: { adminTab: nome }, eventos: {}, focos: 0,
      setAttribute: (chave, valor) => { atributos[chave] = valor; },
      getAttribute: chave => atributos[chave],
      addEventListener(tipo, acao) { this.eventos[tipo] = acao; },
      focus() { this.focos++; } };
  });
  const paineis = nomes.map(nome => ({ dataset: { adminPanel: nome }, hidden: true }));
  const atalho = { dataset: { adminOpen: 'usuarios' },
    addEventListener(_, acao) { this.abrir = acao; } };
  iniciarAbasAdministracao({ querySelectorAll: seletor => seletor === '[data-admin-tab]' ? abas
    : seletor === '[data-admin-panel]' ? paineis : [atalho] });
  const painelAtivo = () => paineis.filter(p => !p.hidden).map(p => p.dataset.adminPanel);
  assert.deepEqual(painelAtivo(), ['visao-geral'], 'seleção indisponível usa uma aba funcional');
  for (const nome of indisponiveis) {
    const aba = abas.find(a => a.dataset.adminTab === nome);
    aba.eventos.click();
    assert.equal(aba.getAttribute('aria-selected'), 'false');
    assert.deepEqual(painelAtivo(), ['visao-geral']);
  }
  atalho.abrir();
  assert.deepEqual(painelAtivo(), ['visao-geral']);
  const direita = { key: 'ArrowRight', preventDefault() {} };
  abas[0].eventos.keydown(direita);
  assert.equal(abas[1].focos, 1);
  assert.equal(abas[1].tabIndex, 0);
  assert.equal(abas.filter(a => a.tabIndex === 0).length, 1);
  assert.deepEqual(painelAtivo(), ['visao-geral']);
  abas[1].eventos.click(); // Enter/Espaço também acionam o clique nativo do botão.
  assert.deepEqual(painelAtivo(), ['visao-geral']);
  abas[1].eventos.keydown(direita);
  assert.equal(abas[2].focos, 1);
  abas[2].eventos.keydown(direita);
  assert.deepEqual(painelAtivo(), ['relatorios']);
  assert.equal(abas[3].getAttribute('aria-selected'), 'true');
  abas[4].eventos.click();
  assert.deepEqual(painelAtivo(), ['logs']);
  abas[5].eventos.click();
  assert.deepEqual(painelAtivo(), ['engajamento']);
});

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
    new URL(`../../../main/resources/templates/${nome}`, import.meta.url),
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
