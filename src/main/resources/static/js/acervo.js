const obras = [
  {
    titulo: "100 maiores mistérios do mundo",
    tipo: "Livros",
    material: "Livro",
    ano: "2009",
    localizacao: "001.94 S755w.Ph 2009",
    autor: "Vários autores",
    assunto: "Mistérios",
    descricao:
      "Uma coletânea fascinante que explora alguns dos maiores enigmas da humanidade, desde civilizações antigas até os mistérios modernos.",
    tags: ["Mistérios", "História", "Curiosidades"],
    imagem: "/img/vazio.gif",
    disponivel: true,
  },
  {
    titulo: "História de Pires do Rio",
    tipo: "Livros",
    material: "Livro",
    ano: "2020",
    localizacao: "981.73 H673p 2020",
    autor: "João da Silva",
    assunto: "História local",
    descricao:
      "Um registro sobre o desenvolvimento histórico, social e cultural do município de Pires do Rio desde sua fundação.",
    tags: ["História regional", "Pires do Rio", "Memória"],
    imagem: "/img/vazio.gif",
    disponivel: true,
  },
  {
    titulo: "Literatura brasileira contemporânea",
    tipo: "Artigos",
    material: "Artigo",
    ano: "2024",
    localizacao: "869.9 L776b 2024",
    autor: "Ana Paula Martins",
    assunto: "Literatura",
    descricao:
      "Uma análise crítica das principais obras e autores da literatura brasileira produzida no século XXI.",
    tags: ["Literatura", "Brasil", "Crítica literária"],
    imagem: "/img/vazio.gif",
    disponivel: false,
    devolucao: "12/06/2025",
  },
  {
    titulo: "Sustentabilidade ambiental: conceitos e práticas",
    tipo: "Livros",
    material: "Livro",
    ano: "2018",
    localizacao: "363.7 M538s 2018",
    autor: "Carlos Alberto Mendes",
    assunto: "Meio ambiente",
    descricao:
      "Apresenta conceitos de sustentabilidade e práticas para a conservação ambiental em diferentes contextos.",
    tags: ["Meio ambiente", "Sustentabilidade", "Ecologia"],
    imagem: "/img/vazio.gif",
    disponivel: true,
  },
];

