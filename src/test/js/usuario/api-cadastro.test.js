import assert from "node:assert/strict";
import test from "node:test";
import { cadastrarConta } from "../../../main/resources/static/js/usuario/api/cadastro.js";
import { criarAmbienteHttp } from "../suporte/ambiente-http.js";
const http = criarAmbienteHttp();

// O sucesso exige confirmação do servidor; HTML de login nunca representa uma conta criada.
test("cadastro exige 201 e ID, preservando CSRF e o texto enviado", async () => {
  http.responder = () => Response.json({ id: 21, perfil: "LEITOR" }, { status: 201 });
  assert.equal((await cadastrarConta({ nomeUsuario: "Pessoa", senha: "sintetica" })).id, 21);
  assert.equal(http.chamadas[0].opcoes.headers.get("X-CSRF-TOKEN"), http.token);
  assert.equal(http.chamadas[0].opcoes.headers.get("Accept"), "application/json");
});
for (const [nome, responder] of [
  ["HTML 200", () => new Response("<html>Login</html>", { headers: { "Content-Type": "text/html" } })],
  ["JSON 200", () => Response.json({ id: 1 })],
  ["ID ausente", () => Response.json({}, { status: 201 })],
  ["ID inválido", () => Response.json({ id: -1 }, { status: 201 })],
  ["JSON truncado", () => new Response("{", { status: 201, headers: { "Content-Type": "application/json" } })],
]) test("não confirma criação com " + nome, async () => {
  http.responder = responder;
  await assert.rejects(cadastrarConta({}), /inesperada|não confirmou/);
});
test("sobrecarga mantém aviso humano e não é reenviada automaticamente", async () => {
  http.responder = () => Response.json({ mensagem: "Aguarde alguns segundos e tente novamente." }, { status: 429 });
  await assert.rejects(cadastrarConta({}), /Aguarde/);
  assert.equal(http.chamadas.length, 1);
});
test("timeout informa resultado incerto sem reenviar dados", async () => {
  http.responder = () => { throw new DOMException("Tempo esgotado", "TimeoutError"); };
  await assert.rejects(cadastrarConta({}), /Verifique se consegue entrar/);
  assert.equal(http.chamadas.length, 1);
});

test("timeout durante a leitura do corpo também informa resultado incerto", async () => {
  http.responder = () => {
    const resposta = Response.json({ id: 21 }, { status: 201 });
    resposta.text = async () => { throw new DOMException("Tempo esgotado", "TimeoutError"); };
    return resposta;
  };
  await assert.rejects(cadastrarConta({}), /Verifique se consegue entrar/);
  assert.equal(http.chamadas.length, 1);
});
