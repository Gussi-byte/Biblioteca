/*
 * Tela pública do acervo.
 * Fluxo: busca as obras na API, normaliza o contrato recebido, mantém a lista
 * em memória e deriva dela a busca, os filtros, a paginação e as reservas.
 */
let obras = [];

function escaparHtml(valor) {
  return String(valor ?? "")
    .replaceAll("&", "&amp;")
    .replaceAll("<", "&lt;")
    .replaceAll(">", "&gt;")
    .replaceAll('"', "&quot;")
    .replaceAll("'", "&#039;");
}

function converterObraDaApi(obra) {
  return {
    id: obra.id,

    titulo: obra.titulo,

    autor: obra.autores?.length
      ? obra.autores.join(", ")
      : "Autor não informado",

    tipo: "Livro",

    ano: obra.anoPublicacao,

    isbn: obra.isbn || "Não informado",

    descricao: obra.descricao || "Descrição não informada",

    categorias: obra.categorias || [],

    status: obra.status,

    capa: obra.nomeArquivoCapa
      ? `/uploads/${encodeURIComponent(obra.nomeArquivoCapa)}`
      : "/img/vazio.gif",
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

    console.log("Obras carregadas do banco:", obras);
  } catch (erro) {
    console.error("Erro ao buscar as obras:", erro);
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

  /* =====================================================
     RENDERIZAÇÃO DAS OBRAS
  ===================================================== */

  function renderResults(lista) {
    resultsList.innerHTML = "";

    const limiteSelecionado = Number(itemsPerPageSelect?.value ?? lista.length);

    const limite = Number.isNaN(limiteSelecionado)
      ? lista.length
      : limiteSelecionado;

    const itensVisiveis = lista.slice(0, limite);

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
      } else if (obra.status === "RESERVADO") {
        disponibilidade = `
          <span class="availability unavailable">
            <i class="fa-solid fa-circle"></i>
            Reservado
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
              ${index + 1}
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
              <p class="book-description">
                ${escaparHtml(obra.descricao)}
              </p>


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

    renderResults(resultadosAtuais);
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
    renderResults(resultadosAtuais);
  });

  /* =====================================================
     CARREGAMENTO INICIAL
  ===================================================== */

  /* =====================================================
     RESERVA DE OBRAS
   ===================================================== */

  async function obterMensagemErroReserva(resposta) {
    try {
      const contentType = resposta.headers.get("content-type") || "";

      if (contentType.includes("application/json")) {
        const dados = await resposta.json();

        return (
          dados.message ||
          dados.mensagem ||
          dados.error ||
          "Não foi possível realizar a reserva."
        );
      }

      const texto = await resposta.text();
      return texto || "Não foi possível realizar a reserva.";
    } catch {
      return "Não foi possível realizar a reserva.";
    }
  }

  function mostrarToastReserva(mensagem, tipo = "success") {
    /*
     * O toast.js atual expõe window.toast.success(), error(),
     * warning() e info(). Não precisamos duplicar o componente.
     */
    if (window.toast && typeof window.toast[tipo] === "function") {
      window.toast[tipo](mensagem);
      return;
    }

    console.log(`[${tipo}] ${mensagem}`);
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
      if (typeof window.csrfFetch !== "function") {
        throw new Error("O componente de segurança CSRF não está disponível.");
      }

      const resposta = await window.csrfFetch("/api/reservas", {
        method: "POST",
        headers: {
          "Content-Type": "application/json",
          Accept: "application/json",
        },
        body: JSON.stringify({
          obraId: id,
        }),
      });

      if (!resposta.ok) {
        const mensagem = await obterMensagemErroReserva(resposta);
        throw new Error(mensagem);
      }

      const reserva = await resposta.json();

      /*
       * O backend já persistiu a reserva. Aqui sincronizamos
       * apenas o estado visual das coleções do acervo.
       */
      const obraNoAcervo = obras.find((obra) => obra.id === id);

      if (obraNoAcervo) {
        obraNoAcervo.status = "RESERVADO";
      }

      const obraNosResultados = resultadosAtuais.find((obra) => obra.id === id);

      if (obraNosResultados) {
        obraNosResultados.status = "RESERVADO";
      }

      renderResults(resultadosAtuais);

      mostrarToastReserva(
        "Reserva solicitada com sucesso. Acompanhe a confirmação em Minhas Reservas.",
        "success",
      );

      console.log("Reserva criada:", reserva);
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
    const botaoReserva = event.target.closest(".button-reserve");

    if (!botaoReserva || botaoReserva.disabled) {
      return;
    }

    await reservarObra(botaoReserva.dataset.obraId, botaoReserva);
  });

  await carregarObras();

  resultadosAtuais = [...obras];

  renderResults(resultadosAtuais);
});
