import { lerRespostaHttp } from "../../compartilhado/api/http.js";

const ENDPOINT_CATALOGO = "/api/admin/acervo/obras-bibliograficas";

async function pesquisarObrasBibliograficas(termo, pagina = 0, tamanho = 8) {
  const parametros = new URLSearchParams({
    termo,
    pagina: String(pagina),
    tamanho: String(tamanho),
  });
  const resposta = await fetch(`${ENDPOINT_CATALOGO}?${parametros}`, {
    headers: { Accept: "application/json" },
  });

  return lerRespostaHttp(resposta, {
    mensagemPadrao: "Não foi possível consultar o catálogo bibliográfico.",
  });
}

async function listarEdicoesCatalogo(obraId) {
  const resposta = await fetch(`${ENDPOINT_CATALOGO}/${obraId}/edicoes`, {
    headers: { Accept: "application/json" },
  });

  return lerRespostaHttp(resposta, {
    mensagemPadrao: "Não foi possível consultar as edições desta obra.",
  });
}

export { listarEdicoesCatalogo, pesquisarObrasBibliograficas };
