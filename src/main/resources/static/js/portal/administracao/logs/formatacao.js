const numero = new Intl.NumberFormat('pt-BR', { maximumFractionDigits: 1 });
export const formatarNumero = valor => numero.format(Number.isFinite(Number(valor)) ? Number(valor) : 0);
export const formatarTempo = valor => `${formatarNumero(valor)} ms`;
export function inicioDoDia(valor = Date.now()) {
  const data = new Date(valor);
  data.setHours(0, 0, 0, 0);
  return dataLocal(data);
}
export function rotuloPeriodo(de, ate, agora = new Date()) {
  const inicio = new Date(de);
  const fim = new Date(ate);
  const hoje = new Date(agora);
  const mesmoDia = data => Number.isFinite(data.getTime()) && data.toDateString() === hoje.toDateString();
  return mesmoDia(inicio) && mesmoDia(fim) && inicio.getTime() <= fim.getTime()
    && inicio.getHours() === 0 && inicio.getMinutes() === 0 && inicio.getSeconds() === 0
    && inicio.getMilliseconds() === 0 ? 'Do dia' : 'Período selecionado';
}
export function dataLocal(valor) {
  const data = new Date(valor);
  if (!Number.isFinite(data.getTime())) return '';
  const local = new Date(data.getTime() - data.getTimezoneOffset() * 60000);
  return local.toISOString().slice(0, 19);
}
export function parametrosConsulta(formulario, pagina) {
  const parametros = new URLSearchParams();
  for (const [nome, valor] of formulario.entries()) {
    if (!valor) continue;
    if (nome === 'de' || nome === 'ate') {
      const instante = new Date(valor);
      if (!Number.isFinite(instante.getTime())) throw new Error('Informe datas válidas.');
      parametros.set(nome, instante.toISOString());
    } else parametros.set(nome, valor);
  }
  parametros.set('pagina', String(Math.max(0, pagina)));
  return parametros;
}

// O campo mostra segundos; a consulta ao vivo mantém também os milissegundos.
export function renovarFimConsulta(formulario, acompanharAgora, agora = new Date()) {
  if (!acompanharAgora) return null;
  const instante = new Date(agora);
  formulario.elements.ate.value = dataLocal(instante);
  return instante.toISOString();
}
