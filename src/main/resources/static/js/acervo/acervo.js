/*
 * Tela pública do acervo.
 * Fluxo: busca as obras na API, normaliza o contrato recebido, mantém a lista
 * em memória e deriva dela a busca, os filtros, a paginação e as reservas.
 */
import { lerRespostaHttp } from "../compartilhado/api/http.js";
import { requisicaoComCsrf } from "../compartilhado/api/csrf.js";
import { notificar } from "../compartilhado/componentes/toast.js";
import { obterUrlCapa } from "../compartilhado/utilitarios/recursos.js";
import { escaparHtml } from "../compartilhado/utilitarios/textos.js";
import { listarMinhasReservas } from "../reserva/api/api-minhas-reservas.js";
import { obterIdsDeObrasReservadas } from "../reserva/regras/regras-reservas.js";
import {
  calcularPaginacao,
  formatarTipoObra,
  listarPaginasVisiveis,
  montarIdentificadorEdicao,
  normalizarModoVisualizacao,
} from "./regras/regras-exibicao-acervo.js";

const CHAVE_VISUALIZACAO_ACERVO = "acervo:visualizacao";

let obras = [];

function converterObraDaApi(obra) {
  return {
    id: obra.id,

    titulo: obra.titulo,

    autor: obra.autores?.length
      ? obra.autores.join(", ")
      : "Autor não informado",

    tipo: formatarTipoObra(obra.tipo),

    ano: obra.anoPublicacao,

    isbn: obra.isbn || "Não informado",

    edicao: obra.edicao,

    volume: obra.volume,

    descricao: obra.descricao || "Descrição não informada",

    categorias: obra.categorias || [],

    status: obra.status,

    reservadaPeloUsuario: false,

    capa: obterUrlCapa(obra.nomeArquivoCapa),
  };
}

async function carregarObras() {
  try {
    const resposta = await fetch("/api/acervo");

    if (!resposta.ok) {
      throw new Error(`Erro ao carregar o acervo. Status: ${resposta.status}`);
    }

    const dados = await resposta.json();

    obras = dados.map(converterObraDaApi);

  } catch (erro) {
    console.error("Erro ao buscar as obras:", erro);
  }
}

async function identificarReservasDoUsuario() {
  if (document.body.dataset.usuarioAutenticado !== "true") return;

  try {
    const reservas = await listarMinhasReservas();
    const obrasReservadas = obterIdsDeObrasReservadas(reservas);
    obras.forEach((obra) => {
      obra.reservadaPeloUsuario = obrasReservadas.has(Number(obra.id));
    });
  } catch (erro) {
    console.warn("Não foi possível identificar as reservas da sessão:", erro);
  }
}

