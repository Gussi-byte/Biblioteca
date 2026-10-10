import { lerRespostaHttp } from "../../compartilhado/api/http.js";
import { requisicaoComCsrf } from "../../compartilhado/api/csrf.js";

const ENDPOINT = "/api/notificacoes";

async function requisicao(url, opcoes = {}) {
  const headers = new Headers(opcoes.headers || {});
  headers.set("Accept", "application/json");

  const resposta = await requisicaoComCsrf(url, { ...opcoes, headers });
  return lerRespostaHttp(resposta);
}

function listarNotificacoes() {
  return requisicao(ENDPOINT);
}

async function contarNotificacoesNaoLidas() {
  const corpo = await requisicao(`${ENDPOINT}/nao-lidas/contagem`);
  return Math.max(0, Number(corpo?.quantidade) || 0);
}

function marcarNotificacaoComoLida(id) {
  return requisicao(`${ENDPOINT}/${id}/ler`, { method: "PATCH" });
}

function excluirNotificacao(id) {
  return requisicao(`${ENDPOINT}/${id}`, { method: "DELETE" });
}

function marcarTodasNotificacoesComoLidas() {
  return requisicao(`${ENDPOINT}/ler-todas`, { method: "PATCH" });
}

export {
  contarNotificacoesNaoLidas,
  excluirNotificacao,
  listarNotificacoes,
  marcarNotificacaoComoLida,
  marcarTodasNotificacoesComoLidas,
};
