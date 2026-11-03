import { requisicaoComCsrf } from "../../compartilhado/api/csrf.js";
import { lerRespostaHttp } from "../../compartilhado/api/http.js";

async function obterJson(url) {
  const resposta = await fetch(url, {
    credentials: "same-origin",
    headers: { Accept: "application/json" },
  });
  return lerRespostaHttp(resposta, { redirecionarParaLogin: true });
}

function obterUsuarioAtual() {
  return obterJson("/api/usuarios/me");
}

async function atualizarUsuarioAtual(dados, signal) {
  const resposta = await requisicaoComCsrf("/api/usuarios/me", {
    method: "PUT",
    credentials: "same-origin",
    headers: {
      Accept: "application/json",
      "Content-Type": "application/json",
    },
    body: JSON.stringify(dados),
    signal,
  });
  return lerRespostaHttp(resposta, { redirecionarParaLogin: true });
}

function listarEmprestimosAtuais() {
  return obterJson("/api/emprestimos/me");
}

function listarRenovacoesAtuais() {
  return obterJson("/api/renovacoes/me");
}

async function solicitarRenovacaoEmprestimo(emprestimoId) {
  const resposta = await requisicaoComCsrf(
    `/api/renovacoes/emprestimos/${emprestimoId}`,
    {
      method: "POST",
      credentials: "same-origin",
      headers: { Accept: "application/json" },
    },
  );
  return lerRespostaHttp(resposta, {
    mensagemAcessoNegado:
      "Seu acesso à biblioteca está suspenso ou não permite renovações. Solicite a reativação à equipe.",
    redirecionarParaLogin: true,
  });
}

export {
  atualizarUsuarioAtual,
  listarEmprestimosAtuais,
  listarRenovacoesAtuais,
  obterUsuarioAtual,
  solicitarRenovacaoEmprestimo,
};