document.addEventListener("DOMContentLoaded", async () => {
  /* =====================================================
     ELEMENTOS DA PÁGINA
  ===================================================== */

  const searchForm = document.querySelector(".search-form");
  const searchInput = document.querySelector(".search-input");
  const searchFilter = document.querySelector(".search-filter");

  const resultsList = document.querySelector(".results-list");

  const resultsHeaderText = document.querySelector(".results-summary h1 span");

  const resultsCount = document.querySelector(".results-summary p");

  const searchTabs = document.querySelectorAll(".search-tab");

  const sidebarCheckboxes = document.querySelectorAll(
    ".filters-sidebar input[type='checkbox']",
  );

  const itemsPerPageSelect = document.querySelector("#itensPorPagina");
  const pagination = document.querySelector(".pagination");
  const paginationPages = document.querySelector(".pagination-pages");
  const previousPageButton = document.querySelector("#paginaAnterior");
  const nextPageButton = document.querySelector("#proximaPagina");
  const paginationSummary = document.querySelector("#resumoPaginacao");
  const viewButtons = document.querySelectorAll("[data-visualizacao]");

  /* =====================================================
     VALIDAÇÃO DOS ELEMENTOS
  ===================================================== */

  if (
    !searchForm ||
    !searchInput ||
    !searchFilter ||
    !resultsList ||
    !resultsHeaderText ||
    !resultsCount
  ) {
    console.error("Algum elemento necessário da página não foi encontrado.");

    return;
  }

  /* =====================================================
     ESTADO DA PÁGINA
  ===================================================== */

  let activeTab = "Pesquisa Geral";

  let resultadosAtuais = [...obras];

  let paginaAtual = 1;

  const descricoesExpandidas = new Set();

  function lerModoVisualizacao() {
    try {
      return normalizarModoVisualizacao(
        localStorage.getItem(CHAVE_VISUALIZACAO_ACERVO),
      );
    } catch {
      return "lista";
    }
  }

  function aplicarModoVisualizacao(modo, { persistir = true } = {}) {
    const modoSeguro = normalizarModoVisualizacao(modo);

    resultsList.dataset.visualizacao = modoSeguro;

    viewButtons.forEach((botao) => {
      const ativo = botao.dataset.visualizacao === modoSeguro;
      botao.classList.toggle("active", ativo);
      botao.setAttribute("aria-pressed", String(ativo));
    });

    if (persistir) {
      try {
        localStorage.setItem(CHAVE_VISUALIZACAO_ACERVO, modoSeguro);
      } catch {
        // O navegador pode bloquear o armazenamento em modo privado.
      }
    }

    requestAnimationFrame(atualizarDescricoesLongas);
  }

  aplicarModoVisualizacao(lerModoVisualizacao(), { persistir: false });

  function atualizarPaginacao(paginacao, possuiResultados) {
    if (
      !pagination ||
      !paginationPages ||
      !previousPageButton ||
      !nextPageButton ||
      !paginationSummary
    ) {
      return;
    }

    pagination.hidden = !possuiResultados;
    previousPageButton.disabled = paginacao.paginaAtual === 1;
    nextPageButton.disabled = paginacao.paginaAtual === paginacao.totalPaginas;
    paginationSummary.textContent = `Página ${paginacao.paginaAtual} de ${paginacao.totalPaginas}`;
    paginationPages.innerHTML = "";

    let paginaAnterior = 0;

    listarPaginasVisiveis(
      paginacao.paginaAtual,
      paginacao.totalPaginas,
    ).forEach((pagina) => {
      if (paginaAnterior && pagina - paginaAnterior > 1) {
        paginationPages.insertAdjacentHTML(
          "beforeend",
          '<span class="pagination-ellipsis" aria-hidden="true">…</span>',
        );
      }

      const ativa = pagina === paginacao.paginaAtual;

      paginationPages.insertAdjacentHTML(
        "beforeend",
        `
          <button
            type="button"
            class="${ativa ? "active" : ""}"
            data-pagina="${pagina}"
            aria-label="Ir para a página ${pagina}"
            ${ativa ? 'aria-current="page"' : ""}
          >
            ${pagina}
          </button>
        `,
      );

      paginaAnterior = pagina;
    });
  }

  function atualizarDescricoesLongas() {
    resultsList.querySelectorAll(".book-description-block").forEach((bloco) => {
      const descricao = bloco.querySelector(".book-description");
      const botao = bloco.querySelector(".book-description-toggle");

      if (!descricao || !botao) return;

      const obraId = bloco.dataset.obraId;

      descricao.classList.add("is-collapsed");

      const possuiConteudoOculto =
        descricao.scrollHeight > descricao.clientHeight + 1;

      botao.hidden = !possuiConteudoOculto;

      if (!possuiConteudoOculto) {
        descricoesExpandidas.delete(obraId);
        botao.setAttribute("aria-expanded", "false");
        return;
      }

      const expandida = descricoesExpandidas.has(obraId);

      descricao.classList.toggle("is-collapsed", !expandida);
      botao.setAttribute("aria-expanded", String(expandida));
      botao.textContent = expandida ? "Mostrar menos" : "Mostrar mais";
    });
  }

  /* =====================================================
     RENDERIZAÇÃO DAS OBRAS
  ===================================================== */

  function renderResults(lista, { reiniciarPagina = false } = {}) {
    resultsList.innerHTML = "";

    const limiteSelecionado = Number(itemsPerPageSelect?.value ?? lista.length);

    if (reiniciarPagina) paginaAtual = 1;

    const paginacao = calcularPaginacao(
      lista.length,
      limiteSelecionado,
      paginaAtual,
    );

    paginaAtual = paginacao.paginaAtual;

    const itensVisiveis = lista.slice(paginacao.inicio, paginacao.fim);

    atualizarPaginacao(paginacao, lista.length > 0);

    /* ===================================================
       CONTADOR DE RESULTADOS
    =================================================== */

    resultsCount.textContent = `${lista.length} resultado${
      lista.length !== 1 ? "s" : ""
    } encontrado${lista.length !== 1 ? "s" : ""}`;

    /* ===================================================
       SEM RESULTADOS
    =================================================== */

    if (lista.length === 0) {
      resultsList.innerHTML = `
        <div class="no-results">
          Nenhuma obra encontrada.
        </div>
      `;

      return;
    }

    /* ===================================================
       CARDS DAS OBRAS
    =================================================== */

    itensVisiveis.forEach((obra, index) => {
      const tags = obra.categorias
        .map((categoria) => `<span>${escaparHtml(categoria)}</span>`)
        .join("");

      const obraId = encodeURIComponent(String(obra.id));
      const identificadorEdicao = montarIdentificadorEdicao(obra);
      const resumoEdicao = identificadorEdicao
        ? `<p class="book-edition">${escaparHtml(identificadorEdicao)}</p>`
        : "";

      /* =================================================
         DISPONIBILIDADE
      ================================================= */

      let disponibilidade;

      if (obra.status === "DISPONIVEL") {
        disponibilidade = `
          <span class="availability available">
            <i class="fa-solid fa-circle"></i>
            Livre
          </span>
        `;
      } else if (obra.status === "RESERVADO" && obra.reservadaPeloUsuario) {
        disponibilidade = `
          <span class="availability unavailable">
            <i class="fa-solid fa-circle"></i>
            Reservado
          </span>
        `;
      } else if (obra.status === "RESERVADO") {
        disponibilidade = `
          <span class="availability unavailable">
            <i class="fa-solid fa-circle"></i>
            Indisponível
          </span>
        `;
      } else if (obra.status === "EMPRESTADO") {
        disponibilidade = `
          <span class="availability unavailable">
            <i class="fa-solid fa-circle"></i>
            Emprestado
          </span>
        `;
      } else {
        disponibilidade = `
          <span class="availability unavailable">
            <i class="fa-solid fa-circle"></i>
            Indisponível
          </span>
        `;
      }

      /* =================================================
         AÇÃO DA OBRA
       ================================================= */

      const acao =
        obra.status === "DISPONIVEL"
          ? `
            <button
              type="button"
              class="button-reserve"
              data-obra-id="${escaparHtml(obra.id)}"
            >
              <i class="fa-regular fa-bookmark"></i>
              <span>Reservar</span>
            </button>
          `
          : obra.status === "RESERVADO" && obra.reservadaPeloUsuario
            ? `
            <button
              type="button"
              class="button-queue"
              disabled
              aria-disabled="true"
            >
              <i class="fa-regular fa-bookmark"></i>
              Reservado
            </button>
          `
            : `
            <button
              type="button"
              class="button-queue"
              disabled
              aria-disabled="true"
            >
              <i class="fa-solid fa-ban"></i>
              Indisponível
            </button>
          `;

      /* =================================================
         ESTRUTURA DO CARD
       ================================================= */

      resultsList.insertAdjacentHTML(
        "beforeend",
        `
          <article class="book-card">

            <!-- Número do resultado -->
            <span class="result-number">
              ${paginacao.inicio + index + 1}
            </span>


            <!-- Capa -->
            <div class="book-cover">

              <img
                src="${escaparHtml(obra.capa)}"
                alt="Capa da obra ${escaparHtml(obra.titulo)}"
              />

            </div>


            <!-- Informações -->
            <div class="book-information">

              <!-- Cabeçalho -->
              <div class="book-heading">

                <div>

                  <a
                    href="/estante/${obraId}"
                    class="book-title"
                  >
                    ${escaparHtml(obra.titulo)}
                  </a>

                  <p class="book-author">
                    ${escaparHtml(obra.autor)}
                  </p>

                  ${resumoEdicao}

                </div>


                ${disponibilidade}

              </div>


              <!-- Metadados -->
              <div class="book-metadata">

                <span>
                  <i class="fa-solid fa-book-open"></i>
                  ${escaparHtml(obra.tipo)}
                </span>

                <span>
                  <i class="fa-regular fa-calendar"></i>
                  ${escaparHtml(obra.ano ?? "Ano não informado")}
                </span>

                <span class="obra-isbn">
                  <i class="fa-solid fa-barcode"></i>
                  ISBN: ${escaparHtml(obra.isbn)}
                </span>

              </div>


              <!-- Descrição -->
              <div
                class="book-description-block"
                data-obra-id="${escaparHtml(obra.id)}"
              >
                <p class="book-description is-collapsed">
                  ${escaparHtml(obra.descricao)}
                </p>
                <button
                  type="button"
                  class="book-description-toggle"
                  aria-expanded="false"
                  hidden
                >
                  Mostrar mais
                </button>
              </div>


              <!-- Rodapé -->
              <div class="book-footer">

                <!-- Tags -->
                <div class="book-tags">
                  ${tags}
                </div>


                <!-- Botões -->
                <div class="book-actions">

                  <a
                    href="/estante/${obraId}"
                    class="button-details"
                  >
                    <i class="fa-solid fa-circle-info"></i>
                    Detalhes
                  </a>


                  ${acao}

                </div>

              </div>

            </div>

          </article>
        `,
      );
    });

    requestAnimationFrame(atualizarDescricoesLongas);
  }

  /* =====================================================
     FILTROS LATERAIS
  ===================================================== */

  function getCheckedValues() {
    return [...sidebarCheckboxes]
      .filter((input) => input.checked)
      .map((input) => input.value);
  }

  /* =====================================================
     FILTRAGEM DOS RESULTADOS
  ===================================================== */

  function filterResults() {
    const searchTerm = searchInput.value.toLowerCase().trim();

    const filterType = searchFilter.value;

    const checkedValues = getCheckedValues();

    resultadosAtuais = obras.filter((obra) => {
      let matchSearch = true;
      let matchSidebar = true;
      let matchTab = true;

      /* =================================================
         PESQUISA PRINCIPAL
      ================================================= */

      if (searchTerm) {
        if (filterType === "titulo") {
          matchSearch = obra.titulo.toLowerCase().includes(searchTerm);
        } else if (filterType === "autor") {
          matchSearch = obra.autor.toLowerCase().includes(searchTerm);
        } else if (filterType === "assunto") {
          matchSearch = obra.categorias.some((categoria) =>
            categoria.toLowerCase().includes(searchTerm),
          );
        } else {
          matchSearch =
            obra.titulo.toLowerCase().includes(searchTerm) ||
            obra.autor.toLowerCase().includes(searchTerm) ||
            obra.categorias.some((categoria) =>
              categoria.toLowerCase().includes(searchTerm),
            ) ||
            String(obra.ano ?? "").includes(searchTerm) ||
            String(obra.isbn ?? "")
              .toLowerCase()
              .includes(searchTerm);
        }
      }

      /* =================================================
         FILTROS DA SIDEBAR
      ================================================= */

      if (checkedValues.length > 0) {
        matchSidebar =
          checkedValues.includes(obra.tipo) || checkedValues.includes(obra.ano);
      }

      /* =================================================
         ABAS
      ================================================= */

      if (activeTab === "E-books") {
        matchTab = obra.tipo === "E-books";
      } else if (activeTab === "Artigos") {
        matchTab = obra.tipo === "Artigos";
      } else if (activeTab === "Arquivos") {
        matchTab = obra.tipo === "Arquivos";
      }

      return matchSearch && matchSidebar && matchTab;
    });

    /* ===================================================
       TEXTO DO CABEÇALHO DOS RESULTADOS
    =================================================== */

    const nomeFiltro = searchFilter.options[searchFilter.selectedIndex].text;

    resultsHeaderText.textContent = searchTerm
      ? `${nomeFiltro}: "${searchInput.value}"`
      : "Termo livre";

    renderResults(resultadosAtuais, { reiniciarPagina: true });
  }

  /* =====================================================
     EVENTO DO FORMULÁRIO
  ===================================================== */

  searchForm.addEventListener("submit", (event) => {
    event.preventDefault();

    filterResults();
  });

  /* =====================================================
     PESQUISA EM TEMPO REAL
  ===================================================== */

  searchInput.addEventListener("input", filterResults);

  searchFilter.addEventListener("change", filterResults);

  /* =====================================================
     CHECKBOXES DA SIDEBAR
  ===================================================== */

  sidebarCheckboxes.forEach((checkbox) => {
    checkbox.addEventListener("change", filterResults);
  });

  /* =====================================================
     ABAS DA PESQUISA
  ===================================================== */

  searchTabs.forEach((tab) => {
    tab.addEventListener("click", () => {
      searchTabs.forEach((item) => {
        item.classList.remove("active");
      });

      tab.classList.add("active");

      activeTab = tab.textContent.trim();

      filterResults();
    });
  });

  /* =====================================================
     ITENS POR PÁGINA
  ===================================================== */

  itemsPerPageSelect?.addEventListener("change", () => {
    renderResults(resultadosAtuais, { reiniciarPagina: true });
  });

  viewButtons.forEach((botao) => {
    botao.addEventListener("click", () => {
      aplicarModoVisualizacao(botao.dataset.visualizacao);
    });
  });

  previousPageButton?.addEventListener("click", () => {
    paginaAtual -= 1;
    renderResults(resultadosAtuais);
  });

  nextPageButton?.addEventListener("click", () => {
    paginaAtual += 1;
    renderResults(resultadosAtuais);
  });

  paginationPages?.addEventListener("click", (event) => {
    const botao = event.target.closest("[data-pagina]");

    if (!botao) return;

    paginaAtual = Number(botao.dataset.pagina);
    renderResults(resultadosAtuais);
  });

  /* =====================================================
     CARREGAMENTO INICIAL
  ===================================================== */

  /* =====================================================
     RESERVA DE OBRAS
   ===================================================== */

  function mostrarToastReserva(mensagem, tipo = "success") {
    notificar(tipo, mensagem);
  }

  async function reservarObra(obraId, botao) {
    const id = Number(obraId);

    if (!Number.isInteger(id) || id <= 0 || !botao) {
      mostrarToastReserva(
        "Não foi possível identificar a obra selecionada.",
        "error",
      );
      return;
    }

    const conteudoOriginal = botao.innerHTML;

    botao.disabled = true;
    botao.setAttribute("aria-busy", "true");
    botao.innerHTML = `
      <i class="fa-solid fa-spinner fa-spin"></i>
      <span>Reservando...</span>
    `;

    try {
      const resposta = await requisicaoComCsrf("/api/reservas", {
        method: "POST",
        headers: {
          "Content-Type": "application/json",
          Accept: "application/json",
        },
        body: JSON.stringify({
          obraId: id,
        }),
      });

      await lerRespostaHttp(resposta, {
        mensagemPadrao: "Não foi possível realizar a reserva.",
        redirecionarParaLogin: true,
      });

      /*
       * O backend já persistiu a reserva. Aqui sincronizamos
       * apenas o estado visual das coleções do acervo.
       */
      const obraNoAcervo = obras.find((obra) => obra.id === id);

      if (obraNoAcervo) {
        obraNoAcervo.status = "RESERVADO";
        obraNoAcervo.reservadaPeloUsuario = true;
      }

      const obraNosResultados = resultadosAtuais.find((obra) => obra.id === id);

      if (obraNosResultados) {
        obraNosResultados.status = "RESERVADO";
        obraNosResultados.reservadaPeloUsuario = true;
      }

      renderResults(resultadosAtuais);

      mostrarToastReserva(
        "Reserva solicitada com sucesso. Acompanhe a confirmação em Minhas Reservas.",
        "success",
      );

    } catch (erro) {
      console.error("Erro ao reservar obra:", erro);

      if (botao.isConnected) {
        botao.disabled = false;
        botao.removeAttribute("aria-busy");
        botao.innerHTML = conteudoOriginal;
      }

      mostrarToastReserva(
        erro.message || "Não foi possível realizar a reserva.",
        "error",
      );
    }
  }

  /* =====================================================
     AÇÕES DOS CARDS
   ===================================================== */

  resultsList.addEventListener("click", async (event) => {
    const botaoDescricao = event.target.closest(".book-description-toggle");

    if (botaoDescricao) {
      const bloco = botaoDescricao.closest(".book-description-block");
      const descricao = bloco?.querySelector(".book-description");

      if (!bloco || !descricao) return;

      const obraId = bloco.dataset.obraId;
      const expandir = !descricoesExpandidas.has(obraId);

      if (expandir) descricoesExpandidas.add(obraId);
      else descricoesExpandidas.delete(obraId);

      descricao.classList.toggle("is-collapsed", !expandir);
      botaoDescricao.setAttribute("aria-expanded", String(expandir));
      botaoDescricao.textContent = expandir ? "Mostrar menos" : "Mostrar mais";
      return;
    }

    const botaoReserva = event.target.closest(".button-reserve");

    if (!botaoReserva || botaoReserva.disabled) {
      return;
    }

    await reservarObra(botaoReserva.dataset.obraId, botaoReserva);
  });

  await carregarObras();
  await identificarReservasDoUsuario();

  resultadosAtuais = [...obras];

  renderResults(resultadosAtuais, { reiniciarPagina: true });
});
