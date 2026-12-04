/** Gera somente a distribuição fictícia para a prévia. Nunca aplicar a dados reais. */
export function criarHorasDemonstrativas(sessoes, segundos) {
  const pesos = [1, 1, 1, 1, 2, 3, 5, 8, 14, 18, 20, 16, 17, 18, 21, 20, 17, 12, 9, 8, 7, 6, 5, 10];
  const perfil = [3, 2, 2, 2, 3, 3, 4, 4, 5, 6, 7, 6, 7, 8, 9, 10, 8, 7, 6, 5, 4, 4, 3, 3];
  if (!Number.isInteger(sessoes) || sessoes < 0 || !Number.isInteger(segundos) || segundos < 0
      || (sessoes === 0 && segundos !== 0)) throw new Error('Amostra de tempo inválida.');
  const base = sessoes >= 24 ? 1 : 0;
  const restantes = sessoes - base * 24;
  const somaPesos = pesos.reduce((soma, peso) => soma + peso, 0);
  const parcelas = pesos.map(peso => restantes * peso / somaPesos);
  const contagens = parcelas.map(parcela => base + Math.floor(parcela));
  const ordem = parcelas.map((parcela, hora) => ({ hora, resto: parcela % 1 }))
    .sort((a, b) => b.resto - a.resto || a.hora - b.hora);
  const faltam = sessoes - contagens.reduce((soma, total) => soma + total, 0);
  for (let i = 0; i < faltam; i++) contagens[ordem[i].hora]++;
  const pesoTempo = contagens.reduce((soma, total, hora) => soma + total * perfil[hora], 0);
  const horas = contagens.map((total, hora) => [total, pesoTempo ? Math.floor(segundos * total * perfil[hora] / pesoTempo) : 0]);
  if (sessoes) horas.findLast(hora => hora[0] > 0)[1] += segundos - horas.reduce((soma, hora) => soma + hora[1], 0);
  return horas;
}
