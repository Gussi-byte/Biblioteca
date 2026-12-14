/** Reservas da pessoa: consulta, sessão expirada, cancelamento e recusa de acesso. */
import assert from "node:assert/strict";
import test from "node:test";
import {
  cancelarMinhaReserva,
  criarMinhaReserva,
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
  const pagina = { itens: [{ id: 21, status: "PENDENTE" }], pagina: 0, tamanho: 20, totalItens: 1, totalPaginas: 1 };
  http.responder = () => json(pagina);
  assert.deepEqual(await listarMinhasReservas(), pagina);
  assert.equal(http.chamadas[0].url, "/api/reservas/minhas?pagina=0&tamanho=20&situacao=TODAS");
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

test("criação envia a obra com CSRF/contexto e exige confirmação identificável", async () => {
  http.responder = () => json({ id: 21, status: "PENDENTE", podeCancelar: true, obra: { id: 10 } }, 201);
  const reserva = await criarMinhaReserva(10);
  assert.equal(reserva.id, 21);
  const { url, opcoes } = http.chamadas[0];
  assert.equal(url, "/api/reservas");
  assert.equal(opcoes.method, "POST");
  assert.deepEqual(JSON.parse(opcoes.body), { obraId: 10 });
  assert.equal(opcoes.headers.get("X-CSRF-TOKEN"), http.token);
  assert.equal(opcoes.headers.get("X-Contexto-Navegacao"), "biblioteca-fixture");
});

test("criação não confirma HTML nem reserva de outra obra", async () => {
  http.responder = () => new Response("<html>Login</html>", { headers: { "Content-Type": "text/html" } });
  await assert.rejects(criarMinhaReserva(10), /resposta inesperada/);
  http.responder = () => json({ id: 21, status: "PENDENTE", podeCancelar: true, obra: { id: 99 } }, 201);
  await assert.rejects(criarMinhaReserva(10), /confirmar a reserva/);
});

test("IDs inválidos são recusados antes da rede e sem CSRF não há criação", async () => {
  for (const id of [true, false, null, "", "1/2", "1.5", -1, 0, Number.MAX_SAFE_INTEGER + 1]) {
    await assert.rejects(cancelarMinhaReserva(id), /inválido/);
    await assert.rejects(criarMinhaReserva(id), /inválido/);
  }
  assert.equal(http.chamadas.length, 0);
  http.token = null;
  await assert.rejects(criarMinhaReserva(10), /CSRF/);
  assert.equal(http.chamadas.length, 0);
});

test("cancelamento aceita expiração confirmada e recusa estado ativo ou ID divergente", async () => {
  http.responder = () => json({ id: 21, status: "EXPIRADA" });
  assert.equal((await cancelarMinhaReserva(21)).status, "EXPIRADA");
  http.responder = () => json({ id: 21, status: "PENDENTE" });
  await assert.rejects(cancelarMinhaReserva(21), /confirmar o cancelamento/);
  http.responder = () => json({ id: 99, status: "CANCELADA" });
  await assert.rejects(cancelarMinhaReserva(21), /confirmar o cancelamento/);
});

test("consulta não transforma HTML ou objeto isolado em ausência de reservas", async () => {
  http.responder = () => new Response("<html>Erro</html>", { headers: { "Content-Type": "text/html" } });
  await assert.rejects(listarMinhasReservas(), /resposta inesperada/);
  http.responder = () => json({});
  await assert.rejects(listarMinhasReservas(), /página de reservas inválida/);
});


test("paginação envia o grupo solicitado e preserva cancelamento da leitura", async () => {
  const signal = new AbortController().signal;
  http.responder = () => json({ itens: [], pagina: 2, tamanho: 5, totalItens: 13, totalPaginas: 3 });
  await listarMinhasReservas({ pagina: 2, tamanho: 5, situacao: "ENCERRADAS", signal });
  assert.equal(http.chamadas[0].url, "/api/reservas/minhas?pagina=2&tamanho=5&situacao=ENCERRADAS");
  assert.equal(http.chamadas[0].opcoes.signal, signal);
  assert.equal(http.chamadas[0].opcoes.cache, "no-store");
});

test("recortes inválidos são recusados antes da rede e listas integrais não têm fallback", async () => {
  for (const filtro of [{ pagina: -1 }, { pagina: true }, { tamanho: 51 }, { tamanho: 0 },
      { pagina: 2147483647, tamanho: 20 }, { situacao: "inventada" }]) {
    await assert.rejects(listarMinhasReservas(filtro), /Página de reservas inválida/);
  }
  assert.equal(http.chamadas.length, 0);
  http.responder = () => json([]);
  await assert.rejects(listarMinhasReservas(), /página de reservas inválida/);
});
