/** Confere filtros, paginação e mudança de visualização; o DOM responsivo é simulado. */
import assert from "node:assert/strict";
import test from "node:test";
import { filtrarBibliotecas, paginarBibliotecas } from "../../../main/resources/static/js/portal/regras/filtros-galeria.js";
import { iniciarFiltrosResponsivos } from "../../../main/resources/static/js/portal/componentes/filtros-responsivos-galeria.js";
import { iniciarExibicaoGaleria } from "../../../main/resources/static/js/portal/componentes/exibicao-galeria.js";

test("filtros mobile movem os mesmos campos e preservam valores ao voltar ao desktop", () => {
  let mudarViewport;
  let cliqueAbrir;
  let cliqueFechar;
  let focos = 0;
  const eventos = {};
  const mobile = { matches: true, addEventListener: (_, acao) => { mudarViewport = acao; } };
  const origem = { append: (campos) => { campos.parentElement = origem; } };
  const destino = { append: (campos) => { campos.parentElement = destino; } };
  const campos = { parentElement: origem, cidade: "Pires do Rio", periodo: "noturno" };
  const busca = { placeholder: "Nome, cidade ou endereço", dataset: { galleryMobilePlaceholder: "Busque aqui..." },
    getAttribute: () => "Nome, cidade ou endereço" };
  const abrir = { hidden: true, expanded: "false", focus: () => { focos += 1; },
    setAttribute: (_, valor) => { abrir.expanded = valor; },
    addEventListener: (_, acao) => { cliqueAbrir = acao; } };
  const dialogo = { open: false, querySelector: () => destino,
    querySelectorAll: () => [{ addEventListener: (_, acao) => { cliqueFechar = acao; } }],
    addEventListener: (nome, acao) => { eventos[nome] = acao; },
    showModal: () => { dialogo.open = true; },
    close: () => { dialogo.open = false; eventos.close(); } };
  iniciarFiltrosResponsivos({ querySelector: (seletor) => seletor === "[data-gallery-advanced]" ? campos
    : seletor === "[data-gallery-filter-dialog]" ? dialogo
    : seletor === "[data-gallery-term]" ? busca : abrir }, { matchMedia: () => mobile });
  assert.equal(campos.parentElement, destino);
  assert.equal(abrir.hidden, false);
  assert.equal(origem.hidden, true);
  assert.equal(busca.placeholder, "Busque aqui...");
  cliqueAbrir();
  assert.equal(dialogo.open, true);
  assert.equal(abrir.expanded, "true");
  cliqueFechar();
  assert.equal(abrir.expanded, "false");
  assert.equal(focos, 1);
  cliqueAbrir();
  mobile.matches = false;
  mudarViewport();
  assert.equal(campos.parentElement, origem);
  assert.equal(campos.periodo, "noturno");
  assert.equal(campos.cidade, "Pires do Rio");
  assert.equal(dialogo.open, false);
  assert.equal(abrir.hidden, true);
  assert.equal(origem.hidden, false);
  assert.equal(busca.placeholder, "Nome, cidade ou endereço");
  assert.equal(focos, 1);
  mobile.matches = true;
  mudarViewport();
  assert.equal(campos.parentElement, destino);
  assert.equal(campos.periodo, "noturno");
  assert.equal(campos.cidade, "Pires do Rio");
});

test("interruptor alterna layout, estado acessível e dica da próxima ação", () => {
  const grade = { dataset: {} };
  const botao = {
    atributos: {},
    setAttribute(nome, valor) { this.atributos[nome] = valor; },
    addEventListener(_, acao) { this.clicar = acao; },
  };
  iniciarExibicaoGaleria({ querySelector: seletor => seletor === "[data-gallery-grid]" ? grade : botao });
  assert.equal(grade.dataset.layout, "completo");
  assert.equal(botao.atributos["aria-checked"], "false");
  assert.equal(botao.title, "Usar exibição compacta");
  botao.clicar();
  assert.equal(grade.dataset.layout, "compacto");
  assert.equal(botao.atributos["aria-checked"], "true");
  assert.equal(botao.title, "Usar exibição completa");
  botao.clicar();
  assert.equal(grade.dataset.layout, "completo");
  assert.equal(botao.atributos["aria-checked"], "false");
});

