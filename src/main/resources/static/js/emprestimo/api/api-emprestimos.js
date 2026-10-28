import { lerRespostaHttp } from "../../compartilhado/api/http.js";
import { requisicaoComCsrf } from "../../compartilhado/api/csrf.js";

const ENDPOINT_EMPRESTIMOS = "/api/emprestimos";

async function listarEmprestimos() {
  const resposta = await fetch(ENDPOINT_EMPRESTIMOS, {
    headers: { Accept: "application/json" },
  });

  return lerRespostaHttp(resposta);
}

async function obterOpcoesEmprestimo() {
  const resposta = await fetch(`${ENDPOINT_EMPRESTIMOS}/opcoes`, {
    headers: { Accept: "application/json" },
  });

  return lerRespostaHttp(resposta);
}

async function criarEmprestimo(dados) {
  const resposta = await requisicaoComCsrf(ENDPOINT_EMPRESTIMOS, {
    method: "POST",
    headers: {
      "Content-Type": "application/json",
      Accept: "application/json",
    },
    body: JSON.stringify(dados),
  });

  return lerRespostaHttp(resposta);
}

async function listarReservasAprovadas() {
  const resposta = await fetch(`${ENDPOINT_EMPRESTIMOS}/reservas-aprovadas`, {
    headers: { Accept: "application/json" },
  });

  return lerRespostaHttp(resposta);
}

async function atenderReserva(reservaId, dados) {
  const resposta = await requisicaoComCsrf(
    `${ENDPOINT_EMPRESTIMOS}/reservas/${reservaId}/atender`,
    {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        Accept: "application/json",
      },
      body: JSON.stringify(dados),
    },
  );

  return lerRespostaHttp(resposta);
}

async function excluirEmprestimo(id) {
  const resposta = await requisicaoComCsrf(`${ENDPOINT_EMPRESTIMOS}/${id}`, {
    method: "DELETE",
    headers: { Accept: "application/json" },
  });

  return lerRespostaHttp(resposta);
}

async function devolverEmprestimo(id) {
  const resposta = await requisicaoComCsrf(
    `${ENDPOINT_EMPRESTIMOS}/${id}/devolver`,
    {
      method: "PATCH",
      headers: { Accept: "application/json" },
    },
  );

  return lerRespostaHttp(resposta);
}

export {
  atenderReserva,
  criarEmprestimo,
  devolverEmprestimo,
  excluirEmprestimo,
  listarEmprestimos,
  listarReservasAprovadas,
  obterOpcoesEmprestimo,
};
