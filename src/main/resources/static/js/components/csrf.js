/*
 * Adaptador global de fetch para requisições que alteram estado.
 * Métodos seguros seguem sem alteração; nos demais, o token publicado pelo
 * Spring no HTML é anexado ao cabeçalho esperado pelo backend.
 */
window.csrfFetch = async function (url, options = {}) {
  const method = (options.method || "GET").toUpperCase();

  const metodosSeguros = ["GET", "HEAD", "OPTIONS", "TRACE"];

  if (metodosSeguros.includes(method)) {
    return fetch(url, options);
  }

  const token = document
    .querySelector('meta[name="_csrf"]')
    ?.getAttribute("content");

  const headerName = document
    .querySelector('meta[name="_csrf_header"]')
    ?.getAttribute("content");

  if (!token || !headerName) {
    throw new Error(
      "Token CSRF não encontrado na página."
    );
  }

  const headers = new Headers(options.headers || {});

  headers.set(headerName, token);

  return fetch(url, {
    ...options,
    headers,
  });
};
