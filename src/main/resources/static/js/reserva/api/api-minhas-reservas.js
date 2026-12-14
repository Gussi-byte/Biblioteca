import { validarPagina } from "../../compartilhado/api/paginacao.js";
import { lerRespostaHttp } from "../../compartilhado/api/http.js";
import { requisicaoComCsrf } from "../../compartilhado/api/csrf.js";

function validarId(id) {
  const valor = typeof id === "number" ? id
    : typeof id === "string" && /^[1-9][0-9]*$/.test(id) ? Number(id) : NaN;
  if (!Number.isSafeInteger(valor) || valor <= 0) throw new Error("Identificador de reserva ou obra inválido.");
  return valor;
}

async function listarMinhasReservas({ pagina = 0, tamanho = 20, situacao = "TODAS", signal } = {}) {
  if (!Number.isSafeInteger(pagina) || pagina < 0 || !Number.isSafeInteger(tamanho)
      || tamanho < 1 || tamanho > 50 || pagina * tamanho > 2147483647
      || !["TODAS", "ATIVAS", "ENCERRADAS"].includes(situacao)) {
    throw new Error("Página de reservas inválida.");
  }
  const parametros = new URLSearchParams({ pagina: String(pagina), tamanho: String(tamanho), situacao });
  const resposta = await fetch("/api/reservas/minhas?" + parametros, {
    headers: { Accept: "application/json" },
    credentials: "same-origin", cache: "no-store", signal,
  });
  const reservas = await lerRespostaHttp(resposta, {
    mensagemPadrao: "Não foi possível carregar suas reservas.",
    redirecionarParaLogin: true, exigirJson: true,
  });
  return validarPagina(reservas, 50, "O servidor retornou uma página de reservas inválida.");
}

async function criarMinhaReserva(obraId, { signal } = {}) {
  const id = validarId(obraId);
  const resposta = await requisicaoComCsrf("/api/reservas", {
    method: "POST", signal,
    headers: { "Content-Type": "application/json", Accept: "application/json" },
    body: JSON.stringify({ obraId: id }),
  });
  const reserva = await lerRespostaHttp(resposta, {
    mensagemPadrao: "Não foi possível realizar a reserva.",
    mensagemAcessoNegado: "Seu acesso à biblioteca está suspenso ou não permite reservas. Solicite a reativação à equipe.",
    redirecionarParaLogin: true, exigirJson: true,
  });
  if (!reserva || !Number.isSafeInteger(Number(reserva.id)) || Number(reserva.id) <= 0
      || Number(reserva.obra?.id) !== id || typeof reserva.podeCancelar !== "boolean"
      || !["PENDENTE", "APROVADA"].includes(reserva.status)) {
    throw new Error("Não foi possível confirmar a reserva. Consulte Minhas Reservas antes de tentar novamente.");
  }
  return reserva;
}

async function cancelarMinhaReserva(id, { signal } = {}) {
  const identificador = validarId(id);
  const resposta = await requisicaoComCsrf(`/api/reservas/${identificador}/cancelar`, {
    method: "PATCH", signal,
    headers: { Accept: "application/json" },
  });
  const reserva = await lerRespostaHttp(resposta, {
    mensagemPadrao: "Não foi possível cancelar a reserva.",
    redirecionarParaLogin: true, exigirJson: resposta.status !== 204,
  });
  if (resposta.status !== 204 && (!reserva || Number(reserva.id) !== identificador
      || !["CANCELADA", "EXPIRADA"].includes(reserva.status))) {
    throw new Error("Não foi possível confirmar o cancelamento. Consulte Minhas Reservas antes de tentar novamente.");
  }
  return reserva;
}

async function listarReservasNoAcervo(obras, { signal } = {}) {
  if (!Array.isArray(obras) || obras.length < 1 || obras.length > 36) throw new Error("Recorte de obras inválido.");
  const ids = new Set(obras.map(validarId));
  const parametros = new URLSearchParams();
  for (const id of ids) parametros.append("obras", String(id));
  const resposta = await fetch("/api/reservas/minhas/no-acervo?" + parametros, {
    headers: { Accept: "application/json" }, credentials: "same-origin", cache: "no-store", signal,
  });
  const dados = await lerRespostaHttp(resposta, {
    mensagemPadrao: "Não foi possível verificar suas reservas.", redirecionarParaLogin: true, exigirJson: true,
  });
  if (!Array.isArray(dados) || dados.length > ids.size || dados.some(r =>
    !Number.isSafeInteger(r.id) || r.id <= 0 || !ids.has(r.obraId)
    || typeof r.podeCancelar !== "boolean" || !["PENDENTE", "APROVADA"].includes(r.status))
    || new Set(dados.map(r => r.obraId)).size !== dados.length) {
    throw new Error("O servidor retornou reservas do acervo inválidas.");
  }
  return dados.map(r => ({ id: r.id, status: r.status, podeCancelar: r.podeCancelar, obra: { id: r.obraId } }));
}

export { cancelarMinhaReserva, criarMinhaReserva, listarMinhasReservas, listarReservasNoAcervo };
