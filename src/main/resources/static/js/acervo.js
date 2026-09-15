let obras = [];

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
      ? `/uploads/${obra.nomeArquivoCapa}`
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
        .map((categoria) => `<span>${categoria}</span>`)
        .join("");

      /* =================================================
         DISPONIBILIDADE
      ================================================= */

      const disponivel = obra.status === "DISPONIVEL";

      const disponibilidade = disponivel
        ? `
          <span class="availability available">
            <i class="fa-solid fa-circle"></i>
            Livre
          </span>
        `
        : `
          <span class="availability unavailable">
            <i class="fa-solid fa-circle"></i>
            Emprestado
          </span>
        `;

      /* =================================================
         AÇÃO DA OBRA
      ================================================= */

      const acao = disponivel
        ? `
          <button
            type="button"
            class="button-reserve"
          >
            <i class="fa-regular fa-bookmark"></i>
            Reservar
          </button>
        `
        : `
          <button
            type="button"
            class="button-queue"
          >
            <i class="fa-solid fa-user-group"></i>
            Entrar na fila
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
                src="${obra.capa}"
                alt="Capa da obra ${obra.titulo}"
              />

            </div>


            <!-- Informações -->
            <div class="book-information">

              <!-- Cabeçalho -->
              <div class="book-heading">

                <div>

                  <a
                    href="/estante/${obra.id}"
                    class="book-title"
                  >
                    ${obra.titulo}
                  </a>

                  <p class="book-author">
                    ${obra.autor}
                  </p>

                </div>


                ${disponibilidade}

              </div>


              <!-- Metadados -->
              <div class="book-metadata">

                <span>
                  <i class="fa-solid fa-book-open"></i>
                  ${obra.tipo}
                </span>

                <span>
                  <i class="fa-regular fa-calendar"></i>
                  ${obra.ano ?? "Ano não informado"}
                </span>

                <span class="obra-isbn">
                  <i class="fa-solid fa-barcode"></i>
                  ISBN: ${obra.isbn}
                </span>

              </div>


              <!-- Descrição -->
              <p class="book-description">
                ${obra.descricao}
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
                    href="/estante/${obra.id}"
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

  await carregarObras();

  resultadosAtuais = [...obras];

  renderResults(resultadosAtuais);
});
