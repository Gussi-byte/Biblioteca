/** Calcula a semana civil da referência do relatório, sem depender do fuso do navegador. */
export function semanaCivil(referencia) {
  if (!/^\d{4}-\d{2}-\d{2}$/.test(referencia)) throw new TypeError('Data de referência inválida');
  const inicio = new Date(referencia + 'T12:00:00Z');
  if (!Number.isFinite(inicio.getTime()) || inicio.toISOString().slice(0, 10) !== referencia) throw new TypeError('Data de referência inválida');
  inicio.setUTCDate(inicio.getUTCDate() - inicio.getUTCDay());
  const fim = new Date(inicio);
  fim.setUTCDate(fim.getUTCDate() + 6);
  const formato = new Intl.DateTimeFormat('pt-BR', { day: '2-digit', month: '2-digit', year: 'numeric', timeZone: 'UTC' });
  return { inicio: inicio.toISOString().slice(0, 10), fim: fim.toISOString().slice(0, 10),
    descricao: 'Domingo, ' + formato.format(inicio) + ' a sábado, ' + formato.format(fim) };
}
