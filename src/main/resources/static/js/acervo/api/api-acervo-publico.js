import { lerRespostaHttp } from "../../compartilhado/api/http.js";

const ENDPOINT_ACERVO = "/api/acervo";

function validarPagina(dados, maximo = 36) {
  if (!dados || !Array.isArray(dados.itens)
      || !Number.isSafeInteger(dados.pagina) || dados.pagina < 0
      || !Number.isSafeInteger(dados.tamanho) || dados.tamanho < 1 || dados.tamanho > maximo
      || !Number.isSafeInteger(dados.totalItens) || dados.totalItens < dados.itens.length
      || !Number.isSafeInteger(dados.totalPaginas) || dados.totalPaginas < 1
      || dados.pagina >= dados.totalPaginas || dados.itens.length > dados.tamanho) {
    throw new Error("O servidor retornou uma página de acervo inválida.");
  }
  return dados;
}

async function consultar(url, signal, mensagemPadrao) {
  const resposta = await fetch(url, {
    cache: "no-store", signal, headers: { Accept: "application/json" },
  });
  return lerRespostaHttp(resposta, { mensagemPadrao, exigirJson: true });
}

async function listarObrasDoAcervo({
  pagina = 0, tamanho = 12, termo = "", campo = "livre", ordem = "titulo",
  tipos = [], periodos = [], categorias = [], signal,
} = {}) {
  const parametros = new URLSearchParams({
    pagina: String(pagina), tamanho: String(tamanho), termo, campo, ordem,
  });
  for (const [chave, valores] of Object.entries({ tipos, periodos, categorias })) {
    for (const valor of valores) parametros.append(chave, chave === "tipos" ? valor.toUpperCase() : valor);
  }
  const url = ENDPOINT_ACERVO + "?" + parametros;
  if (url.length > 6000) throw new Error("Reduza a quantidade de filtros para continuar a busca.");
  return validarPagina(await consultar(url, signal, "Não foi possível carregar o acervo."));
}

async function consultarFiltrosDoAcervo({ pagina = 0, tamanho = 30, signal } = {}) {
  const parametros = new URLSearchParams({ pagina: String(pagina), tamanho: String(tamanho) });
  const dados = await consultar(ENDPOINT_ACERVO + "/filtros?" + parametros, signal,
    "Não foi possível carregar os filtros do acervo.");
  if (!dados || !dados.tipos || !dados.periodos || !Array.isArray(dados.categorias)
      || !Number.isSafeInteger(dados.pagina) || dados.pagina < 0
      || !Number.isSafeInteger(dados.tamanho) || dados.tamanho < 1 || dados.tamanho > 100
      || dados.categorias.length > dados.tamanho || typeof dados.haMais !== "boolean"
      || !Number.isSafeInteger(dados.totalCategorias) || dados.totalCategorias < dados.categorias.length
      || dados.categorias.some(c => typeof c.nome !== "string" || !Number.isSafeInteger(c.quantidade) || c.quantidade < 0)
      || [...Object.values(dados.tipos), ...Object.values(dados.periodos)]
        .some(n => !Number.isSafeInteger(n) || n < 0)) {
    throw new Error("O servidor retornou filtros do acervo inválidos.");
  }
  return dados;
}

async function buscarObraDoAcervo(id) {
  const resposta = await fetch(`${ENDPOINT_ACERVO}/${id}`, { headers: { Accept: "application/json" } });
  return lerRespostaHttp(resposta, {
    mensagemPadrao: resposta.status === 404 ? "Obra não encontrada." : "Não foi possível carregar os detalhes da obra.",
  });
}

export { buscarObraDoAcervo, listarObrasDoAcervo, consultarFiltrosDoAcervo };
