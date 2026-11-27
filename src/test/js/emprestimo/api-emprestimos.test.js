/** Confere os pedidos de retirada e seus dados; a autorização do servidor é testada em Java. */
import assert from "node:assert/strict";
import test from "node:test";

import {
  atenderReserva,
  listarReservasAprovadas,
} from "../../../main/resources/static/js/emprestimo/api/api-emprestimos.js";

test("consulta somente as reservas aprovadas para retirada", async () => {
  const fetchOriginal = globalThis.fetch;
  let urlRecebida;
  globalThis.fetch = async (url) => {
    urlRecebida = String(url);
    return new Response(JSON.stringify([{ id: 21, status: "APROVADA" }]), {
      status: 200,
      headers: { "Content-Type": "application/json" },
    });
  };

  try {
    const reservas = await listarReservasAprovadas();
    assert.equal(urlRecebida, "/api/emprestimos/reservas-aprovadas");
    assert.equal(reservas[0].status, "APROVADA");
  } finally {
    globalThis.fetch = fetchOriginal;
  }
});

test("envia a data do empréstimo ao atender a reserva", async () => {
  const fetchOriginal = globalThis.fetch;
  const documentOriginal = globalThis.document;
  let requisicao;
  globalThis.document = {
    querySelector(seletor) {
      if (seletor === 'meta[name="_csrf"]') {
        return { getAttribute: () => "token-teste" };
      }
      if (seletor === 'meta[name="_csrf_header"]') {
        return { getAttribute: () => "X-CSRF-TOKEN" };
      }
      return null;
    },
  };
  globalThis.fetch = async (url, opcoes) => {
    requisicao = { url: String(url), opcoes };
    return new Response(JSON.stringify({ emprestimoId: 31, reservaId: 21 }), {
      status: 201,
      headers: { "Content-Type": "application/json" },
    });
  };

  try {
    await atenderReserva(21, {
      dataEmprestimo: "2026-10-25",
      dataDevolucaoPrevista: "2026-11-08",
      observacoes: null,
    });
    assert.equal(requisicao.url, "/api/emprestimos/reservas/21/atender");
    assert.equal(requisicao.opcoes.method, "POST");
    assert.equal(
      JSON.parse(requisicao.opcoes.body).dataEmprestimo,
      "2026-10-25",
    );
    assert.equal(requisicao.opcoes.headers.get("X-CSRF-TOKEN"), "token-teste");
  } finally {
    globalThis.fetch = fetchOriginal;
    globalThis.document = documentOriginal;
  }
});
