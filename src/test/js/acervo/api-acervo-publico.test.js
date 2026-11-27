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
    return new Response(JSON.stringify([{ id: 1, titulo: "Dom Casmurro" }]), {
      status: 200,
      headers: { "Content-Type": "application/json" },
    });
  };

  try {
    const obras = await listarObrasDoAcervo();
    assert.equal(urlRecebida, "/api/acervo");
    assert.equal(obras[0].titulo, "Dom Casmurro");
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
