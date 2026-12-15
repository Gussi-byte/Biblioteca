import assert from "node:assert/strict";
import test from "node:test";
import { criarNavegacaoReservas } from "../../../main/resources/static/js/reserva/componentes/navegacao-reservas-perfil.js";

const pagina = numero => ({ itens: [], pagina: numero, tamanho: 20, totalItens: 41, totalPaginas: 3 });
function preparar() {
  const pedidos = [], exibidos = [];
  let erros = 0;
  const consultar = dados => new Promise((resolve, reject) => pedidos.push({ dados, resolve, reject }));
  const navegacao = criarNavegacaoReservas({ consultar, situacao: "ATIVAS", painel: {
    mostrarCarregando() {}, mostrarErro() { erros++; }, renderizar(dados) { exibidos.push(dados); },
  } });
  return { navegacao, pedidos, exibidos, erros: () => erros };
}

test("resposta antiga não substitui página nova mesmo se a rede ignorar abort", async () => {
  const t = preparar();
  const antiga = t.navegacao.carregar(0), nova = t.navegacao.carregar(1);
  assert.equal(t.pedidos[0].dados.signal.aborted, true);
  t.pedidos[1].resolve(pagina(1)); await nova;
  t.pedidos[0].resolve(pagina(0)); await antiga;
  assert.deepEqual(t.exibidos.map(p => p.pagina), [1]);
  assert.equal(t.pedidos[1].dados.situacao, "ATIVAS");
});

test("invalidação após mutação descarta leitura pendente e aceita página reajustada pelo servidor", async () => {
  const t = preparar(), pendente = t.navegacao.carregar(2);
  t.navegacao.invalidar(); t.pedidos[0].resolve(pagina(2)); await pendente;
  assert.equal(t.exibidos.length, 0);
  const atual = t.navegacao.abrir(); t.pedidos[1].resolve(pagina(1)); await atual;
  const seguinte = t.navegacao.carregar(); assert.equal(t.pedidos[2].dados.pagina, 1);
  t.pedidos[2].resolve(pagina(1)); await seguinte;
});

test("erro mantém tentativa na página pedida e abrir não repete página já confirmada", async () => {
  const t = preparar(), falha = t.navegacao.carregar(2);
  t.pedidos[0].reject(new Error("offline")); await falha;
  assert.equal(t.erros(), 1);
  const retry = t.navegacao.carregar(); assert.equal(t.pedidos[1].dados.pagina, 2);
  t.pedidos[1].resolve(pagina(2)); await retry; await t.navegacao.abrir();
  assert.equal(t.pedidos.length, 2);
});
