/** Exercita o painel real: consultas, titularidade via API, estados e respostas concorrentes. */
import assert from "node:assert/strict";
import test from "node:test";
import { iniciarNotificacoes } from "../../../main/resources/static/js/notificacao/componentes/painel-notificacoes.js";
import { criarAmbientePainel } from "./suporte/ambiente-painel.js";

const mensagem = (id = 7) => ({id, tipo: "RESERVA_APROVADA", titulo: "Reserva aprovada",
  mensagem: "Retire a obra.", lida: false, criadoEm: "2026-11-28T12:00:00", link: "/perfil#reservas"});
async function carregar(a, itens = [mensagem()], quantidade = itens.length) {
  iniciarNotificacoes();
  await a.responder(0, itens);
  await a.responder(1, {quantidade});
}

test("repetir inicialização no mesmo componente mantém uma consulta e um polling", t => {
  const a = criarAmbientePainel(t);
  iniciarNotificacoes(); iniciarNotificacoes();
  assert.equal(a.intervalos.size, 1);
  assert.equal(a.chamadas.length, 2, "Uma lista e um contador, sem duplicação");
});

test("renderiza dados como texto e preserva classes, rótulos e contador", async t => {
  const a = criarAmbientePainel(t), item = {...mensagem(), titulo: '<img src=x onerror=alert(1)>', mensagem: "<script>texto</script>"};
  await carregar(a, [item], 105);
  assert.equal(a.list.querySelectorAll("article").length, 1);
  assert.equal(a.list.querySelector(".notification-item__title").textContent, item.titulo);
  assert.equal(a.list.querySelector(".notification-item__message").textContent, item.mensagem);
  assert.equal(a.list.querySelectorAll("img").length, 0);
  assert.equal(a.badge.textContent, "99+");
  assert.equal(a.trigger.getAttribute("aria-label"), "Notificações, 105 não lidas");
  assert.equal(a.list.getAttribute("aria-busy"), "false");
});

test("caixa vazia e carregamento têm mensagens acessíveis", async t => {
  const a = criarAmbientePainel(t);
  iniciarNotificacoes();
  assert.equal(a.list.getAttribute("aria-busy"), "true");
  await a.responder(0, []); await a.responder(1, {quantidade: 0});
  assert.equal(a.list.querySelector("strong").textContent, "Nenhuma notificação");
  assert.equal(a.badge.hidden, true); assert.equal(a["read-all"].disabled, true);
});

test("abrir repetidamente durante carregamento não duplica a lista", t => {
  const a = criarAmbientePainel(t);
  iniciarNotificacoes(); a.trigger.click(); a.trigger.click(); a.trigger.click();
  assert.equal(a.chamadas.length, 2);
  assert.equal(a.trigger.getAttribute("aria-expanded"), "true");
});

test("Escape fecha o painel e devolve o foco ao botão", async t => {
  const a = criarAmbientePainel(t);
  await carregar(a); a.trigger.click();
  a.disparar(a.documento, "keydown", {key: "Escape"});
  assert.equal(a.panel.hidden, true); assert.equal(a.documento.activeElement, a.trigger);
});

test("aba oculta suspende polling e retoma somente uma vez ao voltar", async t => {
  const a = criarAmbientePainel(t);
  await carregar(a);
  a.documento.hidden = true; a.disparar(a.documento, "visibilitychange"); a.executarPolling();
  assert.equal(a.intervalos.size, 0); assert.equal(a.chamadas.length, 2);
  a.documento.hidden = false; a.disparar(a.documento, "visibilitychange");
  a.disparar(a.documento, "visibilitychange");
  assert.equal(a.intervalos.size, 1); assert.equal(a.chamadas.length, 3);
  await a.responder(2, {quantidade: 1});
});

test("sair e restaurar pelo histórico não deixa polling duplicado", async t => {
  const a = criarAmbientePainel(t);
  await carregar(a);
  a.disparar(a.janela, "pagehide");
  assert.equal(a.intervalos.size, 0);
  a.disparar(a.janela, "pageshow"); a.disparar(a.janela, "pageshow");
  assert.equal(a.intervalos.size, 1); assert.equal(a.chamadas.length, 3);
  await a.responder(2, {quantidade: 1});
});

test("contador atrasado não desfaz a leitura de todas já confirmada", async t => {
  const a = criarAmbientePainel(t);
  await carregar(a);
  a.executarPolling(); // O GET fica pendente enquanto o PATCH conclui.
  a["read-all"].click();
  assert.equal(a.chamadas[3].opcoes.method, "PATCH");
  assert.equal(a.chamadas[3].opcoes.headers.get("X-CSRF-TOKEN"), "csrf-fixture");
  await a.responder(3, {quantidade: 1});
  await a.responder(2, {quantidade: 1});
  assert.equal(a.badge.hidden, true);
  assert.equal(a.summary.textContent, "Tudo em dia");
  assert.equal(a.list.querySelector(".notification-item--unread"), null);
});

