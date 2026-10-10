function formatarDataParaInput(data) {
  const ano = data.getFullYear();
  const mes = String(data.getMonth() + 1).padStart(2, "0");
  const dia = String(data.getDate()).padStart(2, "0");

  return `${ano}-${mes}-${dia}`;
}

function formatarData(valor, alternativa = "—") {
  if (!valor) return alternativa;

  const somenteData = /^\d{4}-\d{2}-\d{2}$/.test(String(valor));
  const data = new Date(somenteData ? `${valor}T12:00:00Z` : valor);

  if (Number.isNaN(data.getTime())) return alternativa;

  return new Intl.DateTimeFormat("pt-BR", {
    day: "2-digit",
    month: "2-digit",
    year: "numeric",
    ...(somenteData ? { timeZone: "UTC" } : {}),
  }).format(data);
}

function formatarDataHora(valor, alternativa = "—") {
  if (!valor) return alternativa;

  const data = new Date(valor);

  if (Number.isNaN(data.getTime())) return alternativa;

  return new Intl.DateTimeFormat("pt-BR", {
    day: "2-digit",
    month: "2-digit",
    year: "numeric",
    hour: "2-digit",
    minute: "2-digit",
  }).format(data);
}

export { formatarData, formatarDataHora, formatarDataParaInput };
