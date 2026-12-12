import { notificar } from "../compartilhado/componentes/toast.js";
import { atualizarStatusCarregamento, manterCarregamentoPagina } from "../compartilhado/componentes/page-loader.js";
import { obterUrlCapa } from "../compartilhado/utilitarios/recursos.js";
import { marcarReservasDesconhecidas } from "./regras/regras-reserva-acervo.js";
import { criarAcoesReservaAcervo } from "./componentes/catalogo/acoes-reserva-acervo.js";
import { criarConsultaPaginadaAcervo } from "./componentes/catalogo/consulta-paginada-acervo.js";
import { consultarFiltrosDoAcervo } from "./api/api-acervo-publico.js";
import { criarControleVisualizacaoAcervo } from "./componentes/catalogo/controle-visualizacao-acervo.js";
import { criarListaObrasAcervo } from "./componentes/catalogo/lista-obras-acervo.js";
import { criarPainelFiltrosAcervo } from "./componentes/catalogo/painel-filtros-acervo.js";
import { formatarTipoObra } from "./regras/regras-exibicao-acervo.js";

const liberarCarregamentoAcervo = manterCarregamentoPagina("acervo-publico");

function converterObraDaApi(obra) {
  return {
    id: obra.id, titulo: obra.titulo,
    autor: obra.autores?.length ? obra.autores.join(", ") : "Autor não informado",
    tipo: formatarTipoObra(obra.tipo), ano: obra.anoPublicacao,
    isbn: obra.isbn || "Não informado", edicao: obra.edicao, volume: obra.volume,
    descricao: obra.descricao || "Descrição não informada",
    categorias: obra.categorias || [], status: obra.status,
    reservadaPeloUsuario: false, reservaDoUsuario: null, reservasConhecidas: false,
    capa: obterUrlCapa(obra.nomeArquivoCapa),
  };
}

document.addEventListener("DOMContentLoaded", async () => {
  const searchForm = document.querySelector(".search-form");
  const searchInput = document.querySelector(".search-input");
  const searchFilter = document.querySelector(".search-filter");
  const ordenacao = document.querySelector("#ordenacao");
  const resultsList = document.querySelector(".results-list");
  const resultsHeaderText = document.querySelector(".results-summary h1 span");
  const resultsCount = document.querySelector(".results-summary p");
  const tamanho = document.querySelector("#itensPorPagina");

  if (!searchForm || !searchInput || !searchFilter || !ordenacao || !resultsList || !resultsHeaderText || !resultsCount) {
    liberarCarregamentoAcervo();
    return;
  }

  let obras = [], pagina = 0, ultimaPagina;
  let timer;
  const informarErro = erro => notificar("error", erro instanceof Error ? erro.message : "Consulta indisponível.",
    { title: "Consulta indisponível" });

  const acoesReservas = criarAcoesReservaAcervo({
    obterObra: id => obras.find(obra => Number(obra.id) === id),
    atualizarAcervo: () => carregarPagina(),
    focarAcao: id => {
      const identificador = Number(id);
      if (!Number.isSafeInteger(identificador) || identificador <= 0) return;
      const acao = resultsList.querySelector('button[data-obra-id="' + identificador + '"]:not(:disabled)');
      const detalhes = resultsList.querySelector('a.button-details[href="/estante/' + identificador + '"]');
      if (acao || detalhes) (acao || detalhes).focus({ preventScroll: true });
      else { resultsList.tabIndex = -1; resultsList.focus({ preventScroll: true }); }
    },
  });
  const painelLista = criarListaObrasAcervo({
    elementoLista: resultsList, elementoContador: resultsCount,
    seletorItensPorPagina: tamanho, paginacao: document.querySelector(".pagination"),
    paginas: document.querySelector(".pagination-pages"), botaoAnterior: document.querySelector("#paginaAnterior"),
    botaoProximo: document.querySelector("#proximaPagina"), resumoPaginacao: document.querySelector("#resumoPaginacao"),
    aoReservar: acoesReservas.reservar, aoCancelar: acoesReservas.abrirCancelamento,
    aoMudarPagina: nova => { pagina = nova; carregarPagina().catch(informarErro); },
    aoMudarTamanho: () => { pagina = 0; carregarPagina().catch(informarErro); },
  });

  criarControleVisualizacaoAcervo({
    lista: resultsList, botoes: document.querySelectorAll("[data-visualizacao]"),
    aoAlterar: () => requestAnimationFrame(painelLista.atualizarDescricoesLongas),
  });

  const consulta = criarConsultaPaginadaAcervo({
    converter: converterObraDaApi,
    autenticado: document.body.dataset.usuarioAutenticado === "true",
    aoCarregar: () => {
      marcarReservasDesconhecidas(obras);
      if (ultimaPagina) painelLista.renderizar(obras, ultimaPagina);
      painelLista.definirCarregando(true);
      resultsCount.textContent = "Consultando o acervo...";
    },
    aoResultado: resultado => {
      obras = resultado.itens;
      ultimaPagina = resultado;
      pagina = resultado.pagina;
      painelLista.renderizar(obras, resultado);
      if (resultado.desatualizado) {
        resultsHeaderText.textContent = "Resultados anteriores";
        resultsCount.textContent += " · Dados anteriores";
      }
      painelLista.definirCarregando(false);
    },
    aoFalhar: () => painelLista.definirCarregando(false),
  });
  const painelFiltros = criarPainelFiltrosAcervo({
    aoAplicar: () => programarBusca(false),
    aoCarregarCategorias: async proxima => {
      try { return await consultarFiltrosDoAcervo({ pagina: proxima, signal: AbortSignal.timeout(20000) }); }
      catch (erro) { informarErro(erro); throw erro; }
    },
  });

  function carregarPagina() {
    clearTimeout(timer);
    const nomeFiltro = searchFilter.options[searchFilter.selectedIndex].text;
    resultsHeaderText.textContent = searchInput.value.trim()
      ? `${nomeFiltro}: "${searchInput.value}"` : "Todo o acervo";
    return consulta.carregar({
      pagina, tamanho: Number(tamanho?.value ?? 12),
      termo: searchInput.value, campo: searchFilter.value, ordem: ordenacao.value,
      ...painelFiltros.obterFiltros(),
    });
  }

  function programarBusca(aguardar) {
    clearTimeout(timer);
    consulta.invalidar();
    pagina = 0;
    painelLista.definirCarregando(true);
    if (aguardar) timer = setTimeout(() => carregarPagina().catch(informarErro), 250);
    else carregarPagina().catch(informarErro);
  }

  searchForm.addEventListener("submit", evento => { evento.preventDefault(); programarBusca(false); });
  searchInput.addEventListener("input", () => programarBusca(true));
  searchFilter.addEventListener("change", () => programarBusca(false));
  ordenacao.addEventListener("change", () => programarBusca(false));
  window.addEventListener("pagehide", () => { clearTimeout(timer); consulta.invalidar(); });

  window.addEventListener("pageshow", evento => { if (evento.persisted) carregarPagina().catch(informarErro); });

  atualizarStatusCarregamento("Consultando o acervo...");
  await Promise.all([
    carregarPagina().catch(informarErro),
    consultarFiltrosDoAcervo({ signal: AbortSignal.timeout(20000) })
      .then(dados => painelFiltros.atualizarContagens(dados))
      .catch(erro => { painelFiltros.informarFalha(); informarErro(erro); }),
  ]);
  liberarCarregamentoAcervo();
});
