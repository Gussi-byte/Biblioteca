/** Confere consulta do acervo e mensagens HTTP usando respostas de rede simuladas. */
import assert from "node:assert/strict";
import test from "node:test";

import {
  buscarObraDoAcervo,
  listarObrasDoAcervo,
} from "../../../main/resources/static/js/acervo/api/api-acervo-publico.js";
import { resolverMensagemErro } from "../../../main/resources/static/js/compartilhado/api/http.js";

test("consulta a coleção pública do acervo", async () => {
  const fetchOriginal = globalThis.fetch;
  let urlRecebida;

  globalThis.fetch = async (url) => {
    urlRecebida = String(url);
    return new Response(JSON.stringify({ itens: [{ id: 1, titulo: "Dom Casmurro" }], pagina: 0, tamanho: 12, totalItens: 1, totalPaginas: 1 }), {
      status: 200,
      headers: { "Content-Type": "application/json" },
    });
  };

  try {
    const obras = await listarObrasDoAcervo();
    assert.equal(new URL(urlRecebida, "http://teste").pathname, "/api/acervo");
    assert.equal(new URL(urlRecebida, "http://teste").searchParams.get("tamanho"), "12");
    assert.equal(obras.itens[0].titulo, "Dom Casmurro");
  } finally {
    globalThis.fetch = fetchOriginal;
  }
});

test("consulta uma obra pública pelo identificador", async () => {
  const fetchOriginal = globalThis.fetch;
  let urlRecebida;

  globalThis.fetch = async (url) => {
    urlRecebida = String(url);
    return new Response(JSON.stringify({ id: 7, titulo: "O Príncipe" }), {
      status: 200,
      headers: { "Content-Type": "application/json" },
    });
  };

  try {
    const obra = await buscarObraDoAcervo(7);
    assert.equal(urlRecebida, "/api/acervo/7");
    assert.equal(obra.id, 7);
  } finally {
    globalThis.fetch = fetchOriginal;
  }
});

test("traduz resposta Forbidden genérica para uma orientação de acesso", () => {
  const mensagem = resolverMensagemErro(
    403,
    { error: "Forbidden" },
    "Falha na operação.",
    "Seu acesso está suspenso.",
  );

  assert.equal(mensagem, "Seu acesso está suspenso.");
});

test("preserva mensagem de negócio específica em respostas proibidas", () => {
  const mensagem = resolverMensagemErro(
    403,
    { mensagem: "A reserva pertence a outro usuário." },
    "Falha na operação.",
    "Seu acesso está suspenso.",
  );

  assert.equal(mensagem, "A reserva pertence a outro usuário.");
});

test("página malformada não é confundida com uma lista vazia", async () => {
  const original = globalThis.fetch;
  globalThis.fetch = async () => new Response(JSON.stringify([]), { headers: { "Content-Type": "application/json" } });
  try { await assert.rejects(listarObrasDoAcervo(), /página de acervo inválida/); }
  finally { globalThis.fetch = original; }
});

test("serializa filtros, paginação e caracteres reservados sem montar SQL", async () => {
  const original = globalThis.fetch;
  let recebida;
  globalThis.fetch = async url => {
    recebida = new URL(url, "http://teste");
    return new Response(JSON.stringify({ itens: [], pagina: 0, tamanho: 8, totalItens: 0, totalPaginas: 1 }),
      { headers: { "Content-Type": "application/json" } });
  };
  try {
    await listarObrasDoAcervo({ tamanho: 8, termo: "100%_!", tipos: ["Livro"], periodos: ["2020+"], categorias: ["Histórico"] });
    assert.equal(recebida.searchParams.get("termo"), "100%_!");
    assert.equal(recebida.searchParams.get("tipos"), "LIVRO");
    assert.equal(recebida.searchParams.get("periodos"), "2020+");
    assert.equal(recebida.searchParams.get("categorias"), "Histórico");
  } finally { globalThis.fetch = original; }
});
