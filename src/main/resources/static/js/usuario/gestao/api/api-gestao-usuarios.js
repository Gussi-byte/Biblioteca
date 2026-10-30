import { requisicaoComCsrf } from "../../../compartilhado/api/csrf.js";
import { lerRespostaHttp } from "../../../compartilhado/api/http.js";

const ENDPOINT = "/api/gestao/usuarios";

async function listarUsuarios() {
  const resposta = await fetch(ENDPOINT, {
    headers: { Accept: "application/json" },
  });
  return lerRespostaHttp(resposta, { redirecionarParaLogin: true });
}

async function consultarHistoricoUsuario(usuarioId) {
  const resposta = await fetch(`${ENDPOINT}/${usuarioId}/historico`, {
    headers: { Accept: "application/json" },
  });
  return lerRespostaHttp(resposta, { redirecionarParaLogin: true });
}

async function enviarMensagemUsuario(usuarioId, mensagem) {
  const resposta = await requisicaoComCsrf(
    `${ENDPOINT}/${usuarioId}/notificacoes`,
    {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ mensagem }),
    },
  );
  return lerRespostaHttp(resposta);
}

async function reverterAlteracaoUsuario(usuarioId, alteracaoId) {
  const resposta = await requisicaoComCsrf(
    `${ENDPOINT}/${usuarioId}/historico/${alteracaoId}/reverter`,
    { method: "POST" },
  );
  return lerRespostaHttp(resposta);
}

async function alterarPerfilUsuario(usuarioId, perfil) {
  const resposta = await requisicaoComCsrf(`${ENDPOINT}/${usuarioId}/perfil`, {
    method: "PATCH",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ perfil }),
  });
  return lerRespostaHttp(resposta);
}

async function alterarStatusUsuario(usuarioId, ativo) {
  const resposta = await requisicaoComCsrf(`${ENDPOINT}/${usuarioId}/status`, {
    method: "PATCH",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ ativo }),
  });
  return lerRespostaHttp(resposta);
}

async function consultarExclusaoUsuario(usuarioId) {
  const resposta = await fetch(`${ENDPOINT}/${usuarioId}/exclusao`, {
    headers: { Accept: "application/json" },
  });
  return lerRespostaHttp(resposta, { redirecionarParaLogin: true });
}

async function excluirUsuario(usuarioId) {
  const resposta = await requisicaoComCsrf(`${ENDPOINT}/${usuarioId}`, {
    method: "DELETE",
  });
  return lerRespostaHttp(resposta);
}

export {
  alterarPerfilUsuario,
  alterarStatusUsuario,
  consultarExclusaoUsuario,
  consultarHistoricoUsuario,
  enviarMensagemUsuario,
  excluirUsuario,
  listarUsuarios,
  reverterAlteracaoUsuario,
};
