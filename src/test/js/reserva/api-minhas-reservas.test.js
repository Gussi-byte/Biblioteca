/** Reservas da pessoa: consulta, sessão expirada, cancelamento e recusa de acesso. */
import assert from "node:assert/strict";
import test from "node:test";
import {
  cancelarMinhaReserva,
  listarMinhasReservas,
} from "../../../main/resources/static/js/reserva/api/api-minhas-reservas.js";
import {
  criarAmbienteHttp,
  respostaJson as json,
} from "../suporte/ambiente-http.js";

// O suporte prepara a página e a rede antes de cada caso e restaura tudo depois.
const http = criarAmbienteHttp();

test("consulta as reservas do titular mantendo as credenciais da sessão", async () => {
  // A rede devolve uma reserva conhecida; o cliente deve manter os dados e a sessão.
  http.responder = () => json([{ id: 21, status: "PENDENTE" }]);
  assert.deepEqual(await listarMinhasReservas(), [
    { id: 21, status: "PENDENTE" },
  ]);
  assert.equal(http.chamadas[0].url, "/api/reservas/minhas");
  assert.equal(http.chamadas[0].opcoes.credentials, "same-origin");
});

test("sessão expirada na consulta não deve parecer uma lista vazia", async () => {
  // Simula a perda de sessão e confere o encaminhamento para um novo login.
  http.responder = () => json({ detail: "Entre novamente." }, 401);
  await assert.rejects(listarMinhasReservas(), /Sessão expirada/);
  assert.deepEqual(http.redirecionamentos, ["/login"]);
});

test("cancelamento envia CSRF e contexto institucional e aceita resposta sem corpo", async () => {
  // HTTP 204 representa sucesso sem JSON; os cabeçalhos ainda precisam ser enviados.
  http.responder = () => new Response(null, { status: 204 });
  assert.equal(await cancelarMinhaReserva(21), "");
  const { url, opcoes } = http.chamadas[0];
  assert.equal(url, "/api/reservas/21/cancelar");
  assert.equal(opcoes.method, "PATCH");
  assert.equal(opcoes.headers.get("X-CSRF-TOKEN"), http.token);
  assert.equal(
    opcoes.headers.get("X-Contexto-Navegacao"),
    "biblioteca-fixture",
  );
});

test("sem CSRF o cancelamento deve falhar antes de enviar a requisição", async () => {
  // Retira o token da página para conferir que o cliente nem tenta alterar dados.
  http.token = null;
  await assert.rejects(cancelarMinhaReserva(21), /Token CSRF não encontrado/);
  assert.equal(http.chamadas.length, 0);
});

test("cancelamento recusado preserva a mensagem de conflito do servidor", async () => {
  // A recusa de negócio deve chegar ao chamador sem encerrar uma sessão válida.
  http.responder = () => json({ detail: "A reserva já foi atendida." }, 409);
  await assert.rejects(cancelarMinhaReserva(21), /A reserva já foi atendida/);
  assert.deepEqual(http.redirecionamentos, []);
});
