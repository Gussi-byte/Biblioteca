import { resumirDisponibilidadeFisica } from "./regras-exibicao-acervo.js";
import { obterIdsDeObrasReservadas } from "../../reserva/regras/regras-reservas.js";

/** Vincula somente as reservas ativas retornadas para a sessão e biblioteca atuais. */
export function vincularReservasDoAcervo(obras, reservas) {
  if (!Array.isArray(reservas)) throw new Error("Não foi possível verificar suas reservas.");
  const reservadas = obterIdsDeObrasReservadas(reservas);
  const porObra = new Map();
  for (const reserva of reservas) {
    const obraId = Number(reserva?.obra?.id), reservaId = Number(reserva?.id);
    if (reservadas.has(obraId) && ["PENDENTE", "APROVADA"].includes(reserva?.status)
        && Number.isSafeInteger(reservaId) && reservaId > 0 && !porObra.has(obraId)) {
      porObra.set(obraId, reserva);
    }
  }
  for (const obra of obras) {
    obra.reservadaPeloUsuario = reservadas.has(Number(obra.id));
    obra.reservaDoUsuario = porObra.get(Number(obra.id)) || null;
    obra.reservasConhecidas = true;
  }
}

export function marcarReservasDesconhecidas(obras) {
  for (const obra of obras) obra.reservasConhecidas = false;
}

/** A ação pessoal tem prioridade mesmo quando há outros exemplares disponíveis. */
export function obterAcaoReservaAcervo(obra) {
  if (!obra || obra.reservasConhecidas === false) return "verificar";
  if (obra.reservadaPeloUsuario || obra.reservaDoUsuario) {
    const reserva = obra.reservaDoUsuario;
    return reserva?.podeCancelar === true && ["PENDENTE", "APROVADA"].includes(reserva.status)
      && Number.isSafeInteger(Number(reserva.id)) && Number(reserva.id) > 0 ? "cancelar" : "reservada";
  }
  return obra.status === "DISPONIVEL" ? "reservar" : "indisponivel";
}

/** Na estante, a ação pessoal também exige disponibilidade física confirmada. */
export function obterAcaoReservaEstante(obra) {
  const acao = obterAcaoReservaAcervo(obra);
  return acao === "reservar" && !resumirDisponibilidadeFisica(obra?.disponibilidade).podeReservar
    ? "indisponivel" : acao;
}
