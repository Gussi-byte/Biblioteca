import assert from "node:assert/strict";
import test from "node:test";
import { criarControleReservaEstante } from "../../../main/resources/static/js/acervo/componentes/estante/controle-reserva-estante.js";
import { obterAcaoReservaEstante } from "../../../main/resources/static/js/acervo/regras/regras-reserva-acervo.js";
import { criarAmbienteHttp, respostaJson } from "../suporte/ambiente-http.js";

const http = criarAmbienteHttp();
const reserva = { id: 21, status: "PENDENTE", podeCancelar: true, obraId: 10 };
const respostaCriacao = () => respostaJson({ ...reserva, obra: { id: 10 } }, 201);
function preparar({ autenticado = true, conhecido = false } = {}) {
  let obraAtual = { id: 10, status: "DISPONIVEL", reservasConhecidas: conhecido,
    disponibilidade: { totalExemplares: 2, exemplaresDisponiveis: 2, podeReservar: true } };
  const estados = [], mensagens = [], disponibilidades = [];
  const controle = criarControleReservaEstante({ obterObra: () => obraAtual, autenticado,
    apresentacao: {
      aplicarStatus: (obra, estado) => estados.push({ acao: obterAcaoReservaEstante(obra), ...estado }),
      renderizarDisponibilidade: dados => disponibilidades.push({ ...dados }),
    }, informar: (...args) => mensagens.push(args),
  });
  return { controle, estados, mensagens, disponibilidades,
    get obra() { return obraAtual; }, set obra(valor) { obraAtual = valor; } };
}
const metodos = () => http.chamadas.map(c => c.opcoes.method || "GET");

test("falha pessoal mantém desconhecido; repetir consulta não cria pedido e depois permite reservar", async () => {
  const t = preparar();
  http.responder = () => { throw new TypeError("Rede indisponível"); };
  await t.controle.verificar();
  assert.equal(t.obra.reservasConhecidas, false);
  assert.equal(t.estados.at(-1).acao, "verificar");
  assert.equal(t.mensagens[0][0], "warning");
  http.responder = (url, opcoes) => opcoes.method === "POST" ? respostaCriacao() : respostaJson([]);
  await t.controle.executar();
  assert.deepEqual(metodos(), ["GET", "GET"]);
  assert.equal(t.obra.reservasConhecidas, true);
  assert.equal(t.estados.at(-1).acao, "reservar");
  await t.controle.executar();
  assert.deepEqual(metodos(), ["GET", "GET", "POST"]);
  const envio = http.chamadas.at(-1);
  assert.equal(envio.opcoes.headers.get("X-CSRF-TOKEN"), "csrf-fixture");
  assert.equal(envio.opcoes.headers.get("X-Contexto-Navegacao"), "biblioteca-fixture");
  assert.deepEqual(JSON.parse(envio.opcoes.body), { obraId: 10 });
  assert.equal(t.obra.reservadaPeloUsuario, true);
  assert.equal(t.obra.disponibilidade.exemplaresDisponiveis, 1);
  assert.equal(t.estados.at(-1).acao, "cancelar");
  assert.equal(t.mensagens.at(-1)[0], "success");
});

test("consulta com reserva própria bloqueia novo POST mesmo com exemplares livres", async () => {
  const t = preparar(); http.responder = () => respostaJson([reserva]);
  await t.controle.verificar(); await t.controle.executar();
  assert.deepEqual(metodos(), ["GET"]);
  assert.equal(t.obra.reservaDoUsuario.id, 21);
  assert.equal(t.obra.disponibilidade.exemplaresDisponiveis, 2);
});

test("visitante não consulta reservas pessoais e pode continuar a leitura pública", async () => {
  const t = preparar({ autenticado: false });
  await t.controle.verificar();
  assert.equal(http.chamadas.length, 0);
  assert.equal(t.obra.reservasConhecidas, true);
  assert.equal(t.obra.reservadaPeloUsuario, false);
  assert.equal(t.estados.at(-1).acao, "reservar");
});

test("consulta lenta bloqueia clique e repetição simultâneos", async () => {
  const t = preparar(); let liberar;
  http.responder = () => new Promise(resolve => { liberar = resolve; });
  const consulta = t.controle.verificar();
  assert.equal(t.estados.at(-1).ocupado, true);
  await t.controle.executar(); await t.controle.verificar();
  assert.deepEqual(metodos(), ["GET"]);
  liberar(respostaJson([])); await consulta;
  assert.equal(t.estados.at(-1).acao, "reservar");
});

