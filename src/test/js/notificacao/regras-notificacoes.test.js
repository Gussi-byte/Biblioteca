/** Verifica a apresentação das notificações a partir de exemplos conhecidos. */
import assert from "node:assert/strict";
import test from "node:test";

import {
  contarNaoLidas,
  destinoSeguro,
  marcarTodasComoLidas,
} from "../../../main/resources/static/js/notificacao/regras/regras-notificacoes.js";

test("conta somente notificações ainda não lidas", () => {
  assert.equal(
    contarNaoLidas([{ lida: false }, { lida: true }, { lida: false }]),
    2,
  );
});

test("aceita apenas destinos internos absolutos", () => {
  assert.equal(destinoSeguro("/perfil#reservas"), "/perfil#reservas");
  assert.equal(destinoSeguro("https://exemplo.com"), "/perfil");
  assert.equal(destinoSeguro("//exemplo.com"), "/perfil");
  assert.equal(destinoSeguro("javascript:alert(1)"), "/perfil");
});

test("marca cópias como lidas sem modificar a coleção original", () => {
  const originais = [
    { id: 1, lida: false },
    { id: 2, lida: true },
  ];
  const atualizadas = marcarTodasComoLidas(originais);

  assert.deepEqual(atualizadas, [
    { id: 1, lida: true },
    { id: 2, lida: true },
  ]);
  assert.equal(originais[0].lida, false);
  assert.notEqual(atualizadas[0], originais[0]);
});

for (const [nome, destino] of [
  ["barra invertida", "/\\externo.invalid"],
  ["quebra de linha", "/\n/externo.invalid"],
  ["tabulação", "/\t/externo.invalid"],
  ["retorno de carro", "/\r/externo.invalid"],
  ["valor nulo", null],
  ["objeto", {}],
]) {
  test("destino com " + nome + " mantém a navegação dentro da aplicação", () => {
    const seguro = destinoSeguro(destino);
    assert.equal(seguro, "/perfil");
    assert.equal(new URL(seguro, "https://biblioteca.test").origin, "https://biblioteca.test");
  });
}
test("destino interno preserva consulta e fragmento sem normalizar o texto", () => {
  const destino = "/perfil?busca=livro%20aberto#reservas";
  assert.equal(destinoSeguro(destino), destino);
});
