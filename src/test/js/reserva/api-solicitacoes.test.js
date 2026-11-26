/** Fila administrativa: combina consultas e envia decisões sem ocultar falhas do servidor. */
import assert from "node:assert/strict";
import test from "node:test";
import {
  decidirRenovacao,
  decidirReserva,
  listarSolicitacoesPendentes,
} from "../../../main/resources/static/js/reserva/api/api-solicitacoes.js";
import {
  criarAmbienteHttp,
  respostaJson as json,
} from "../suporte/ambiente-http.js";

// O suporte prepara a página e a rede antes de cada caso e restaura tudo depois.
const http = criarAmbienteHttp();

test("fila administrativa combina reservas e renovações sem trocar os conjuntos", async () => {
  // As duas rotas respondem com IDs diferentes para detectar uma troca entre as listas.
  http.responder = (url) =>
    json(url.includes("renovacoes") ? [{ id: 42 }] : [{ id: 21 }]);
  assert.deepEqual(await listarSolicitacoesPendentes(), {
    reservas: [{ id: 21 }],
    renovacoes: [{ id: 42 }],
  });
  assert.deepEqual(http.chamadas.map((c) => c.url).sort(), [
    "/api/admin/renovacoes/pendentes",
    "/api/admin/reservas",
  ]);
  assert.ok(http.chamadas.every((c) => c.opcoes.credentials === "same-origin"));
});

test("falha de uma consulta da fila não deve ser exibida como ausência de solicitações", async () => {
  // Uma lista vazia válida não pode esconder a falha da outra consulta.
  http.responder = (url) =>
    url.includes("renovacoes")
      ? json({ detail: "Serviço indisponível." }, 503)
      : json([]);
  await assert.rejects(listarSolicitacoesPendentes(), /Serviço indisponível/);
});

test("fila sem coleções válidas mantém o contrato de listas", async () => {
  // Uma resposta nula não pode quebrar o consumidor que percorre as duas listas.
  http.responder = () => json(null);
  assert.deepEqual(await listarSolicitacoesPendentes(), {
    reservas: [],
    renovacoes: [],
  });
});

test("aprovação de reserva envia a decisão com CSRF para o endpoint administrativo", async () => {
  // Confere tanto o resultado recebido quanto o ID, a ação e o token enviados.
  http.responder = () => json({ id: 21, status: "APROVADA" });
  assert.equal((await decidirReserva(21, "aprovar")).status, "APROVADA");
  assert.equal(http.chamadas[0].url, "/api/admin/reservas/21/aprovar");
  assert.equal(http.chamadas[0].opcoes.method, "PATCH");
  assert.equal(http.chamadas[0].opcoes.headers.get("X-CSRF-TOKEN"), http.token);
});

test("decisão de renovação mantém a nova data no corpo JSON", async () => {
  // O transporte precisa preservar a data escolhida; sua validade é responsabilidade do servidor.
  const dados = { novaDataDevolucao: "2026-12-08" };
  await decidirRenovacao(42, "aprovar", dados);
  assert.equal(http.chamadas[0].url, "/api/admin/renovacoes/42/aprovar");
  assert.equal(http.chamadas[0].opcoes.method, "PATCH");
  assert.equal(
    http.chamadas[0].opcoes.headers.get("Content-Type"),
    "application/json",
  );
  assert.equal(http.chamadas[0].opcoes.headers.get("X-CSRF-TOKEN"), http.token);
  assert.deepEqual(JSON.parse(http.chamadas[0].opcoes.body), dados);
});
