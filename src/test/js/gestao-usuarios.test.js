import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import test from "node:test";

import {
  calcularMetricas,
  filtrarUsuarios,
  normalizarTexto,
  paginarUsuarios,
  rotuloPerfil,
} from "../../main/resources/static/js/usuario/gestao/regras/regras-gestao-usuarios.js";

const usuarios = [
  { nomeUsuario: "Álvaro Lima", email: "alvaro@example.com", telefone: "64999990001", perfil: "LEITOR", ativo: true },
  { nomeUsuario: "Beatriz Souza", email: "bia@example.com", telefone: null, perfil: "BIBLIOTECARIO", ativo: false },
  { nomeUsuario: "Carlos Admin", email: "admin@example.com", telefone: "64999990003", perfil: "ADMINISTRADOR", ativo: true },
];

test("normaliza acentos e caixa para a busca", () => {
  assert.equal(normalizarTexto("  Álvaro  "), "alvaro");
});

test("filtra usuários por busca, perfil e estado", () => {
  assert.deepEqual(filtrarUsuarios(usuarios, { busca: "alvaro" }), [usuarios[0]]);
  assert.deepEqual(filtrarUsuarios(usuarios, { perfil: "BIBLIOTECARIO" }), [usuarios[1]]);
  assert.deepEqual(filtrarUsuarios(usuarios, { status: "suspenso" }), [usuarios[1]]);
});

test("calcula os indicadores administrativos", () => {
  assert.deepEqual(calcularMetricas(usuarios), {
    total: 3,
    ativos: 2,
    equipe: 2,
    suspensos: 1,
  });
});

test("traduz os perfis institucionais", () => {
  assert.equal(rotuloPerfil("BIBLIOTECARIO"), "Bibliotecário");
});

test("pagina usuários e informa somente a quantidade visível", () => {
  const lista = Array.from({ length: 23 }, (_, indice) => ({ id: indice + 1 }));

  const primeira = paginarUsuarios(lista, 1, 10);
  const ultima = paginarUsuarios(lista, 3, 10);

  assert.equal(primeira.quantidadeVisivel, 10);
  assert.equal(primeira.total, 23);
  assert.deepEqual(primeira.itens.map((item) => item.id), [1, 2, 3, 4, 5, 6, 7, 8, 9, 10]);
  assert.equal(ultima.quantidadeVisivel, 3);
  assert.deepEqual(ultima.itens.map((item) => item.id), [21, 22, 23]);
});

test("reajusta a página quando a lista fica menor após uma exclusão", () => {
  const resultado = paginarUsuarios([{ id: 1 }, { id: 2 }], 4, 10);

  assert.equal(resultado.pagina, 1);
  assert.equal(resultado.totalPaginas, 1);
  assert.equal(resultado.quantidadeVisivel, 2);
  assert.deepEqual(paginarUsuarios([], 1, 10).itens, []);
});

test("usa confirmação acessível e pré-verifica exclusões sem pop-up nativo", () => {
  const codigoPrincipal = readFileSync(
    new URL("../../main/resources/static/js/usuario/gestao/usuarios.js", import.meta.url),
    "utf8",
  );
  const codigoApi = readFileSync(
    new URL("../../main/resources/static/js/usuario/gestao/api/api-gestao-usuarios.js", import.meta.url),
    "utf8",
  );

  assert.doesNotMatch(codigoPrincipal, /window\.(confirm|alert)\s*\(/);
  assert.match(codigoPrincipal, /criarDialogoConfirmacao/);
  assert.match(codigoPrincipal, /consultarExclusaoUsuario\(usuario\.id\)/);
  assert.match(codigoApi, /\$\{ENDPOINT\}\/\$\{usuarioId\}\/exclusao/);
});

test("mantém transporte HTTP e componentes fora do orquestrador da tela", () => {
  const codigoPrincipal = readFileSync(
    new URL("../../main/resources/static/js/usuario/gestao/usuarios.js", import.meta.url),
    "utf8",
  );

  assert.doesNotMatch(codigoPrincipal, /\bfetch\s*\(/);
  assert.doesNotMatch(codigoPrincipal, /requisicaoComCsrf|lerRespostaHttp/);
  assert.match(codigoPrincipal, /criarControladorHistorico/);
  assert.match(codigoPrincipal, /criarDialogoMensagem/);
});