const bibliotecas = [
  { nome: "Municipal", cidade: "Pires do Rio", descricao: "Leitura e cultura", localizacao: "Rua das Flores, Centro" },
  { nome: "Acervo São José", cidade: "Orizona", localizacao: "Praça São José, Centro" },
  { nome: "Biblioteca Cultural", cidade: null, descricao: null },
];

test("busca nome e localização sem diferenciar acentos ou caixa", () => {
  assert.equal(filtrarBibliotecas(bibliotecas, { termo: "sao JOSE" })[0].nome, "Acervo São José");
  assert.equal(filtrarBibliotecas(bibliotecas, { termo: "pires cultura" })[0].nome, "Municipal");
  assert.equal(filtrarBibliotecas(bibliotecas, { termo: "centro" })[0].cidade, "Orizona");
});
test("combina cidade com endereço na busca principal sem alterar a coleção", () => {
  assert.equal(filtrarBibliotecas(bibliotecas, { cidade: "Pires do Rio", termo: "CENTRO" }).length, 1);
  assert.equal(filtrarBibliotecas(bibliotecas, { termo: "sao jose" })[0].cidade, "Orizona");
  assert.equal(filtrarBibliotecas(bibliotecas, { cidade: "Pires do Rio", termo: "Inexistente" }).length, 0);
  assert.equal(filtrarBibliotecas(bibliotecas, { cidade: "Cidade inexistente" }).length, 0);
  assert.equal(bibliotecas.length, 3);
  assert.equal(bibliotecas[0].nome, "Municipal");
});
test("ordena por nome nos dois sentidos e aceita dados opcionais ausentes", () => {
  assert.deepEqual(filtrarBibliotecas(bibliotecas).map((item) => item.nome), ["Acervo São José", "Biblioteca Cultural", "Municipal"]);
  assert.deepEqual(filtrarBibliotecas(bibliotecas, { ordem: "nome-desc" }).map((item) => item.nome), ["Municipal", "Biblioteca Cultural", "Acervo São José"]);
  assert.equal(filtrarBibliotecas(bibliotecas, { termo: "cultural" }).length, 1);
  assert.equal(filtrarBibliotecas(bibliotecas, { termo: "Centro" }).length, 2);
});
test("pagina os resultados e corrige páginas fora do intervalo", () => {
  assert.equal(paginarBibliotecas(bibliotecas, 2, 2).itens.length, 1);
  assert.equal(paginarBibliotecas(bibliotecas, 100, 2).pagina, 2);
  assert.equal(paginarBibliotecas(bibliotecas, -1).pagina, 1);
  assert.equal(paginarBibliotecas([], 1).totalPaginas, 1);
  assert.deepEqual(paginarBibliotecas([], 1).itens, []);
});

test("limita a galeria a 12 bibliotecas por página e reajusta a página após filtrar", () => {
  const lista = Array.from({ length: 25 }, (_, indice) => ({
    nome: `Biblioteca ${indice + 1}`, cidade: indice < 5 ? "Pires do Rio" : "Orizona",
  }));
  const primeira = paginarBibliotecas(lista);
  const segunda = paginarBibliotecas(lista, 2);
  const ultima = paginarBibliotecas(lista, 3);
  assert.equal(primeira.itens.length, 12);
  assert.equal(primeira.totalPaginas, 3);
  assert.equal(segunda.itens.length, 12);
  assert.equal(segunda.itens[0], lista[12]);
  assert.deepEqual(ultima.itens, [lista[24]]);
  assert.equal(paginarBibliotecas(lista, 1, 0).itens.length, 12);
  const filtrada = paginarBibliotecas(filtrarBibliotecas(lista, { cidade: "Pires do Rio" }), 3);
  assert.equal(filtrada.pagina, 1);
  assert.equal(filtrada.totalPaginas, 1);
  assert.equal(filtrada.itens.length, 5);
});
