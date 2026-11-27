/** Verifica a mensagem recebida em Problem Details para não perder o motivo da falha. */
import assert from "node:assert/strict";
import test from "node:test";
import { lerRespostaHttp } from "../../../main/resources/static/js/compartilhado/api/http.js";

test("Problem Details preserva a mensagem humana para os clientes existentes", async () => {
  const resposta = new Response(
    JSON.stringify({
      status: 503,
      detail: "Serviço indisponível.",
      codigo: "BANCO_INDISPONIVEL",
    }),
    { status: 503, headers: { "Content-Type": "application/problem+json" } },
  );
  await assert.rejects(() => lerRespostaHttp(resposta), {
    message: "Serviço indisponível.",
  });
});
