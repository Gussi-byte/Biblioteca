/*
 * Cliente HTTP com proteção CSRF para requisições que alteram estado.
 * O módulo resolve o token no momento da chamada e não publica APIs globais.
 */
async function requisicaoComCsrf(url, opcoes = {}) {
  const metodo = (opcoes.method || "GET").toUpperCase();

  const metodosSeguros = ["GET", "HEAD", "OPTIONS", "TRACE"];

  if (metodosSeguros.includes(metodo)) {
    return fetch(url, opcoes);
  }

  const fonteAlternativa = document.querySelector(
    "[data-csrf-token][data-csrf-header]",
  );
  const token = document
    .querySelector('meta[name="_csrf"]')
    ?.getAttribute("content")
    ?? fonteAlternativa?.dataset.csrfToken;

  const headerName = document
    .querySelector('meta[name="_csrf_header"]')
    ?.getAttribute("content")
    ?? fonteAlternativa?.dataset.csrfHeader;

  if (!token || !headerName) {
    throw new Error(
      "Token CSRF não encontrado na página."
    );
  }

  const headers = new Headers(opcoes.headers || {});

  headers.set(headerName, token);
  const contexto = document.querySelector('meta[name="_contexto_navegacao"]')?.getAttribute("content");
  if (contexto) headers.set("X-Contexto-Navegacao", contexto);

  return fetch(url, {
    ...opcoes,
    headers,
  });
}

export { requisicaoComCsrf };
