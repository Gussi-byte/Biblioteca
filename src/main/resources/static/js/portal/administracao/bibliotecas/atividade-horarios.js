// Faixas de apresentação em hora local; o instante de fechamento não conta como atividade.
const TURNOS = [
  { nome: 'Madrugada', inicio: 0, fim: 360 },
  { nome: 'Matutino', inicio: 360, fim: 720 },
  { nome: 'Vespertino', inicio: 720, fim: 1080 },
  { nome: 'Noturno', inicio: 1080, fim: 1440 },
];

/** Recebe os intervalos do mesmo dia já validados pelo cliente da API. */
export function resumirAtividade(horarios) {
  const minutos = hora => Number(hora.slice(0, 2)) * 60 + Number(hora.slice(3, 5));
  const intervalos = horarios.map(h => ({ inicio: minutos(h.inicio), fim: minutos(h.fim) }));
  const total = intervalos.reduce((soma, h) => soma + h.fim - h.inicio, 0);
  const horas = Math.floor(total / 60), restante = total % 60;
  return {
    turnos: TURNOS.filter(t => intervalos.some(h => h.inicio < t.fim && h.fim > t.inicio)).map(t => t.nome),
    dias: horarios.length,
    duracao: horarios.length === 0 ? null : horas === 0 ? restante + ' min'
      : horas + ' h' + (restante ? ' ' + restante + ' min' : ''),
  };
}
