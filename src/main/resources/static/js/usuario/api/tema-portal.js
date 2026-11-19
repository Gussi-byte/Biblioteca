import { requisicaoComCsrf } from '../../compartilhado/api/csrf.js';
import { lerRespostaHttp } from '../../compartilhado/api/http.js';

const URL_TEMA = '/api/usuarios/me/tema-portal';

async function lerTema(resposta) {
  // Uma sessão expirada não deve navegar nem interpretar o HTML do login como JSON.
  if (resposta.redirected || !(resposta.headers.get('content-type') || '').includes('json')) {
    throw new Error('Atualize a página para salvar o tema na sua conta.');
  }
  const dados = await lerRespostaHttp(resposta);
  if (!Number.isSafeInteger(dados?.contaId) || dados.contaId <= 0
      || ![null, 'light', 'dark'].includes(dados.tema)) {
    throw new Error('Não foi possível consultar a preferência da conta.');
  }
  return dados;
}

export async function consultarTemaPortal() {
  return lerTema(await requisicaoComCsrf(URL_TEMA, {
    credentials: 'same-origin', cache: 'no-store', redirect: 'error',
    headers: { Accept: 'application/json' }, signal: AbortSignal.timeout(10000),
  }));
}

export async function salvarTemaPortal(tema, contaId) {
  return lerTema(await requisicaoComCsrf(URL_TEMA, {
    method: 'PUT', credentials: 'same-origin', cache: 'no-store', redirect: 'error',
    headers: { Accept: 'application/json', 'Content-Type': 'application/json', 'X-Portal-Conta': contaId },
    body: JSON.stringify({ tema }), signal: AbortSignal.timeout(10000),
  }));
}
