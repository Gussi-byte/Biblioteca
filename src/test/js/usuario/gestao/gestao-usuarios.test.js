/** Confere rótulos e contratos entre o orquestrador e a API; não comprova permissão do servidor. */
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import test from "node:test";

import { rotuloPerfil } from "../../../../main/resources/static/js/usuario/gestao/regras/regras-gestao-usuarios.js";

test("traduz os perfis institucionais", () => {
  assert.equal(rotuloPerfil("BIBLIOTECARIO"), "Bibliotecário");
  assert.equal(rotuloPerfil("GESTOR"), "Gestor");
});

test("usa confirmação acessível e pré-verifica exclusões sem pop-up nativo", () => {
  const codigoPrincipal = readFileSync(
    new URL(
      "../../../../main/resources/static/js/usuario/gestao/usuarios.js",
      import.meta.url,
    ),
    "utf8",
  );
  const codigoApi = readFileSync(
    new URL(
      "../../../../main/resources/static/js/usuario/gestao/api/api-gestao-usuarios.js",
      import.meta.url,
    ),
    "utf8",
  );

  assert.doesNotMatch(codigoPrincipal, /window\.(confirm|alert)\s*\(/);
  assert.match(codigoPrincipal, /criarDialogoConfirmacao/);
  assert.match(codigoPrincipal, /consultarExclusaoUsuario\(usuario\.id\)/);
  assert.match(codigoApi, /\$\{ENDPOINT\}\/\$\{usuarioId\}\/exclusao/);
});

test("mantém transporte HTTP e componentes fora do orquestrador da tela", () => {
  const codigoPrincipal = readFileSync(
    new URL(
      "../../../../main/resources/static/js/usuario/gestao/usuarios.js",
      import.meta.url,
    ),
    "utf8",
  );

  assert.doesNotMatch(codigoPrincipal, /\bfetch\s*\(/);
  assert.doesNotMatch(codigoPrincipal, /requisicaoComCsrf|lerRespostaHttp/);
  assert.match(codigoPrincipal, /criarControladorHistorico/);
  assert.match(codigoPrincipal, /criarDialogoMensagem/);
});
