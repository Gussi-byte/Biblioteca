const obras = [
  {
    titulo: "100 maiores mistérios do mundo",
    tipo: "Livros",
    edicao: "2. ed.",
    ano: "2009",
    localizacao: "001.94 S755w.Ph 2009",
    autor: "Vários autores",
    assunto: "Mistérios"
  },
  {
    titulo: "História de Pires do Rio",
    tipo: "Livros",
    edicao: "1. ed.",
    ano: "2020",
    localizacao: "981.73 H673p 2020",
    autor: "Arquivo Municipal",
    assunto: "História local"
  },
  {
    titulo: "Literatura brasileira contemporânea",
    tipo: "Artigos",
    edicao: "Revista acadêmica",
    ano: "2024",
    localizacao: "869.9 L776b 2024",
    autor: "Maria Silva",
    assunto: "Literatura"
  },
  {
    titulo: "Jornal Cultural de Pires do Rio",
    tipo: "Periódicos",
    edicao: "Ano 3, n. 12",
    ano: "2024",
    localizacao: "PER J82 2024",
    autor: "Secretaria de Cultura",
    assunto: "Cultura"
  }
];

const searchForm = document.querySelector(".search-form");
const searchInput = document.querySelector(".search-input");
const searchFilter = document.querySelector(".search-filter");
const resultsList = document.querySelector(".results-list");
const resultsHeaderText = document.querySelector(".results-header h2 span");
const resultsCount = document.querySelector(".results-header p");
const searchTabs = document.querySelectorAll(".search-tab");
const sidebarCheckboxes = document.querySelectorAll(".filters-sidebar input[type='checkbox']");

let activeTab = "Pesquisa Geral";

function renderResults(lista) {
  resultsList.innerHTML = "";

  if (lista.length === 0) {
    resultsList.innerHTML = `
      <p class="no-results">Nenhuma obra encontrada.</p>
    `;
    resultsCount.textContent = "Resultados de 0 a 0 de 0 no total.";
    return;
  }

  resultsCount.textContent = `Resultados de 1 a ${lista.length} de ${lista.length} no total.`;

  lista.forEach((obra, index) => {
    resultsList.innerHTML += `
      <article class="book-result">
        <span class="result-number">${index + 1}.</span>

        <div class="result-content">
          <h3>${obra.titulo}</h3>

          <p><strong>Tipo do material:</strong> ${obra.tipo}</p>
          <p><strong>Edição:</strong> ${obra.edicao}</p>
          <p><strong>Ano de publicação:</strong> ${obra.ano}</p>
          <p><strong>Localização:</strong> ${obra.localizacao}</p>
        </div>
      </article>
    `;
  });
}

function getCheckedValues() {
  const checked = [...sidebarCheckboxes]
    .filter(input => input.checked)
    .map(input => input.parentElement.textContent.trim());

  return checked;
}

function filterResults() {
  const searchTerm = searchInput.value.toLowerCase().trim();
  const filterType = searchFilter.value;
  const checkedValues = getCheckedValues();

  let filtered = obras.filter(obra => {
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
      matchSidebar = checkedValues.includes(obra.tipo) || checkedValues.includes(obra.ano);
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

  resultsHeaderText.textContent = `${searchFilter.options[searchFilter.selectedIndex].text} ${searchTerm ? `>> "${searchInput.value}"` : ""}`;

  renderResults(filtered);
}

searchForm.addEventListener("submit", function (event) {
  event.preventDefault();
  filterResults();
});

searchInput.addEventListener("input", filterResults);
searchFilter.addEventListener("change", filterResults);

sidebarCheckboxes.forEach(checkbox => {
  checkbox.addEventListener("change", filterResults);
});

searchTabs.forEach(tab => {
  tab.addEventListener("click", function () {
    searchTabs.forEach(item => item.classList.remove("active"));
    this.classList.add("active");

    activeTab = this.textContent.trim();

    filterResults();
  });
});

renderResults(obras);