document.addEventListener("DOMContentLoaded", () => {
  const searchForm = document.querySelector(".search-form");
  const searchInput = document.querySelector(".search-input");
  const searchFilter = document.querySelector(".search-filter");
  const resultsList = document.querySelector(".results-list");
  const mobileMenuButton = document.querySelector(".mobile-menu-button");
  const navLinks = document.querySelector(".nav-links");
  const mobileMenuOverlay = document.querySelector(".mobile-menu-overlay");

  const resultsHeaderText = document.querySelector(".results-summary h1 span");

  const resultsCount = document.querySelector(".results-summary p");

  const searchTabs = document.querySelectorAll(".search-tab");

  const sidebarCheckboxes = document.querySelectorAll(
    ".filters-sidebar input[type='checkbox']",
  );

  const itemsPerPageSelect = document.querySelector("#itensPorPagina");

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

  let activeTab = "Pesquisa Geral";
  let resultadosAtuais = [...obras];

  function renderResults(lista) {
    resultsList.innerHTML = "";

    const limiteSelecionado = Number(itemsPerPageSelect?.value ?? lista.length);

    const limite = Number.isNaN(limiteSelecionado)
      ? lista.length
      : limiteSelecionado;

    const itensVisiveis = lista.slice(0, limite);

    resultsCount.textContent = `${lista.length} resultado${lista.length !== 1 ? "s" : ""} encontrado${lista.length !== 1 ? "s" : ""}`;

    if (lista.length === 0) {
      resultsList.innerHTML = `
        <div class="no-results">
          Nenhuma obra encontrada.
        </div>
      `;

      return;
    }

    itensVisiveis.forEach((obra, index) => {
      const tags = obra.tags.map((tag) => `<span>${tag}</span>`).join("");

      const disponibilidade = obra.disponivel
        ? `
          <span class="availability available">
            <i class="fa-solid fa-circle"></i>
            Livre
          </span>
        `
        : `
          <div class="availability-wrapper">
            <span class="availability unavailable">
              <i class="fa-solid fa-circle"></i>
              Emprestado
            </span>

            <small>Devolução: ${obra.devolucao}</small>
          </div>
        `;

      const acao = obra.disponivel
        ? `
          <button type="button" class="button-reserve">
            <i class="fa-regular fa-bookmark"></i>
            Reservar
          </button>
        `
        : `
          <button type="button" class="button-queue">
            <i class="fa-solid fa-user-group"></i>
            Entrar na fila
          </button>
        `;

      resultsList.insertAdjacentHTML(
        "beforeend",
        `
          <article class="book-card">
            <span class="result-number">${index + 1}</span>

            <div class="book-cover">
              <img
                src="${obra.imagem}"
                alt="Capa da obra ${obra.titulo}"
              />
            </div>

            <div class="book-information">
              <div class="book-heading">
                <div>
                  <a href="#" class="book-title">
                    ${obra.titulo}
                  </a>

                  <p class="book-author">
                    ${obra.autor}
                  </p>
                </div>

                ${disponibilidade}
              </div>

              <div class="book-metadata">
                <span>
                  <i class="fa-solid fa-book-open"></i>
                  ${obra.material}
                </span>

                <span>
                  <i class="fa-regular fa-calendar"></i>
                  ${obra.ano}
                </span>

                <span>
                  <i class="fa-solid fa-location-dot"></i>
                  Setor ${obra.localizacao}
                </span>
              </div>

              <p class="book-description">
                ${obra.descricao}
              </p>

              <div class="book-footer">
                <div class="book-tags">
                  ${tags}
                </div>

                <div class="book-actions">
                  <a href="#" class="button-details">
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

  function getCheckedValues() {
    return [...sidebarCheckboxes]
      .filter((input) => input.checked)
      .map((input) => {
        const label = input.closest(".filter-option");

        const texto = label?.querySelector("span")?.textContent.trim();

        return texto ?? "";
      });
  }

  function filterResults() {
    const searchTerm = searchInput.value.toLowerCase().trim();

    const filterType = searchFilter.value;
    const checkedValues = getCheckedValues();

    resultadosAtuais = obras.filter((obra) => {
      let matchSearch = true;
      let matchSidebar = true;
      let matchTab = true;

      if (searchTerm) {
        if (filterType === "titulo") {
          matchSearch = obra.titulo.toLowerCase().includes(searchTerm);
        } else if (filterType === "autor") {
          matchSearch = obra.autor.toLowerCase().includes(searchTerm);
        } else if (filterType === "assunto") {
          matchSearch = obra.assunto.toLowerCase().includes(searchTerm);
        } else {
          matchSearch =
            obra.titulo.toLowerCase().includes(searchTerm) ||
            obra.autor.toLowerCase().includes(searchTerm) ||
            obra.assunto.toLowerCase().includes(searchTerm) ||
            obra.ano.includes(searchTerm);
        }
      }

      if (checkedValues.length > 0) {
        matchSidebar =
          checkedValues.includes(obra.tipo) || checkedValues.includes(obra.ano);
      }

      if (activeTab === "E-books") {
        matchTab = obra.tipo === "E-books";
      } else if (activeTab === "Artigos") {
        matchTab = obra.tipo === "Artigos";
      } else if (activeTab === "Arquivos") {
        matchTab = obra.tipo === "Arquivos";
      }

      return matchSearch && matchSidebar && matchTab;
    });

    const nomeFiltro = searchFilter.options[searchFilter.selectedIndex].text;

    resultsHeaderText.textContent = searchTerm
      ? `${nomeFiltro}: "${searchInput.value}"`
      : "Termo livre";

    renderResults(resultadosAtuais);
  }

  searchForm.addEventListener("submit", (event) => {
    event.preventDefault();
    filterResults();
  });

  searchInput.addEventListener("input", filterResults);
  searchFilter.addEventListener("change", filterResults);

  sidebarCheckboxes.forEach((checkbox) => {
    checkbox.addEventListener("change", filterResults);
  });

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

  itemsPerPageSelect?.addEventListener("change", () => {
    renderResults(resultadosAtuais);
  });

  /* =====================================================
     MENU MOBILE
  ===================================================== */

  function toggleMobileMenu() {
    if (!mobileMenuButton || !navLinks || !mobileMenuOverlay) {
      return;
    }

    navLinks.classList.toggle("active");
    mobileMenuOverlay.classList.toggle("active");

    const isOpen = navLinks.classList.contains("active");

    mobileMenuButton.setAttribute("aria-expanded", isOpen);

    const icon = mobileMenuButton.querySelector("i");

    if (isOpen) {
      icon.classList.remove("fa-bars");
      icon.classList.add("fa-xmark");
    } else {
      icon.classList.remove("fa-xmark");
      icon.classList.add("fa-bars");
    }
  }

  mobileMenuButton?.addEventListener("click", toggleMobileMenu);

  mobileMenuOverlay?.addEventListener("click", () => {
    if (navLinks?.classList.contains("active")) {
      toggleMobileMenu();
    }
  });

  navLinks?.querySelectorAll("a").forEach((link) => {
    link.addEventListener("click", () => {
      if (navLinks.classList.contains("active")) {
        toggleMobileMenu();
      }
    });
  });

  renderResults(obras);
});
