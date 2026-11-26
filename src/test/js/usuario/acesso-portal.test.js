/** Confere o destino após cadastro e descarta identificadores institucionais inválidos. */
import assert from "node:assert/strict";
import test from "node:test";

import { destinoLoginDepoisDoCadastro } from "../../../main/resources/static/js/usuario/regras/navegacao-portal.js";

test("preserva a biblioteca validada depois do cadastro central", () => {
  assert.equal(
    destinoLoginDepoisDoCadastro(
      "?biblioteca=biblioteca-municipal&origem=portal",
    ),
    "/login?cadastro=sucesso&biblioteca=biblioteca-municipal",
  );
});

test("descarta um identificador de biblioteca inválido", () => {
  assert.equal(
    destinoLoginDepoisDoCadastro("?biblioteca=Biblioteca%20Municipal"),
    "/login?cadastro=sucesso",
  );
});
