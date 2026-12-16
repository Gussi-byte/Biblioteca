import { requisicaoComCsrf } from '../../../compartilhado/api/csrf.js';
import { lerRespostaHttp } from '../../../compartilhado/api/http.js';

const BASE = '/api/portal/bibliotecas/solicitacoes';
const ADMIN = '/portal/administracao/bibliotecas/solicitacoes';
const UUID = /^[a-f0-9]{8}-[a-f0-9]{4}-[a-f0-9]{4}-[a-f0-9]{4}-[a-f0-9]{12}$/i;
const ESTADOS = new Set(['PENDENTE', 'APROVADA', 'RECUSADA', 'EXPIRADA', 'CANCELADA']);

export function validarPedido(pedido) {
  if (!pedido || !UUID.test(pedido.id) || !UUID.test(pedido.chaveEnvio)
      || !ESTADOS.has(pedido.estado) || typeof pedido.nome !== 'string'
      || !['PUBLICA', 'PRIVADA'].includes(pedido.visibilidade)
      || !dataValida(pedido.criadoEm) || !dataValida(pedido.expiraEm)
      || (pedido.decididoEm != null && !dataValida(pedido.decididoEm))
      || (pedido.categoriaRecusa != null && (pedido.estado !== 'RECUSADA'
        || !['INFORMACAO_INCOMPLETA', 'DADOS_INAPROPRIADOS', 'DADOS_SENSIVEIS', 'OUTRO'].includes(pedido.categoriaRecusa)))
      || !['pais', 'cidade'].every(campo => typeof pedido[campo] === 'string')
      || !['descricao', 'regiao', 'endereco', 'motivo', 'solicitante', 'emailSolicitante']
        .every(campo => pedido[campo] == null || typeof pedido[campo] === 'string')
      || (pedido.bibliotecaId != null && (!Number.isSafeInteger(pedido.bibliotecaId) || pedido.bibliotecaId < 1))
      || !Array.isArray(pedido.horarios) || pedido.horarios.length > 7
      || !pedido.horarios.every(h => h && Number.isInteger(h.dia) && h.dia >= 0 && h.dia <= 6
        && horaValida(h.inicio) && horaValida(h.fim) && h.inicio < h.fim)
      || new Set(pedido.horarios.map(h => h.dia)).size !== pedido.horarios.length
      || typeof pedido.temImagem !== 'boolean'
      || (pedido.bibliotecaSlug != null && !/^[a-z0-9]+(?:-[a-z0-9]+)*$/.test(pedido.bibliotecaSlug))) {
    throw new Error('O servidor retornou um pedido inválido. Consulte a situação antes de tentar novamente.');
  }
  return pedido;
}

function dataValida(valor) { return typeof valor === 'string' && Number.isFinite(Date.parse(valor)); }
function horaValida(valor) { return typeof valor === 'string' && /^(?:[01]\d|2[0-3]):[0-5]\d(?::[0-5]\d(?:\.\d{1,9})?)?$/.test(valor); }

async function chamar(url, { method = 'GET', body } = {}) {
  const controlador = new AbortController();
  const prazo = setTimeout(() => controlador.abort(), 20000);
  let resposta;
  try {
    const opcoes = { method, credentials: 'same-origin', cache: 'no-store',
      headers: { Accept: 'application/json' }, signal: controlador.signal };
    if (body !== undefined) { opcoes.headers['Content-Type'] = 'application/json'; opcoes.body = JSON.stringify(body); }
    resposta = method === 'GET' ? await fetch(url, opcoes) : await requisicaoComCsrf(url, opcoes);
    return await lerRespostaHttp(resposta, { exigirJson: true,
      mensagemPadrao: 'Não foi possível concluir a consulta. Tente novamente.' });
  } catch (falha) {
    const erro = falha instanceof Error ? falha : new Error('Não foi possível confirmar a operação.');
    if (method !== 'GET' && (!resposta || resposta.ok || resposta.status >= 500)) erro.resultadoIncerto = true;
    if (erro.name === 'AbortError') erro.message = 'A operação demorou mais que o esperado. Consulte a situação antes de tentar novamente.';
    throw erro;
  } finally { clearTimeout(prazo); }
}

async function comando(url, body) {
  const dados = await chamar(url, { method: 'POST', body });
  try { return validarPedido(dados); }
  catch (erro) { erro.resultadoIncerto = true; throw erro; }
}
export async function consultarSituacao() {
  const dados = await chamar(BASE + '/atual');
  if (!dados || typeof dados.podeSolicitar !== 'boolean' || !Object.hasOwn(dados, 'pedido')) {
    throw new Error('Não foi possível confirmar a disponibilidade. Atualize a consulta.');
  }
  if (dados.pedido != null) {
    validarPedido(dados.pedido);
    if (dados.pedido.estado !== 'PENDENTE' || dados.podeSolicitar) {
      throw new Error('Não foi possível confirmar a disponibilidade. Atualize a consulta.');
    }
  }
  return dados;
}
export const enviarPedido = dados => comando(BASE, dados);
export const cancelarPedido = id => { exigirId(id); return comando(BASE + '/' + id + '/cancelar'); };
export async function consultarPendentes(pagina = 0) {
  if (!Number.isSafeInteger(pagina) || pagina < 0) throw new Error('Página de pedidos inválida.');
  const dados = await chamar(ADMIN + '?pagina=' + pagina + '&tamanho=12');
  if (!dados || !Array.isArray(dados.itens) || dados.itens.length > 12
      || !Number.isInteger(dados.pagina) || dados.pagina < 0 || dados.pagina > pagina
      || !Number.isInteger(dados.paginas) || dados.paginas < 1 || dados.pagina >= dados.paginas
      || !Number.isSafeInteger(dados.total) || dados.total < 0
      || !Number.isSafeInteger(dados.pendentes) || dados.pendentes < 0)
    throw new Error('Não foi possível confirmar a lista de pedidos.');
  dados.itens.forEach(validarPedido);
  return dados;
}
export async function consultarPedido(id) {
  exigirId(id);
  return validarPedido(await chamar(ADMIN + '/' + id));
}
export const decidirPedido = (id, dados) => {
  exigirId(id);
  return comando(ADMIN + '/' + id + '/decisao', dados);
};
function exigirId(id) { if (!UUID.test(id)) throw new Error('Protocolo de pedido inválido.'); }
