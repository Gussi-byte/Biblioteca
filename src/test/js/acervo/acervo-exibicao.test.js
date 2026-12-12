/** Exercita seleção, filtros e estado visual com DOM simulado; não substitui inspeção no navegador. */
import assert from "node:assert/strict";
import test from "node:test";

import {
  contarFiltrosAtivos,
  formatarTipoObra,
  listarDadosPrincipais,
  listarDetalhesEdicao,
  montarIdentificadorEdicao,
  listarPaginasVisiveis,
  normalizarModoVisualizacao,
  resumirDisponibilidadeFisica,
} from "../../../main/resources/static/js/acervo/regras/regras-exibicao-acervo.js";

test("aceita os três modos e usa lista como padrão seguro", () => {
  assert.equal(normalizarModoVisualizacao("grade"), "grade");
  assert.equal(normalizarModoVisualizacao("compacta"), "compacta");
  assert.equal(normalizarModoVisualizacao("lista"), "lista");
  assert.equal(normalizarModoVisualizacao("desconhecida"), "lista");
});

test("conta somente filtros realmente preenchidos", () => {
  assert.equal(
    contarFiltrosAtivos({
      tipos: ["Livro", "Revista"],
      periodos: ["2020+"],
      categorias: ["Romance"],
    }),
    4,
  );
});

test("limita os atalhos da paginação sem esconder início e fim", () => {
  assert.deepEqual(listarPaginasVisiveis(5, 10), [1, 4, 5, 6, 10]);
  assert.deepEqual(listarPaginasVisiveis(1, 10), [1, 2, 3, 4, 10]);
  assert.deepEqual(listarPaginasVisiveis(1, 3), [1, 2, 3]);
});

test("traduz os tipos do domínio para português", () => {
  assert.equal(formatarTipoObra("LIVRO"), "Livro");
  assert.equal(formatarTipoObra("revista"), "Revista");
});

test("identifica edição e volume sem inventar dados ausentes", () => {
  assert.equal(
    montarIdentificadorEdicao({ edicao: "3º Edição", volume: "Vol. 4" }),
    "Edição: 3º · Vol. 4",
  );
  assert.equal(montarIdentificadorEdicao({}), "");
});

test("mantém páginas e CDU entre os dados principais", () => {
  assert.deepEqual(
    listarDadosPrincipais({
      tipo: "LIVRO",
      quantidadePaginas: 256,
      codigoCdu: "821.134.3(81)",
    }),
    [
      { campo: "tipo", valor: "Livro" },
      { campo: "paginas", valor: "256" },
      { campo: "cdu", valor: "821.134.3(81)" },
    ],
  );
});

test("oculta a caixa de edição quando os detalhes opcionais faltam", () => {
  assert.deepEqual(listarDetalhesEdicao({}), []);
  assert.deepEqual(
    listarDetalhesEdicao({ idioma: "Português", quantidadePaginas: 256 }),
    [{ campo: "idioma", valor: "Português" }],
  );
});

test("mantém a editora entre os detalhes da edição", () => {
  assert.deepEqual(
    listarDetalhesEdicao({
      editora: " Editora Nacional ",
    }),
    [{ campo: "editora", valor: "Editora Nacional" }],
  );
});

test("resume disponibilidade sem expor identificadores dos exemplares", () => {
  assert.deepEqual(
    resumirDisponibilidadeFisica({
      totalExemplares: 3,
      exemplaresDisponiveis: 2,
      podeReservar: true,
      localizacoes: [" Estante A ", "Estante A", "Prateleira 2"],
    }),
    {
      total: 3,
      disponiveis: 2,
      podeReservar: true,
      textoExemplares: "2 disponíveis",
      localizacoes: ["Estante A", "Prateleira 2"],
    },
  );
});
