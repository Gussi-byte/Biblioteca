/** Contrato de leitura administrativa; erro de rede nunca é substituído por amostra fictícia. */
import { lerRespostaHttp } from '../../../compartilhado/api/http.js';
export async function consultarEngajamento() {
  const resposta = await fetch('/portal/administracao/engajamento/dados', { credentials: 'same-origin', cache: 'no-store',
    headers: { Accept: 'application/json' } });
  if ([401, 403].includes(resposta.status) || (resposta.redirected && new URL(resposta.url).pathname === '/login')) {
    throw Object.assign(new Error('Acesso administrativo indisponível.'), { status: resposta.status === 403 ? 403 : 401 });
  }
  const dados = await lerRespostaHttp(resposta, { mensagemPadrao: 'Não foi possível consultar o engajamento.' });
  return prepararEngajamento(dados);
}

export function prepararEngajamento(dados) {
  if (!dados || !/^\d{4}-\d{2}-\d{2}$/.test(dados.referencia) || !Array.isArray(dados.serie)
      || !Array.isArray(dados.uso) || !Array.isArray(dados.funil) || dados.funil.length !== 4) {
    throw new Error('Resposta de engajamento inválida.');
  }
  const porDia = new Map(dados.serie.map(({ data }) => [data, Array.from({ length: 24 }, () => [0, 0])]));
  for (const { data, hora, sessoes, segundos, visitas = sessoes } of dados.uso) {
    if (!porDia.has(data) || !Number.isInteger(hora) || hora < 0 || hora > 23) continue;
    porDia.get(data)[hora] = sessoes === 0 && visitas > 0 ? [visitas, null] : [sessoes, segundos];
  }
  const dias = [...porDia].map(([data, horas]) => {
    const medidas = horas.filter(([, segundos]) => Number.isFinite(segundos));
    const sessoes = medidas.reduce((n, h) => n + h[0], 0);
    if (sessoes > 0) return [data, sessoes, medidas.reduce((n, h) => n + h[1], 0)];
    const visitas = horas.reduce((n, h) => n + h[0], 0);
    return [data, visitas, visitas > 0 ? null : 0];
  });
  return { ...dados, periodo: dados.serie[0]?.data + ' a ' + dados.referencia,
    serie: dados.serie.map(({ data, visualizacoes }) => [data, visualizacoes]),
    paginas: dados.paginas.map(({ codigo, visualizacoes }) => [codigo, visualizacoes]),
    tempoUso: { dias, porDia: [...porDia].map(([data, horas]) => ({ data, horas })) } };
}
