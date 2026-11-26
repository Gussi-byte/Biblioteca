/** Notificações: consulta, contador, leitura e exclusão com os erros preservados. */
import assert from "node:assert/strict";
import test from "node:test";
import {
  contarNotificacoesNaoLidas,
  excluirNotificacao,
  listarNotificacoes,
  marcarNotificacaoComoLida,
  marcarTodasNotificacoesComoLidas,
} from "../../../main/resources/static/js/notificacao/api/api-notificacoes.js";
import {
  criarAmbienteHttp,
  respostaJson as json,
} from "../suporte/ambiente-http.js";

// O suporte prepara a página e a rede antes de cada caso e restaura tudo depois.
const http = criarAmbienteHttp();

test("consulta de notificações preserva os dados recebidos", async () => {
  // A consulta deve devolver a notificação como chegou, inclusive seu estado de leitura.
  http.responder = () => json([{ id: 7, lida: false }]);
  assert.deepEqual(await listarNotificacoes(), [{ id: 7, lida: false }]);
  assert.equal(http.chamadas[0].url, "/api/notificacoes");
  assert.equal(
    http.chamadas[0].opcoes.headers.get("Accept"),
    "application/json",
  );
});

for (const [quantidade, esperada] of [
  ["4", 4],
  [-3, 0],
  ["inválida", 0],
]) {
  // Cada entrada gera um caso: quantidade numérica, negativa e impossível de converter.
  test(`contador de notificações normaliza ${JSON.stringify(quantidade)} para ${esperada}`, async () => {
    http.responder = () => json({ quantidade });
    assert.equal(await contarNotificacoesNaoLidas(), esperada);
    assert.equal(http.chamadas[0].url, "/api/notificacoes/nao-lidas/contagem");
  });
}

for (const [nome, executar, url, metodo] of [
  [
    "marcar uma",
    () => marcarNotificacaoComoLida(7),
    "/api/notificacoes/7/ler",
    "PATCH",
  ],
  [
    "marcar todas",
    marcarTodasNotificacoesComoLidas,
    "/api/notificacoes/ler-todas",
    "PATCH",
  ],
  ["excluir uma", () => excluirNotificacao(7), "/api/notificacoes/7", "DELETE"],
]) {
  // Aplica a mesma proteção às três ações que alteram notificações.
  test(`notificações: ${nome} exige envio de CSRF e aceita HTTP 204`, async () => {
    http.responder = () => new Response(null, { status: 204 });
    assert.equal(await executar(), "");
    assert.equal(http.chamadas[0].url, url);
    assert.equal(http.chamadas[0].opcoes.method, metodo);
    assert.equal(
      http.chamadas[0].opcoes.headers.get("X-CSRF-TOKEN"),
      http.token,
    );
  });
}

test("recusa ao excluir notificação não deve ser tratada como sucesso", async () => {
  // Simula uma recusa de titularidade; o cliente deve comunicar a falha.
  http.responder = () =>
    json({ detail: "A notificação pertence a outra conta." }, 403);
  await assert.rejects(excluirNotificacao(7), /pertence a outra conta/);
});
