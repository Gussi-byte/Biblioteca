import { lerRespostaHttp } from "../../compartilhado/api/http.js";

const ENDPOINT_OPEN_LIBRARY =
  "/api/admin/acervo/catalogo-externo/open-library/obras";

async function pesquisarOpenLibrary(termo, pagina = 0, tamanho = 8) {
  const parametros = new URLSearchParams({
    termo,
    pagina: String(pagina),
    tamanho: String(tamanho),
  });
  const resposta = await fetch(`${ENDPOINT_OPEN_LIBRARY}?${parametros}`, {
    headers: { Accept: "application/json" },
  });
  return lerRespostaHttp(resposta, {
    mensagemPadrao: "Não foi possível pesquisar na Open Library.",
  });
}

async function detalharObraOpenLibrary(obraId) {
  const resposta = await fetch(`${ENDPOINT_OPEN_LIBRARY}/${obraId}`, {
    headers: { Accept: "application/json" },
  });
  return lerRespostaHttp(resposta, {
    mensagemPadrao: "Não foi possível consultar os detalhes desta obra.",
  });
}

async function listarEdicoesOpenLibrary(obraId, pagina = 0, tamanho = 20) {
  const parametros = new URLSearchParams({
    pagina: String(pagina),
    tamanho: String(tamanho),
  });
  const resposta = await fetch(
    `${ENDPOINT_OPEN_LIBRARY}/${obraId}/edicoes?${parametros}`,
    { headers: { Accept: "application/json" } },
  );
  return lerRespostaHttp(resposta, {
    mensagemPadrao: "Não foi possível consultar as edições desta obra.",
  });
}

async function detalharEdicaoOpenLibrary(obraId, edicaoId) {
  const resposta = await fetch(
    `${ENDPOINT_OPEN_LIBRARY}/${obraId}/edicoes/${edicaoId}`,
    { headers: { Accept: "application/json" } },
  );
  return lerRespostaHttp(resposta, {
    mensagemPadrao: "Não foi possível confirmar a edição selecionada.",
  });
}

export {
  detalharEdicaoOpenLibrary,
  detalharObraOpenLibrary,
  listarEdicoesOpenLibrary,
  pesquisarOpenLibrary,
};
