import { lerRespostaHttp } from "../../compartilhado/api/http.js";
import { requisicaoComCsrf } from "../../compartilhado/api/csrf.js";

const ENDPOINT_RESERVAS = "/api/admin/reservas";
const ENDPOINT_RENOVACOES = "/api/admin/renovacoes";

async function listarSolicitacoesPendentes() {
  const [respostaReservas, respostaRenovacoes] = await Promise.all([
    fetch(ENDPOINT_RESERVAS, {
      headers: { Accept: "application/json" },
      credentials: "same-origin",
    }),
    fetch(`${ENDPOINT_RENOVACOES}/pendentes`, {
      headers: { Accept: "application/json" },
      credentials: "same-origin",
    }),
  ]);

  const [reservas, renovacoes] = await Promise.all([
    lerRespostaHttp(respostaReservas),
    lerRespostaHttp(respostaRenovacoes),
  ]);

  return {
    reservas: Array.isArray(reservas) ? reservas : [],
    renovacoes: Array.isArray(renovacoes) ? renovacoes : [],
  };
}

async function decidirReserva(id, acao) {
  const resposta = await requisicaoComCsrf(
    `${ENDPOINT_RESERVAS}/${id}/${acao}`,
    { method: "PATCH", headers: { Accept: "application/json" } },
  );
  return lerRespostaHttp(resposta);
}

async function decidirRenovacao(id, acao, dados) {
  const resposta = await requisicaoComCsrf(
    `${ENDPOINT_RENOVACOES}/${id}/${acao}`,
    {
      method: "PATCH",
      headers: {
        Accept: "application/json",
        "Content-Type": "application/json",
      },
      body: JSON.stringify(dados),
    },
  );
  return lerRespostaHttp(resposta);
}

export { decidirRenovacao, decidirReserva, listarSolicitacoesPendentes };
