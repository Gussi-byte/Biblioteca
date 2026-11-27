import test from "node:test";
import assert from "node:assert/strict";
import { criarAmbienteHttp, respostaJson } from "../../suporte/ambiente-http.js";
import { enviarMensagemSuporte } from "../../../../main/resources/static/js/portal/suporte/api/envio.js";

const ambiente = criarAmbienteHttp();
const dados = { nome: "Pessoa", email: "pessoa@example.test", telefone: "", assunto: "DUVIDA", mensagem: "Mensagem sintética de suporte com detalhes suficientes para o envio." };

// O transporte usa os metadados CSRF existentes; não tenta reenviar silenciosamente.
test("envio usa POST com CSRF e confirma somente contrato com protocolo", async () => {
  ambiente.responder = () => respostaJson({ protocolo: "fixture", mensagem: "Encaminhada." });
  const resultado = await enviarMensagemSuporte(dados);
  assert.equal(resultado.protocolo, "fixture");
  assert.equal(ambiente.chamadas.length, 1);
  const { url, opcoes } = ambiente.chamadas[0];
  assert.equal(url, "/api/portal/suporte");
  assert.equal(opcoes.headers.get("X-CSRF-TOKEN"), "csrf-fixture");
  assert.equal(opcoes.method, "POST");
  assert.deepEqual(JSON.parse(opcoes.body), dados);
});

test("HTML ou JSON sem protocolo não viram confirmação de envio", async () => {
  ambiente.responder = () => respostaJson({});
  await assert.rejects(enviarMensagemSuporte(dados), /confirmar o envio/);
  assert.equal(ambiente.chamadas.length, 1);
});

test("indisponibilidade conserva mensagem segura do servidor sem retry", async () => {
  ambiente.responder = () => respostaJson({ detail: "Canal indisponível." }, 503);
  await assert.rejects(enviarMensagemSuporte(dados), /Canal indisponível/);
  assert.equal(ambiente.chamadas.length, 1);
});
