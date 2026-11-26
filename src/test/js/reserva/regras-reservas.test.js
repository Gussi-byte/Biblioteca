/** Verifica a seleção das obras reservadas; decisões e persistência pertencem aos testes Java. */
import assert from "node:assert/strict";
import test from "node:test";

import { obterIdsDeObrasReservadas } from "../../../main/resources/static/js/reserva/regras/regras-reservas.js";

test("identifica somente obras com reserva ativa do usuário", () => {
  const ids = obterIdsDeObrasReservadas([
    { status: "PENDENTE", obra: { id: 1 } },
    { status: "APROVADA", obra: { id: 2 } },
    { status: "CANCELADA", obra: { id: 3 } },
    { status: "REJEITADA", obra: { id: 4 } },
  ]);

  assert.deepEqual([...ids], [1, 2]);
});
