/** Exercita o cliente real: envio só é confirmado com JSON, sessão válida e CSRF. */
import assert from "node:assert/strict";
import test from "node:test";
import { enviarMensagemUsuario } from "../../../../main/resources/static/js/usuario/gestao/api/api-gestao-usuarios.js";
import { criarAmbienteHttp } from "../../suporte/ambiente-http.js";
const http = criarAmbienteHttp();

test("envia texto literal com CSRF e contexto da página e recebe a confirmação", async () => {
  const dados = { id: 9, tipo: "AVISO_ADMINISTRATIVO", mensagem: "<b>Leitura</b>" };
  http.responder = () => Response.json(dados, { status: 201 });
  assert.deepEqual(await enviarMensagemUsuario(7, dados.mensagem), dados);
  const { url, opcoes } = http.chamadas[0];
  assert.equal(url, "/api/gestao/usuarios/7/notificacoes");
  assert.equal(opcoes.method, "POST");
  assert.equal(opcoes.headers.get("X-CSRF-TOKEN"), http.token);
  assert.equal(opcoes.headers.get("X-Contexto-Navegacao"), "biblioteca-fixture");
  assert.equal(opcoes.headers.get("Accept"), "application/json");
  assert.deepEqual(JSON.parse(opcoes.body), { mensagem: dados.mensagem });
});

test("recusa envio sem CSRF antes de chamar a rede", async () => {
  http.token = "";
  await assert.rejects(enviarMensagemUsuario(7, "Olá"), /CSRF/);
  assert.equal(http.chamadas.length, 0);
});

test("preserva a recusa do servidor para ser exibida dentro do diálogo", async () => {
  http.responder = () => Response.json({ mensagem: "Usuário não encontrado nesta unidade." }, { status: 403 });
  await assert.rejects(enviarMensagemUsuario(7, "Olá"), /nesta unidade/);
});

test("página de login após expiração não é confirmação de envio", async () => {
  http.responder = () => {
    const r = new Response("<html>Login</html>", { headers: { "Content-Type": "text/html" } });
    Object.defineProperties(r, { redirected: { value: true }, url: { value: "http://localhost/login?expirou" } });
    return r;
  };
  await assert.rejects(enviarMensagemUsuario(7, "Olá"), /Sessão expirada/);
  assert.deepEqual(http.redirecionamentos, []);
});

for (const [nome, resposta] of [
  ["HTML de erro com HTTP 200", () => new Response("<html>Falha</html>", { headers: { "Content-Type": "text/html" } })],
  ["JSON inválido", () => new Response("{", { headers: { "Content-Type": "application/json" } })],
]) {
  test("não confirma envio ao receber " + nome, async () => {
    http.responder = resposta;
    await assert.rejects(enviarMensagemUsuario(7, "Olá"), /resposta inesperada/i);
  });
}

test("conflito de contexto mantém a orientação do servidor e não é repetido automaticamente", async () => {
  http.responder = () => Response.json({ codigo: "NAVIGATION_CONTEXT_CHANGED",
    mensagem: "A conta ou biblioteca mudou em outra aba. Atualize esta página antes de continuar." }, { status: 409 });
  await assert.rejects(enviarMensagemUsuario(7, "Olá"), /Atualize esta página/);
  assert.equal(http.chamadas.length, 1);
});

// Um proxy pode rotular HTML/JSON truncado como JSON; o corpo bruto não deve virar aviso ao usuário.
for (const [nome, corpo] of [
  ["JSON truncado", '{"detail":"trecho privado"'],
  ["HTML rotulado como JSON", "<html>trecho privado</html>"],
  ["texto JSON isolado", JSON.stringify("trecho privado")],
  ["lista JSON", JSON.stringify(["trecho privado"])],
]) {
  test("erro com " + nome + " usa a orientação padrão sem expor o corpo", async () => {
    http.responder = () => new Response(corpo, {
      status: 502, headers: { "Content-Type": "application/problem+json" },
    });
    await assert.rejects(enviarMensagemUsuario(7, "Olá"), erro => {
      assert.match(erro.message, /Não foi possível enviar a mensagem/);
      assert.doesNotMatch(erro.message, /trecho privado|<html>/);
      return true;
    });
    assert.equal(http.chamadas.length, 1);
  });
}
