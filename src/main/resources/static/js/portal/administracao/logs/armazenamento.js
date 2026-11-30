/** Avisos operacionais: o diário consultável é limitado e pode perder gravações. */
export function resumirArmazenamento(estado) {
  const avisos = [];
  if (!estado.persistenciaDisponivel)
    avisos.push('A persistência está desativada, indisponível ou apresentou falha. Verifique o diário antes de confiar no histórico gravado.');
  if (estado.retencaoDisponivel === false)
    avisos.push('A limpeza por prazo está indisponível. Registros antigos podem permanecer no disco; verifique a retenção do diário.');
  if (estado.descartadosPersistencia > 0)
    avisos.push(`${estado.descartadosPersistencia} registros não foram encaminhados para gravação.`);
  if (estado.falhasEscrita > 0)
    avisos.push(`${estado.falhasEscrita} falhas foram detectadas na gravação ou recuperação do diário.`);
  if (estado.foraDaJanela > 0)
    avisos.push(`Histórico parcial: ${estado.foraDaJanela} registros anteriores estão fora da janela de consulta. Os indicadores podem não cobrir todo o período escolhido.`);
  return avisos.join(' ');
}
