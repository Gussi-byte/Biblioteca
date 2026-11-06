import assert from "node:assert/strict";
import test from "node:test";
import { filtrarBibliotecas, paginarBibliotecas } from "../../main/resources/static/js/portal/regras/filtros-galeria.js";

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
test("combina cidade e bairro ou endereço sem alterar a coleção", () => {
  assert.equal(filtrarBibliotecas(bibliotecas, { cidade: "Pires do Rio", bairro: "CENTRO" }).length, 1);
  assert.equal(filtrarBibliotecas(bibliotecas, { bairro: "sao jose" })[0].cidade, "Orizona");
  assert.equal(filtrarBibliotecas(bibliotecas, { cidade: "Pires do Rio", bairro: "Inexistente" }).length, 0);
  assert.equal(filtrarBibliotecas(bibliotecas, { cidade: "Cidade inexistente" }).length, 0);
  assert.equal(bibliotecas.length, 3);
  assert.equal(bibliotecas[0].nome, "Municipal");
});
test("ordena por nome nos dois sentidos e aceita dados opcionais ausentes", () => {
  assert.deepEqual(filtrarBibliotecas(bibliotecas).map((item) => item.nome), ["Acervo São José", "Biblioteca Cultural", "Municipal"]);
  assert.deepEqual(filtrarBibliotecas(bibliotecas, { ordem: "nome-desc" }).map((item) => item.nome), ["Municipal", "Biblioteca Cultural", "Acervo São José"]);
  assert.equal(filtrarBibliotecas(bibliotecas, { termo: "cultural" }).length, 1);
  assert.equal(filtrarBibliotecas(bibliotecas, { bairro: "Centro" }).length, 2);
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