test("lista atrasada não ressuscita uma notificação excluída", async t => {
  const a = criarAmbientePainel(t);
  await carregar(a); a.trigger.click();
  a.executarPolling(); await a.responder(2, {quantidade: 2});
  assert.equal(a.chamadas.length, 5, "Mudança do contador abre consulta da lista");
  a.list.querySelector(".notification-item__delete").click();
  assert.equal(a.chamadas[5].opcoes.method, "DELETE");
  await a.responder(5, {});
  await a.responder(3, [mensagem()]); await a.responder(4, {quantidade: 2});
  assert.equal(a.list.querySelectorAll("article").length, 0);
  assert.equal(a.badge.textContent, "1", "Duas não lidas menos a exclusão confirmada; a resposta antiga não volta a 2");
});

test("abrir uma notificação marca a leitura e mantém destino interno seguro", async t => {
  const a = criarAmbientePainel(t);
  await carregar(a, [{...mensagem(), link: "https://externo.invalid"}]);
  a.list.querySelector(".notification-item__open").click();
  await a.responder(2, {...mensagem(), lida: true});
  assert.deepEqual(a.destinos, ["/perfil"]);
  assert.equal(a.badge.hidden, true);
});

test("um contador antigo não substitui o contador da lista mais recente", async t => {
  const a = criarAmbientePainel(t);
  await carregar(a);
  a.executarPolling(); // Primeira leitura permanece pendente.
  const agora = Date.now();
  t.mock.method(Date, "now", () => agora + 31_000);
  a.trigger.click(); // A lista expirada solicita também um contador mais recente.
  await a.responder(3, [{...mensagem(), titulo: "Atualizada"}]);
  await a.responder(4, {quantidade: 4});
  await a.responder(2, {quantidade: 1});
  assert.equal(a.badge.textContent, "4");
  assert.equal(a.list.querySelector(".notification-item__title").textContent, "Atualizada");
});

test("falha na lista permite tentar novamente e contador indisponível usa a lista", async t => {
  t.mock.method(console, "error", () => {});
  const a = criarAmbientePainel(t);
  iniciarNotificacoes();
  await a.responder(0, {detail: "Indisponível"}, 503);
  await a.responder(1, {quantidade: 0});
  assert.equal(a.list.querySelector("strong").textContent, "Não foi possível carregar");
  a.list.querySelector(".notification-retry").click();
  await a.responder(2, [mensagem()]);
  await a.responder(3, {detail: "Indisponível"}, 503);
  assert.equal(a.list.querySelectorAll("article").length, 1);
  assert.equal(a.badge.textContent, "1");
});

test("clique externo fecha e datas inválidas não exibem texto quebrado", async t => {
  const a = criarAmbientePainel(t);
  await carregar(a, [{...mensagem(), criadoEm: "data-inválida"}]); a.trigger.click();
  assert.equal(a.list.querySelector(".notification-item__time"), null);
  a.disparar(a.documento, "click", {target: a.documento.createElement("div")});
  assert.equal(a.panel.hidden, true);
});

test("polling aguarda a alteração terminar e volta a consultar depois", async t => {
  const a = criarAmbientePainel(t);
  await carregar(a); a["read-all"].click();
  a.executarPolling(); a.executarPolling();
  assert.equal(a.chamadas.length, 3, "Nenhum GET durante o PATCH");
  await a.responder(2, {quantidade: 1});
  a.executarPolling(); assert.equal(a.chamadas.length, 4);
  await a.responder(3, {quantidade: 0});
});

test("exclusão recusada mantém a mensagem, reabilita o botão e permite novas consultas", async t => {
  t.mock.method(console, "error", () => {});
  const a = criarAmbientePainel(t);
  await carregar(a);
  const botao = a.list.querySelector(".notification-item__delete");
  botao.click(); await a.responder(2, {detail: "Acesso negado"}, 403);
  assert.equal(a.list.querySelectorAll("article").length, 1);
  assert.equal(botao.disabled, false);
  assert.equal(a.documento.body.querySelector(".toast__message").textContent, "Não foi possível excluir a notificação.");
  a.executarPolling(); assert.equal(a.chamadas.length, 4);
  await a.responder(3, {quantidade: 1});
});

test("página sem central ou com estrutura incompleta pode iniciar depois sem ficar bloqueada", t => {
  t.mock.method(console, "warn", () => {});
  const a = criarAmbientePainel(t), buscar = a.documento.querySelector;
  a.documento.querySelector = () => null; iniciarNotificacoes();
  assert.equal(a.chamadas.length, 0);
  a.documento.querySelector = buscar;
  const buscarNoCentro = a.centro.querySelector;
  a.centro.querySelector = () => null; iniciarNotificacoes();
  assert.equal(a.chamadas.length, 0);
  a.centro.querySelector = buscarNoCentro; iniciarNotificacoes();
  assert.equal(a.chamadas.length, 2); assert.equal(a.intervalos.size, 1);
});
