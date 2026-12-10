/** Leitura autenticada; nunca substitui falha de rede por lista vazia. */
import { lerRespostaHttp } from '../../../compartilhado/api/http.js';

export async function consultarBibliotecas({ pagina = 0, visibilidade = '', ativa = '' } = {}) {
  const controlador = new AbortController();
  let expirou = false;
  const prazo = setTimeout(() => { expirou = true; controlador.abort(); }, 15_000);
  try {
    return await consultarPagina({ pagina, visibilidade, ativa, signal: controlador.signal });
  } catch (erro) {
    if (expirou) throw new Error('A consulta demorou mais que o esperado. Tente sincronizar novamente.');
    throw erro;
  } finally { clearTimeout(prazo); }
}

async function consultarPagina({ pagina, visibilidade, ativa, signal }) {
  const parametros = new URLSearchParams({ pagina: String(pagina), tamanho: '12' });
  if (visibilidade) parametros.set('visibilidade', visibilidade);
  if (ativa) parametros.set('ativa', ativa);
  const resposta = await fetch('/portal/administracao/bibliotecas/dados?' + parametros, {
    credentials: 'same-origin', cache: 'no-store', headers: { Accept: 'application/json' }, signal,
  });
  if ([401, 403].includes(resposta.status) || (resposta.redirected && new URL(resposta.url).pathname === '/login')) {
    throw new Error('Acesso administrativo indisponível. Entre novamente com uma conta autorizada.');
  }
  const dados = await lerRespostaHttp(resposta, { exigirJson: true,
    mensagemPadrao: 'Não foi possível consultar as bibliotecas. Tente sincronizar novamente.' });
  if (!dados || !Array.isArray(dados.itens) || dados.itens.length > 12
      || !Number.isSafeInteger(dados.total) || dados.total < 0
      || !Number.isInteger(dados.pagina) || dados.pagina !== pagina
      || !Number.isInteger(dados.paginas) || dados.paginas < 1
      || dados.tamanho !== 12 || dados.itens.some(item => !item
        || !Number.isSafeInteger(item.id) || item.id <= 0 || typeof item.nome !== 'string'
        || typeof item.ativa !== 'boolean' || !['PUBLICA', 'PRIVADA'].includes(item.visibilidade))) {
    throw new Error('O servidor retornou uma listagem inválida. Tente sincronizar novamente.');
  }
  return dados;
}
