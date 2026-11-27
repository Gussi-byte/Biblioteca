/** Exercita seleção, filtros e estado visual com DOM simulado; não substitui inspeção no navegador. */
import assert from "node:assert/strict";
import test from "node:test";

import {
  calcularPaginacao,
  contarFiltrosAtivos,
  filtrarObras,
  formatarTipoObra,
  listarDadosPrincipais,
  listarDetalhesEdicao,
  listarCategoriasDisponiveis,
  montarIdentificadorEdicao,
  listarPaginasVisiveis,
  normalizarModoVisualizacao,
  ordenarObras,
  resumirDisponibilidadeFisica,
} from "../../../main/resources/static/js/acervo/regras/regras-exibicao-acervo.js";

test("calcula os recortes e corrige páginas fora do intervalo", () => {
  assert.deepEqual(calcularPaginacao(10, 4, 2), {
    paginaAtual: 2,
    totalPaginas: 3,
    inicio: 4,
    fim: 8,
  });
  assert.deepEqual(calcularPaginacao(3, 4, 9), {
    paginaAtual: 1,
    totalPaginas: 1,
    inicio: 0,
    fim: 3,
  });
});

test("aceita os três modos e usa lista como padrão seguro", () => {
  assert.equal(normalizarModoVisualizacao("grade"), "grade");
  assert.equal(normalizarModoVisualizacao("compacta"), "compacta");
  assert.equal(normalizarModoVisualizacao("lista"), "lista");
  assert.equal(normalizarModoVisualizacao("desconhecida"), "lista");
});

test("separa a busca por assunto dos filtros de tipo, gênero e período", () => {
  const obras = [
    {
      id: 1,
      titulo: "História do Brasil",
      autor: "Autora Um",
      tipo: "Livro",
      ano: 2022,
      categorias: ["Histórico"],
    },
    {
      id: 2,
      titulo: "Revista de Ciências",
      autor: "Autor Dois",
      tipo: "Revista",
      ano: 2018,
      categorias: ["Acadêmico"],
    },
  ];

  assert.deepEqual(
    filtrarObras(obras, {
      tipos: ["Livro"],
      periodos: ["2020+"],
    }).map((obra) => obra.id),
    [1],
  );
  assert.deepEqual(
    filtrarObras(obras, {
      termo: "historico",
      tipoBusca: "assunto",
    }).map((obra) => obra.id),
    [1],
  );
  assert.deepEqual(
    filtrarObras(obras, {
      tipos: ["Livro"],
      periodos: ["2010-2019"],
    }),
    [],
  );
  assert.deepEqual(
    filtrarObras(obras, {
      categorias: ["academico"],
    }).map((obra) => obra.id),
    [2],
  );
});

test("lista categorias atuais em ordem e conta cada obra uma única vez", () => {
  assert.deepEqual(
    listarCategoriasDisponiveis([
      { categorias: ["Romance", " romance ", "Clássico"] },
      { categorias: ["Acadêmico", "Romance"] },
      { categorias: [] },
    ]),
    [
      { nome: "Acadêmico", quantidade: 1 },
      { nome: "Clássico", quantidade: 1 },
      { nome: "Romance", quantidade: 2 },
    ],
  );
});

test("ordena cópias por título, autor e ano sem alterar a coleção", () => {
  const obras = [
    { id: 1, titulo: "Zoologia", autor: "Ana", ano: 2018 },
    { id: 2, titulo: "Álgebra", autor: "Carlos", ano: 2024 },
    { id: 3, titulo: "Brasil", autor: "Bruno", ano: null },
  ];

  assert.deepEqual(
    ordenarObras(obras, "titulo").map((obra) => obra.id),
    [2, 3, 1],
  );
  assert.deepEqual(
    ordenarObras(obras, "autor").map((obra) => obra.id),
    [1, 3, 2],
  );
  assert.deepEqual(
    ordenarObras(obras, "recentes").map((obra) => obra.id),
    [2, 1, 3],
  );
  assert.deepEqual(
    ordenarObras(obras, "antigos").map((obra) => obra.id),
    [1, 2, 3],
  );
  assert.deepEqual(
    obras.map((obra) => obra.id),
    [1, 2, 3],
  );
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
