import assert from "node:assert/strict";
import test from "node:test";
import { listarReservasNoAcervo } from "../../../main/resources/static/js/reserva/api/api-minhas-reservas.js";

test("consulta somente obras visíveis e adapta o resumo à regra de cancelamento", async () => {
  const original = globalThis.fetch; let url;
  globalThis.fetch = async caminho => {
    url = new URL(caminho, "http://teste");
    return new Response(JSON.stringify([{ id: 7, obraId: 12, status: "PENDENTE", podeCancelar: true }]),
      { headers: { "Content-Type": "application/json" } });
  };
  try {
    const reservas = await listarReservasNoAcervo([12, 13]);
    assert.equal(url.pathname, "/api/reservas/minhas/no-acervo");
    assert.deepEqual(url.searchParams.getAll("obras"), ["12", "13"]);
    assert.equal(reservas[0].obra.id, 12);
    assert.equal(reservas[0].podeCancelar, true);
  } finally { globalThis.fetch = original; }
});

test("recortes inválidos e reservas de obras não solicitadas são recusados", async () => {
  const original = globalThis.fetch; let chamadas = 0;
  globalThis.fetch = async () => {
    chamadas++;
    return new Response(JSON.stringify([{ id: 7, obraId: 99, status: "PENDENTE", podeCancelar: true }]),
      { headers: { "Content-Type": "application/json" } });
  };
  try {
    await assert.rejects(listarReservasNoAcervo([]), /Recorte/);
    await assert.rejects(listarReservasNoAcervo(Array(37).fill(1)), /Recorte/);
    await assert.rejects(listarReservasNoAcervo([-1]), /inválido/);
    assert.equal(chamadas, 0);
    await assert.rejects(listarReservasNoAcervo([12]), /reservas do acervo inválidas/);
  } finally { globalThis.fetch = original; }
});
