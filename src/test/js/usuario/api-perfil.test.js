/** Perfil: consulta da própria conta, edição cancelável e solicitação de renovação. */
import assert from "node:assert/strict";
import test from "node:test";
import {
  atualizarUsuarioAtual,
  listarEmprestimosAtuais,
  listarRenovacoesAtuais,
  obterUsuarioAtual,
  solicitarRenovacaoEmprestimo,
} from "../../../main/resources/static/js/usuario/api/api-perfil.js";
import {
  criarAmbienteHttp,
  respostaJson as json,
} from "../suporte/ambiente-http.js";

// O suporte prepara a página e a rede antes de cada caso e restaura tudo depois.
const http = criarAmbienteHttp();

for (const [nome, executar, url] of [
  ["identidade", obterUsuarioAtual, "/api/usuarios/me"],
  ["empréstimos", listarEmprestimosAtuais, "/api/emprestimos/me"],
  ["renovações", listarRenovacoesAtuais, "/api/renovacoes/me"],
]) {
  // As três consultas usam a conta da sessão, sem receber o ID de outra pessoa.
  test(`perfil consulta ${nome} com a sessão do titular`, async () => {
    http.responder = () => json([{ id: 7 }]);
    assert.deepEqual(await executar(), [{ id: 7 }]);
    assert.equal(http.chamadas[0].url, url);
    assert.equal(http.chamadas[0].opcoes.credentials, "same-origin");
  });
}

test("edição de perfil preserva os dados, o CSRF e o sinal de cancelamento", async () => {
  // Prepara a edição e um sinal que permite abandonar uma requisição antiga.
  const dados = { nome: "Pessoa de teste", telefone: "62999999999" };
  const controle = new AbortController();
  await atualizarUsuarioAtual(dados, controle.signal);
  const { url, opcoes } = http.chamadas[0];
  assert.equal(url, "/api/usuarios/me");
  assert.equal(opcoes.method, "PUT");
  assert.equal(opcoes.credentials, "same-origin");
  assert.equal(opcoes.signal, controle.signal);
  assert.deepEqual(JSON.parse(opcoes.body), dados);
  assert.equal(opcoes.headers.get("X-CSRF-TOKEN"), http.token);
});

test("renovação recusada por suspensão apresenta orientação e mantém a sessão", async () => {
  // Uma recusa genérica do servidor precisa virar uma orientação compreensível.
  http.responder = () => json({ detail: "Forbidden" }, 403);
  await assert.rejects(
    solicitarRenovacaoEmprestimo(31),
    /acesso à biblioteca está suspenso/,
  );
  assert.deepEqual(http.redirecionamentos, []);
});

test("pedido de renovação usa o empréstimo escolhido e preserva a resposta", async () => {
  // A solicitação pendente devolvida pelo servidor não pode virar uma renovação já aprovada.
  http.responder = () => json({ id: 42, status: "PENDENTE" }, 201);
  assert.deepEqual(await solicitarRenovacaoEmprestimo(31), {
    id: 42,
    status: "PENDENTE",
  });
  assert.equal(http.chamadas[0].url, "/api/renovacoes/emprestimos/31");
  assert.equal(http.chamadas[0].opcoes.method, "POST");
  assert.equal(http.chamadas[0].opcoes.credentials, "same-origin");
  assert.equal(http.chamadas[0].opcoes.headers.get("X-CSRF-TOKEN"), http.token);
});
