/** Leitura autenticada; nunca substitui falha de rede por lista vazia. */
import { lerRespostaHttp } from '../../../compartilhado/api/http.js';

export async function consultarBibliotecas({ pagina = 0, visibilidade = '', ativa = '', busca = '', ordem = 'NOME_ASC' } = {}) {
  const controlador = new AbortController();
  let expirou = false;
  const prazo = setTimeout(() => { expirou = true; controlador.abort(); }, 15_000);
  try {
    return await consultarPagina({ pagina, visibilidade, ativa, busca, ordem, signal: controlador.signal });
  } catch (erro) {
    if (expirou) throw new Error('A consulta demorou mais que o esperado. Tente sincronizar novamente.');
    throw erro;
  } finally { clearTimeout(prazo); }
}

async function consultarPagina({ pagina, visibilidade, ativa, busca, ordem, signal }) {
  const parametros = new URLSearchParams({ pagina: String(pagina), tamanho: '12', ordem });
  if (visibilidade) parametros.set('visibilidade', visibilidade);
  if (ativa) parametros.set('ativa', ativa);
  if (busca.trim()) parametros.set('busca', busca.trim());
  const resposta = await fetch('/portal/administracao/bibliotecas/dados?' + parametros, {
    credentials: 'same-origin', cache: 'no-store', headers: { Accept: 'application/json' }, signal,
  });
  if ([401, 403].includes(resposta.status) || (resposta.redirected && new URL(resposta.url).pathname === '/login')) {
    throw new Error('Acesso administrativo indisponível. Entre novamente com uma conta autorizada.');
  }
  const dados = await lerRespostaHttp(resposta, { exigirJson: true,
    mensagemPadrao: 'Não foi possível consultar as bibliotecas. Tente sincronizar novamente.' });
  const contagem = valor => Number.isSafeInteger(valor) && valor >= 0;
  if (!dados || !Array.isArray(dados.itens) || dados.itens.length > 12
      || !contagem(dados.total) || !Number.isInteger(dados.pagina) || dados.pagina !== pagina
      || !Number.isInteger(dados.paginas) || dados.paginas < 1 || dados.tamanho !== 12
      || !dados.resumo || !['total', 'publicas', 'privadas', 'ativas', 'inativas'].every(chave => contagem(dados.resumo[chave]))
      || dados.resumo.publicas + dados.resumo.privadas !== dados.resumo.total
      || dados.resumo.ativas + dados.resumo.inativas !== dados.resumo.total
      || dados.itens.some(item => !item || !Number.isSafeInteger(item.id) || item.id <= 0
        || typeof item.nome !== 'string' || typeof item.ativa !== 'boolean'
        || !['PUBLICA', 'PRIVADA'].includes(item.visibilidade)
        || ['cidade', 'pais', 'descricao', 'localizacao', 'criadoEm', 'atualizadoEm'].some(chave => item[chave] != null && typeof item[chave] !== 'string'))) {
    throw new Error('O servidor retornou uma listagem inválida. Tente sincronizar novamente.');
  }
  return dados;
}
