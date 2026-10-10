import { lerRespostaHttp } from "../../compartilhado/api/http.js";
import { requisicaoComCsrf } from "../../compartilhado/api/csrf.js";

async function listarMinhasReservas() {
  const resposta = await fetch("/api/reservas/minhas", {
    headers: { Accept: "application/json" },
    credentials: "same-origin",
  });

  return lerRespostaHttp(resposta, {
    mensagemPadrao: `Não foi possível carregar as reservas. HTTP ${resposta.status}`,
    redirecionarParaLogin: true,
  });
}

async function cancelarMinhaReserva(id) {
  const resposta = await requisicaoComCsrf(`/api/reservas/${id}/cancelar`, {
    method: "PATCH",
    headers: { Accept: "application/json" },
  });

  return lerRespostaHttp(resposta, {
    mensagemPadrao: "Não foi possível cancelar a reserva.",
    redirecionarParaLogin: true,
  });
}

export { cancelarMinhaReserva, listarMinhasReservas };
