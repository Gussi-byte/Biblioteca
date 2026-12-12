import assert from "node:assert/strict";
import test from "node:test";
import { criarAcoesReservaAcervo } from "../../../main/resources/static/js/acervo/componentes/catalogo/acoes-reserva-acervo.js";
import { obterAcaoReservaAcervo } from "../../../main/resources/static/js/acervo/regras/regras-reserva-acervo.js";

function preparar(ajustes = {}) {
  const reserva = { id: 21, status: "PENDENTE", podeCancelar: true, obra: { id: 10, titulo: "Obra de teste" } };
  const obra = { id: 10, status: "RESERVADO", reservasConhecidas: true, reservadaPeloUsuario: true, reservaDoUsuario: reserva };
  const mensagens = [], chamadas = [], focos = [];
  const texto = { textContent: "Cancelar reserva" }, icone = { className: "fa-regular fa-circle-xmark" };
  const botao = { isConnected: true, disabled: false, atributos: new Map(),
    querySelector: s => s === "span" ? texto : icone,
    toggleAttribute(nome, valor) { if (valor) this.atributos.set(nome, ""); else this.atributos.delete(nome); } };
  let callbacks, contexto, leituras = 0;
  const acao = criarAcoesReservaAcervo({
    obterObra: id => id === 10 ? obra : null,
    atualizarAcervo: async () => { leituras++; if (ajustes.atualizar) return ajustes.atualizar(obra); obra.reservasConhecidas = true; },
    focarAcao: id => focos.push(id),
    criar: async id => { chamadas.push(["criar", id]); return ajustes.criar ? ajustes.criar() : reserva; },
    cancelar: async id => { chamadas.push(["cancelar", id]); return ajustes.cancelar ? ajustes.cancelar() : { id: 21, status: "CANCELADA" }; },
    criarConfirmacao: opcoes => { callbacks = opcoes; return { abrir: ctx => { contexto = ctx; return true; } }; },
    informar: (...args) => mensagens.push(args),
  });
  return { acao, obra, reserva, botao, mensagens, chamadas, focos, get leituras() { return leituras; },
    get callbacks() { return callbacks; }, get contexto() { return contexto; } };
}

test("abrir confirmação não envia PATCH; confirmar usa o ID da reserva", async () => {
  const t = preparar({ atualizar: obra => { obra.status = "EMPRESTADO"; obra.reservasConhecidas = true; } });
  t.acao.abrirCancelamento(10, t.botao);
  assert.equal(t.chamadas.length, 0);
  assert.equal(t.contexto.reserva.id, 21);
  await t.callbacks.aoConfirmar(t.contexto);
  t.callbacks.restaurarFoco(t.contexto);
  assert.deepEqual(t.chamadas, [["cancelar", 21]]);
  assert.equal(t.leituras, 1);
  assert.equal(t.obra.status, "EMPRESTADO");
  assert.equal(obterAcaoReservaAcervo(t.obra), "indisponivel");
  assert.equal(t.mensagens[0][0], "success");
  assert.deepEqual(t.focos, [10]);
});

test("erro de atualização após cancelamento confirmado é aviso, sem repetir PATCH", async () => {
  const t = preparar({ atualizar: () => { throw new Error("leitura indisponível"); } });
  t.acao.abrirCancelamento(10, t.botao);
  await t.callbacks.aoConfirmar(t.contexto);
  assert.deepEqual(t.chamadas, [["cancelar", 21]]);
  assert.equal(t.leituras, 1);
  assert.equal(obterAcaoReservaAcervo(t.obra), "verificar");
  assert.equal(t.mensagens[0][0], "warning");
  assert.match(t.mensagens[0][1], /cancelada com sucesso/);
});

test("mudança entre abertura e confirmação não cancela outra reserva", async () => {
  const t = preparar();
  t.acao.abrirCancelamento(10, t.botao);
  t.obra.reservaDoUsuario = { ...t.reserva, id: 99 };
  await assert.rejects(t.callbacks.aoConfirmar(t.contexto), /situação.*mudou/);
  assert.equal(t.chamadas.length, 0);
});

test("sem permissão ou consulta confirmada não abre confirmação", () => {
  for (const alteracao of [{ reservasConhecidas: false }, { reservaDoUsuario: { id: 21, status: "PENDENTE", podeCancelar: false } }]) {
    const t = preparar();
    Object.assign(t.obra, alteracao);
    t.acao.abrirCancelamento(10, t.botao);
    assert.equal(t.contexto, undefined);
    assert.equal(t.chamadas.length, 0);
  }
});

test("duplo clique durante envio produz apenas um comando", async () => {
  let liberar;
  const espera = new Promise(r => { liberar = r; });
  const t = preparar({ criar: () => espera });
  Object.assign(t.obra, { status: "DISPONIVEL", reservaDoUsuario: null, reservadaPeloUsuario: false });
  const primeiro = t.acao.reservar(10, t.botao);
  assert.equal(t.botao.disabled, true);
  await t.acao.reservar(10, t.botao);
  assert.equal(t.chamadas.length, 1);
  liberar(t.reserva);
  await primeiro;
  assert.equal(t.botao.disabled, false);
  assert.equal(t.botao.atributos.has("aria-busy"), false);
});

test("resposta perdida consulta o estado, sem repetir criação", async () => {
  const t = preparar({ criar: () => { throw new Error("Tempo de resposta esgotado"); },
    atualizar: obra => Object.assign(obra, { reservaDoUsuario: t.reserva, reservadaPeloUsuario: true, reservasConhecidas: true }) });
  Object.assign(t.obra, { status: "DISPONIVEL", reservaDoUsuario: null, reservadaPeloUsuario: false });
  await t.acao.reservar(10, t.botao);
  assert.deepEqual(t.chamadas, [["criar", 10]]);
  assert.equal(t.leituras, 1);
  assert.equal(obterAcaoReservaAcervo(t.obra), "cancelar");
  assert.equal(t.mensagens[0][0], "error");
});

test("conflito do cancelamento é preservado e seguido apenas por leitura", async () => {
  const t = preparar({ cancelar: () => { throw new Error("A reserva já foi atendida."); },
    atualizar: obra => Object.assign(obra, { reservaDoUsuario: null, reservadaPeloUsuario: false, status: "EMPRESTADO" }) });
  t.acao.abrirCancelamento(10, t.botao);
  await assert.rejects(t.callbacks.aoConfirmar(t.contexto), /atendida/);
  assert.equal(t.leituras, 1);
  assert.deepEqual(t.chamadas, [["cancelar", 21]]);
});

test("prazo encerrado pelo servidor é informado como expiração", async () => {
  const t = preparar({ cancelar: () => ({ id: 21, status: "EXPIRADA" }) });
  t.acao.abrirCancelamento(10, t.botao);
  await t.callbacks.aoConfirmar(t.contexto);
  assert.equal(t.mensagens[0][0], "info");
  assert.match(t.mensagens[0][1], /prazo.*terminado/);
});

test("sessão expirada não provoca nova consulta nem repete o comando", async () => {
  const t = preparar({ cancelar: () => { throw new Error("Sessão expirada."); } });
  t.acao.abrirCancelamento(10, t.botao);
  await assert.rejects(t.callbacks.aoConfirmar(t.contexto), /Sessão expirada/);
  assert.equal(t.leituras, 0);
  assert.equal(t.chamadas.length, 1);
});
