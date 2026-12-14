/** Simula o catálogo externo para conferir consulta e importação sem depender da Open Library. */
import assert from "node:assert/strict";
import test from "node:test";

import {
  detalharEdicaoOpenLibrary,
  listarEdicoesOpenLibrary,
  pesquisarOpenLibrary,
} from "../../../main/resources/static/js/acervo/api/api-catalogo-externo.js";
import {
  descricaoPrecisaExpansao,
  identificadorEdicao,
  ordenarEdicoes,
  resumoEdicao,
  tituloEdicao,
} from "../../../main/resources/static/js/acervo/componentes/importador-open-library.js";

test("pesquisa a Open Library com paginação controlada", async () => {
  const fetchOriginal = globalThis.fetch;
  let urlRecebida;
  globalThis.fetch = async (url) => {
    urlRecebida = String(url);
    return new Response(JSON.stringify({ itens: [], totalItens: 0 }), {
      status: 200,
      headers: { "Content-Type": "application/json" },
    });
  };

  try {
    await pesquisarOpenLibrary("Dom Casmurro", 2, 8);
    const url = new URL(urlRecebida, "http://localhost");
    assert.equal(
      url.pathname,
      "/api/admin/acervo/catalogo-externo/open-library/obras",
    );
    assert.equal(url.searchParams.get("termo"), "Dom Casmurro");
    assert.equal(url.searchParams.get("pagina"), "2");
    assert.equal(url.searchParams.get("tamanho"), "8");
  } finally {
    globalThis.fetch = fetchOriginal;
  }
});

test("confirma a edição dentro da obra selecionada", async () => {
  const fetchOriginal = globalThis.fetch;
  let urlRecebida;
  globalThis.fetch = async (url) => {
    urlRecebida = String(url);
    return new Response(
      JSON.stringify({
        idExterno: "OL456M",
        obraExternaId: "OL123W",
      }),
      {
        status: 200,
        headers: { "Content-Type": "application/json" },
      },
    );
  };

  try {
    const edicao = await detalharEdicaoOpenLibrary("OL123W", "OL456M");
    assert.equal(
      urlRecebida,
      "/api/admin/acervo/catalogo-externo/open-library/obras/OL123W/edicoes/OL456M",
    );
    assert.equal(edicao.idExterno, "OL456M");
  } finally {
    globalThis.fetch = fetchOriginal;
  }
});

test("pagina as edições sem limitar a obra à primeira resposta", async () => {
  const fetchOriginal = globalThis.fetch;
  let urlRecebida;
  globalThis.fetch = async (url) => {
    urlRecebida = String(url);
    return new Response(JSON.stringify({ itens: [], totalPaginas: 5 }), {
      status: 200,
      headers: { "Content-Type": "application/json" },
    });
  };

  try {
    await listarEdicoesOpenLibrary("OL123W", 2, 20);
    const url = new URL(urlRecebida, "http://localhost");
    assert.equal(url.searchParams.get("pagina"), "2");
    assert.equal(url.searchParams.get("tamanho"), "20");
  } finally {
    globalThis.fetch = fetchOriginal;
  }
});

test("distingue edições mesmo quando o número não foi informado", () => {
  const edicao = {
    idExterno: "OL456M",
    editora: "Principis",
    anoPublicacao: 2019,
    idioma: "Português",
    formato: "Brochura",
    quantidadePaginas: 208,
    isbn: "9788594318602",
  };

  assert.equal(tituloEdicao(edicao), "Principis · 2019");
  assert.equal(resumoEdicao(edicao), "Português · Brochura · 208 páginas");
  assert.equal(identificadorEdicao(edicao), "ISBN 9788594318602");
  assert.equal(
    identificadorEdicao({ idExterno: "OL789M" }),
    "Open Library OL789M",
  );
});

test("oferece expansão somente para descrições longas", () => {
  assert.equal(descricaoPrecisaExpansao("Resumo curto"), false);
  assert.equal(descricaoPrecisaExpansao("a".repeat(281)), true);
});

test("ordena edições por ano ou editora sem perder dados", () => {
  const edicoes = [
    { idExterno: "OL1M", editora: "Zahar", anoPublicacao: 1990 },
    { idExterno: "OL2M", editora: "Abril", anoPublicacao: 2020 },
    { idExterno: "OL3M", editora: "Record", anoPublicacao: null },
  ];

  assert.deepEqual(
    ordenarEdicoes(edicoes, "recentes").map((item) => item.idExterno),
    ["OL2M", "OL1M", "OL3M"],
  );
  assert.deepEqual(
    ordenarEdicoes(edicoes, "antigas").map((item) => item.idExterno),
    ["OL1M", "OL2M", "OL3M"],
  );
  assert.deepEqual(
    ordenarEdicoes(edicoes, "editora").map((item) => item.idExterno),
    ["OL2M", "OL3M", "OL1M"],
  );
});


test("falha do catálogo é rejeitada e uma consulta posterior vazia continua válida", async () => {
  const fetchOriginal = globalThis.fetch;
  let consultas = 0;
  globalThis.fetch = async () => {
    consultas++;
    return new Response(JSON.stringify({
      codigo: "CATALOGO_INDISPONIVEL",
      detail: "O catálogo externo está temporariamente indisponível.",
    }), { status: 503, headers: { "Content-Type": "application/problem+json" } });
  };
  try {
    await assert.rejects(pesquisarOpenLibrary("Obra"), /catálogo externo está temporariamente indisponível/);
    await assert.rejects(listarEdicoesOpenLibrary("OL1W"), /catálogo externo está temporariamente indisponível/);
    assert.equal(consultas, 2);
    const vazia = { itens: [], pagina: 0, tamanho: 8, totalItens: 0, totalPaginas: 0 };
    globalThis.fetch = async () => new Response(JSON.stringify(vazia), {
      status: 200, headers: { "Content-Type": "application/json" },
    });
    assert.deepEqual(await pesquisarOpenLibrary("Obra"), vazia);
  } finally {
    globalThis.fetch = fetchOriginal;
  }
});
