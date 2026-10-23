const STATUS_RESERVA_ATIVA = new Set(["PENDENTE", "APROVADA"]);

function obterIdsDeObrasReservadas(reservas) {
  if (!Array.isArray(reservas)) return new Set();

  return new Set(
    reservas
      .filter((reserva) => STATUS_RESERVA_ATIVA.has(reserva?.status))
      .map((reserva) => Number(reserva?.obra?.id))
      .filter((obraId) => Number.isInteger(obraId) && obraId > 0),
  );
}

export { obterIdsDeObrasReservadas };
