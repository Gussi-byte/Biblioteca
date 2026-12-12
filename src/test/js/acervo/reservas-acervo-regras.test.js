import assert from "node:assert/strict";
import test from "node:test";
import { vincularReservasDoAcervo, marcarReservasDesconhecidas, obterAcaoReservaAcervo } from "../../../main/resources/static/js/acervo/regras/regras-reserva-acervo.js";

test("reserva pessoal cancelável tem prioridade quando outro exemplar está livre", () => {
  const obras = [{ id: 10, status: "DISPONIVEL" }];
  vincularReservasDoAcervo(obras, [{ id: 21, status: "PENDENTE", podeCancelar: true, obra: { id: 10 } }]);
  assert.equal(obterAcaoReservaAcervo(obras[0]), "cancelar");
  assert.equal(obras[0].reservaDoUsuario.id, 21);
});

test("histórico encerrado não apaga a reserva ativa e outra obra não recebe o comando", () => {
  const obras = [{ id: 10, status: "RESERVADO" }, { id: 11, status: "RESERVADO" }];
  vincularReservasDoAcervo(obras, [
    { id: 22, status: "CANCELADA", podeCancelar: false, obra: { id: 10 } },
    { id: 21, status: "APROVADA", podeCancelar: true, obra: { id: 10 } },
  ]);
  assert.equal(obterAcaoReservaAcervo(obras[0]), "cancelar");
  assert.equal(obras[0].reservaDoUsuario.id, 21);
  assert.equal(obterAcaoReservaAcervo(obras[1]), "indisponivel");
});

test("permissão ausente ou falsa e identificador inválido bloqueiam cancelamento", () => {
  for (const dados of [{ podeCancelar: false, id: 21 }, { id: 21 }, { podeCancelar: "true", id: 21 }, { podeCancelar: true, id: -1 }]) {
    const obras = [{ id: 10, status: "DISPONIVEL" }];
    vincularReservasDoAcervo(obras, [{ ...dados, status: "PENDENTE", obra: { id: 10 } }]);
    assert.equal(obterAcaoReservaAcervo(obras[0]), "reservada");
  }
});

test("leitura sem confirmação bloqueia ações sem inventar disponibilidade", () => {
  const obras = [{ id: 10, status: "DISPONIVEL" }];
  vincularReservasDoAcervo(obras, []);
  assert.equal(obterAcaoReservaAcervo(obras[0]), "reservar");
  marcarReservasDesconhecidas(obras);
  assert.equal(obterAcaoReservaAcervo(obras[0]), "verificar");
  assert.throws(() => vincularReservasDoAcervo(obras, {}), /verificar/);
});

test("reserva expirada, rejeitada ou atendida não oferece cancelamento", () => {
  for (const status of ["EXPIRADA", "REJEITADA", "ATENDIDA", "CANCELADA"]) {
    const obras = [{ id: 10, status: "DISPONIVEL" }];
    vincularReservasDoAcervo(obras, [{ id: 21, status, podeCancelar: true, obra: { id: 10 } }]);
    assert.equal(obterAcaoReservaAcervo(obras[0]), "reservar");
  }
});
