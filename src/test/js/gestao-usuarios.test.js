import assert from "node:assert/strict";
import test from "node:test";

import {
  calcularMetricas,
  filtrarUsuarios,
  normalizarTexto,
  rotuloPerfil,
} from "../../main/resources/static/js/usuario/gestao/regras-gestao-usuarios.js";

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
