/** Confere a validação dos dados de perfil com entradas válidas e inválidas conhecidas. */
import assert from "node:assert/strict";
import test from "node:test";

import {
  criarDadosAtualizacaoPerfil,
  formatarTelefone,
  formatarTelefoneParaEntrada,
  obterDigitosTelefoneNacional,
  telefoneTemQuantidadeValida,
} from "../../../main/resources/static/js/usuario/regras/regras-dados-perfil.js";

test("normaliza telefone brasileiro com ou sem código do país", () => {
  assert.equal(
    obterDigitosTelefoneNacional("+55 (62) 99999-1234"),
    "62999991234",
  );
  assert.equal(obterDigitosTelefoneNacional("(62) 3333-1234"), "6233331234");
});

test("formata telefones fixos e celulares para apresentação", () => {
  assert.equal(formatarTelefone("62999991234"), "(62) 99999-1234");
  assert.equal(formatarTelefone("6233331234"), "(62) 3333-1234");
  assert.equal(formatarTelefone(""), "Não informado");
});

test("formata progressivamente o telefone do campo de entrada", () => {
  assert.equal(formatarTelefoneParaEntrada("62"), "62");
  assert.equal(formatarTelefoneParaEntrada("629999"), "(62) 9999");
  assert.equal(formatarTelefoneParaEntrada("62999991234"), "(62) 99999-1234");
});

test("aceita somente telefone vazio, fixo ou celular com DDD", () => {
  assert.equal(telefoneTemQuantidadeValida(""), true);
  assert.equal(telefoneTemQuantidadeValida("(62) 3333-1234"), true);
  assert.equal(telefoneTemQuantidadeValida("(62) 99999-1234"), true);
  assert.equal(telefoneTemQuantidadeValida("9999-1234"), false);
});

test("cria contrato de atualização aparado e preserva telefone opcional", () => {
  assert.deepEqual(
    criarDadosAtualizacaoPerfil({
      nomeUsuario: "  Maria Silva  ",
      email: "  maria@example.com ",
      telefone: " ",
    }),
    {
      nomeUsuario: "Maria Silva",
      email: "maria@example.com",
      telefone: null,
    },
  );
});
