import assert from "node:assert/strict";
import test from "node:test";
import { criarApresentacaoEstante } from "../../../main/resources/static/js/acervo/componentes/estante/apresentacao-estante.js";

function preparar() {
  const botao = { dataset: {}, atributos: new Map(),
    setAttribute(nome, valor) { this.atributos.set(nome, valor); },
    removeAttribute(nome) { this.atributos.delete(nome); } };
  const texto = { textContent: "" };
  const documento = { getElementById: () => null,
    querySelector: s => s === ".book-actions .primary-btn" ? botao
      : s === ".availability-btn .action-copy strong" ? texto : null };
  return { botao, texto, apresentacao: criarApresentacaoEstante(documento) };
}
const obra = ajustes => ({ id: 10, status: "DISPONIVEL", reservasConhecidas: true,
  reservadaPeloUsuario: false,
  disponibilidade: { totalExemplares: 2, exemplaresDisponiveis: 1, podeReservar: true }, ...ajustes });

test("reserva própria prevalece sobre outro exemplar disponível e o status público", () => {
  const t = preparar();
  t.apresentacao.aplicarStatus(obra({ reservadaPeloUsuario: true }));
  assert.equal(t.botao.disabled, true);
  assert.equal(t.texto.textContent, "Obra reservada");
  assert.equal(t.botao.dataset.status, "RESERVADO");
  assert.match(t.botao.atributos.get("aria-label"), /por você/);
});

test("estado pessoal desconhecido oferece somente nova verificação", () => {
  const t = preparar();
  t.apresentacao.aplicarStatus(obra({ reservasConhecidas: false }));
  assert.equal(t.texto.textContent, "Verificar reserva");
  assert.equal(t.botao.dataset.acao, "verificar");
  assert.equal(t.botao.disabled, false);
  assert.match(t.botao.atributos.get("aria-label"), /Verificar/);
});

test("consulta e envio em andamento bloqueiam a ação e indicam atividade", () => {
  const t = preparar();
  t.apresentacao.aplicarStatus(obra({ reservasConhecidas: false }), { ocupado: true });
  assert.equal(t.botao.disabled, true);
  assert.equal(t.texto.textContent, "Verificando...");
  assert.equal(t.botao.atributos.get("aria-busy"), "true");
  t.apresentacao.aplicarStatus(obra(), { ocupado: true, reservando: true });
  assert.equal(t.texto.textContent, "Reservando...");
  t.apresentacao.aplicarStatus(obra());
  assert.equal(t.botao.disabled, false);
  assert.equal(t.botao.atributos.has("aria-busy"), false);
});

test("disponibilidade física insuficiente não oferece reserva mesmo com sessão confirmada", () => {
  const t = preparar();
  for (const ajustes of [{ disponibilidade: undefined },
    { disponibilidade: { totalExemplares: 2, exemplaresDisponiveis: 0, podeReservar: true } },
    { status: "REVISAO" }]) {
    t.apresentacao.aplicarStatus(obra(ajustes));
    assert.equal(t.botao.disabled, true);
    assert.equal(t.texto.textContent, "Obra indisponível");
  }
});

test("erro público encerra indicação de atividade e bloqueia ações", () => {
  const t = preparar();
  t.apresentacao.aplicarStatus(obra({ reservasConhecidas: false }), { ocupado: true });
  t.apresentacao.renderizarErro();
  assert.equal(t.botao.disabled, true);
  assert.equal(t.botao.atributos.has("aria-busy"), false);
  assert.equal(t.botao.dataset.acao, "nenhuma");
});