test("duplo clique envia um único POST e a confirmação prevalece sobre exemplar livre", async () => {
  const t = preparar({ conhecido: true }); let liberar;
  http.responder = () => new Promise(resolve => { liberar = resolve; });
  const primeiro = t.controle.executar();
  assert.equal(t.estados.at(-1).reservando, true);
  await t.controle.executar(); await t.controle.verificar();
  assert.deepEqual(metodos(), ["POST"]);
  liberar(respostaCriacao()); await primeiro;
  await t.controle.executar();
  assert.deepEqual(metodos(), ["POST"]);
  assert.equal(t.obra.reservadaPeloUsuario, true);
});

test("resposta perdida consulta o estado sem repetir a criação", async () => {
  const t = preparar({ conhecido: true });
  http.responder = (url, opcoes) => {
    if (opcoes.method === "POST") throw new TypeError("Resposta perdida");
    return respostaJson([reserva]);
  };
  await t.controle.executar(); await t.controle.executar();
  assert.deepEqual(metodos(), ["POST", "GET"]);
  assert.equal(t.obra.reservadaPeloUsuario, true);
  assert.equal(t.mensagens.at(-1)[0], "error");
});

test("conflito do servidor é preservado e seguido somente de leitura", async () => {
  const t = preparar({ conhecido: true });
  http.responder = (url, opcoes) => opcoes.method === "POST"
    ? respostaJson({ detail: "Já existe uma reserva ativa para esta obra." }, 409)
    : respostaJson([reserva]);
  await t.controle.executar();
  assert.deepEqual(metodos(), ["POST", "GET"]);
  assert.match(t.mensagens.at(-1)[1], /reserva ativa/);
  assert.equal(t.obra.reservadaPeloUsuario, true);
});

test("falha do comando e da reconciliação mantém só a repetição da consulta", async () => {
  const t = preparar({ conhecido: true });
  http.responder = () => { throw new TypeError("Rede indisponível"); };
  await t.controle.executar();
  assert.deepEqual(metodos(), ["POST", "GET"]);
  assert.equal(t.obra.reservasConhecidas, false);
  http.responder = () => respostaJson([]);
  await t.controle.executar();
  assert.deepEqual(metodos(), ["POST", "GET", "GET"]);
  assert.equal(t.obra.reservadaPeloUsuario, false);
});

test("HTML de proxy não confirma sucesso nem vira mensagem bruta", async () => {
  const t = preparar({ conhecido: true });
  http.responder = (url, opcoes) => opcoes.method === "POST"
    ? new Response("<script>segredo de proxy</script>", { headers: { "Content-Type": "text/html" } })
    : respostaJson([]);
  await t.controle.executar();
  assert.deepEqual(metodos(), ["POST", "GET"]);
  assert.equal(t.obra.reservadaPeloUsuario, false);
  assert.equal(t.mensagens.some(([tipo]) => tipo === "success"), false);
  assert.equal(JSON.stringify(t.mensagens).includes("segredo de proxy"), false);
});

test("sessão expirada redireciona sem consulta adicional nem repetição de POST", async () => {
  const t = preparar({ conhecido: true }); http.responder = () => respostaJson({}, 401);
  await t.controle.executar();
  assert.deepEqual(http.redirecionamentos, ["/login"]);
  assert.deepEqual(metodos(), ["POST"]);
  assert.equal(t.obra.reservasConhecidas, false);
});

test("CSRF ausente impede o envio do pedido", async () => {
  const t = preparar({ conhecido: true }); http.token = "";
  http.responder = () => respostaJson([]);
  await t.controle.executar();
  assert.deepEqual(metodos(), ["GET"]);
  assert.match(t.mensagens.at(-1)[1], /CSRF/);
});

test("resposta pessoal inválida bloqueia pedido sem fabricar ausência", async () => {
  const t = preparar(); http.responder = () => respostaJson({ inesperado: true });
  await t.controle.verificar();
  assert.equal(t.obra.reservasConhecidas, false);
  assert.equal(t.estados.at(-1).acao, "verificar");
  assert.deepEqual(metodos(), ["GET"]);
});

test("resposta antiga não aplica estado de outra obra", async () => {
  const t = preparar(); let liberar;
  http.responder = () => new Promise(resolve => { liberar = resolve; });
  const consulta = t.controle.verificar();
  t.obra = { id: 99, reservasConhecidas: false };
  liberar(respostaJson([reserva])); await consulta;
  assert.equal(t.obra.reservasConhecidas, false);
  assert.equal(t.obra.reservadaPeloUsuario, undefined);
  assert.equal(t.estados.length, 1);
});
