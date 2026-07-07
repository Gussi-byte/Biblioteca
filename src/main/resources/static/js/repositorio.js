// ==========================================
// SELETORES E CONSTANTES DO ARQUIVO ORIGINAL
// ==========================================
const modal = document.getElementById("modalObra");
const modalBox = document.querySelector(".modal-box");
const abrirModal = document.getElementById("abrirModal");
const abrirModalCard = document.getElementById("abrirModalCard");
const fecharModal = document.getElementById("fecharModal");
const cancelarModal = document.getElementById("cancelarModal");
const modalTitulo = document.getElementById("modalTitulo");
const btnSalvar = document.querySelector(".btn-salvar");
const deletarModal = document.getElementById("deletarModal");
const contadorExibicao = document.getElementById("contadorExibicao");

// 2. No JS, crie os seletores
const idiomaObra = document.getElementById("idiomaObra");
const quantidadePaginas = document.getElementById("quantidadePaginas");

const formObra = document.querySelector(".obra-form");

const inputCapa = document.getElementById("inputCapa");
const fileName = document.querySelector(".file-name");
const coverPreviewBox = document.getElementById("coverPreviewBox");
const capaPreview = document.getElementById("capaPreview");

const zoomCoverBtn = document.getElementById("zoomCoverBtn");
const imageZoomOverlay = document.getElementById("imageZoomOverlay");
const imageZoomClose = document.getElementById("imageZoomClose");
const zoomImage = document.getElementById("zoomImage");

const bookGrid = document.getElementById("bookGrid");
const contadorObras = document.getElementById("contadorObras");

// ==========================================
// SELETORES DA LÓGICA DE FILTRAGEM
// ==========================================
const campoBusca = document.getElementById("campoBusca");
const iconeTitulo = document.getElementById("botaoCampoFiltro");
const campoFiltroTexto = document.getElementById("campoFiltroTexto");

let campoFiltroAtual = "titulo";
const camposFiltro = ["titulo", "autores", "data", "tag"];
const labelsFiltro = {
  titulo: "Título",
  autores: "Autor",
  data: "Data",
  tag: "Tag",
};

// ==========================================
// SELETORES E ESTADO DA NOVA LÓGICA DE TAGS (CHIPS)
// ==========================================
const tagChips = document.querySelectorAll(".tag-chip");
let tagsSelecionadas = [];

// ==========================================
// ESTADO DA APLICAÇÃO (LOCALSTORAGE)
// ==========================================
const STORAGE_KEY = "biblioteca_obras";
let obras = JSON.parse(localStorage.getItem(STORAGE_KEY)) || [];
let obraSelecionadaId = null;
let modoEdicao = false;

// Salva o estado atual no LocalStorage
function salvarLocalStorage() {
  localStorage.setItem(STORAGE_KEY, JSON.stringify(obras));
}

// Retorna a classe CSS correspondente ao badge de status
function getStatusClass(status) {
  if (!status) return "draft";
  const statusLimpo = status
    .toLowerCase()
    .normalize("NFD")
    .replace(/[\u0300-\u036f]/g, "");

  if (statusLimpo.includes("disponivel")) return "available";
  if (statusLimpo.includes("emprestado")) return "borrowed";
  if (statusLimpo.includes("revisao")) return "maintenance";
  if (statusLimpo.includes("rascunho")) return "draft";

  return "draft";
}

// ==========================================
// FUNÇÕES DE GERENCIAMENTO DOS CHIPS DE TAGS
// ==========================================
function limparTagsSelecionadas() {
  tagsSelecionadas = [];
  tagChips.forEach((chip) => {
    chip.classList.remove("active");
  });
}

function preencherTagsSelecionadas(tags = []) {
  limparTagsSelecionadas();
  tagsSelecionadas = tags;
  tagChips.forEach((chip) => {
    if (tags.includes(chip.dataset.tag)) {
      chip.classList.add("active");
    }
  });
}

// ==========================================
// LOGICA DE CONTROLE DE POPUPS E MODAIS
// ==========================================

function fecharPopup() {
  if (modal) {
    modal.classList.remove("active");
  }

  if (formObra) {
    formObra.reset();
    const sinopse = document.getElementById("sinopse");
    if (sinopse) sinopse.value = "";
  }

  limparTagsSelecionadas();

  if (fileName) fileName.textContent = "";
  if (capaPreview) {
    capaPreview.src = "";
    capaPreview.style.display = "none";
  }
  if (zoomImage) zoomImage.src = "";
  if (coverPreviewBox) coverPreviewBox.classList.remove("has-image");

  if (deletarModal) deletarModal.style.display = "none";
  if (modalBox) modalBox.classList.remove("edit-mode");

  obraSelecionadaId = null;
  modoEdicao = false;
}

function abrirCadastro() {
  modoEdicao = false;
  obraSelecionadaId = null;

  if (modalTitulo) modalTitulo.textContent = "Adicionar item";
  if (btnSalvar) btnSalvar.textContent = "Salvar";
  if (deletarModal) deletarModal.style.display = "none";
  if (modalBox) modalBox.classList.remove("edit-mode");

  limparTagsSelecionadas();

  if (modal) modal.classList.add("active");
}

function abrirEdicaoPorId(id) {
  const obra = obras.find((item) => item.id === id);
  if (!obra) return;

  modoEdicao = true;
  obraSelecionadaId = id;

  if (modalTitulo) modalTitulo.textContent = "Editar obra";
  if (btnSalvar) btnSalvar.textContent = "Salvar alterações";
  if (deletarModal) deletarModal.style.display = "inline-flex";
  if (modalBox) modalBox.classList.add("edit-mode");

  if (formObra) {
    const campos = formObra.querySelectorAll("input, select");
    if (campos.length > 7) {
      campos[0].value = obra.titulo || "";
      campos[1].value = obra.subtitulo || "";
      campos[2].value = obra.autores || "";
      campos[3].value = obra.isbn || "";
      campos[4].value = obra.edicao || "";
      campos[5].value = obra.volume || "";
      campos[6].value = obra.ano || "";
      campos[7].value = obra.status || "Disponível";
    }
  }

  // 4. Na edição, adicione (Removendo o uso de campos[8] e campos[9]):
  if (idiomaObra) idiomaObra.value = obra.idioma || "Português";
  if (quantidadePaginas) quantidadePaginas.value = obra.paginas || "";

  preencherTagsSelecionadas(obra.tags || []);

  const sinopse = document.getElementById("sinopse");
  if (sinopse) sinopse.value = obra.sinopse || "";

  if (obra.capa) {
    if (capaPreview) {
      capaPreview.src = obra.capa;
      capaPreview.style.display = "block";
    }
    if (zoomImage) zoomImage.src = obra.capa;
    if (coverPreviewBox) coverPreviewBox.classList.add("has-image");
    if (fileName) fileName.textContent = "Capa carregada";
  }

  if (modal) modal.classList.add("active");
}

// ==========================================
// RENDERIZAÇÃO EM TELA COM FILTRAGEM DINÂMICA
// ==========================================
function renderizarObras() {
  if (!bookGrid) return;

  const addCard = document.getElementById("abrirModalCard");

  bookGrid.innerHTML = "";
  if (addCard) {
    bookGrid.appendChild(addCard);
  }

  const termoBusca = campoBusca ? campoBusca.value.toLowerCase().trim() : "";

  const obrasFiltradas = obras.filter((obra) => {
    if (!termoBusca) return true;

    if (campoFiltroAtual === "tag") {
      const listaTags = obra.tags || [];
      return listaTags.some((t) =>
        String(t).toLowerCase().includes(termoBusca),
      );
    }

    const campoAlvo = campoFiltroAtual === "data" ? "ano" : campoFiltroAtual;
    const valor = String(obra[campoAlvo] || "").toLowerCase();
    return valor.includes(termoBusca);
  });

  obrasFiltradas.forEach((obra) => {
    const card = document.createElement("article");
    card.className = "book-card";
    card.dataset.id = obra.id;

    const capaHTML = obra.capa
      ? `<div class="cover image-cover"><img src="${obra.capa}" alt="Capa de ${obra.titulo}"></div>`
      : `<div class="cover placeholder"><i class="fa-regular fa-image"></i><small>Sem capa</small></div>`;

    const tags = obra.tags || [];
    const tagsVisiveis = tags.slice(0, 2);
    const tagsRestantes = tags.length - tagsVisiveis.length;

    const tagsHTML = tags.length
      ? `
        <div class="book-tags">
          ${tagsVisiveis.map((tag) => `<span class="book-tag">${tag}</span>`).join("")}

          ${
            tagsRestantes > 0
              ? `<span class="book-tag more-tags">+${tagsRestantes}</span>`
              : ""
          }

          <div class="tags-popover">
            ${tags.map((tag) => `<span class="book-tag">${tag}</span>`).join("")}
          </div>
        </div>
      `
      : "";

    card.innerHTML = `
      ${capaHTML}

      <h4>${obra.titulo || "Obra sem título"}</h4>
      <p>${obra.autores || "Autor pendente"}</p>

      <span class="status ${getStatusClass(obra.status)}">
        ${obra.status || "Disponível"}
      </span>

      ${tagsHTML}
    `;

    card.addEventListener("click", () => abrirEdicaoPorId(obra.id));
    bookGrid.appendChild(card);
  });

  if (contadorObras) {
    contadorObras.textContent =
      obras.length === 1
        ? "1 livro armazenado"
        : `${obras.length} livros armazenados`;
  }

  if (contadorExibicao) {
    contadorExibicao.textContent = `Exibindo ${obrasFiltradas.length} de ${obras.length} livros`;
  }
}

// ==========================================
// MAPEAMENTO DE EVENTOS DA INTERFACE (LISTENERS)
// ==========================================

tagChips.forEach((chip) => {
  chip.addEventListener("click", () => {
    const tag = chip.dataset.tag;
    chip.classList.toggle("active");

    if (chip.classList.contains("active")) {
      if (!tagsSelecionadas.includes(tag)) {
        tagsSelecionadas.push(tag);
      }
    } else {
      tagsSelecionadas = tagsSelecionadas.filter((item) => item !== tag);
    }
  });
});

if (campoBusca) {
  campoBusca.addEventListener("input", renderizarObras);
}

if (iconeTitulo) {
  iconeTitulo.addEventListener("click", () => {
    const indexAtual = camposFiltro.indexOf(campoFiltroAtual);
    const proximoIndex = (indexAtual + 1) % camposFiltro.length;

    campoFiltroAtual = camposFiltro[proximoIndex];
    if (campoFiltroTexto) {
      campoFiltroTexto.textContent = labelsFiltro[campoFiltroAtual];
    }

    renderizarObras();
  });
}

if (abrirModal) {
  abrirModal.addEventListener("click", abrirCadastro);
}

if (abrirModalCard) {
  abrirModalCard.addEventListener("click", abrirCadastro);
}

if (fecharModal) fecharModal.addEventListener("click", fecharPopup);
if (cancelarModal) cancelarModal.addEventListener("click", fecharPopup);

if (modal) {
  modal.addEventListener("click", (event) => {
    if (event.target === modal) {
      fecharPopup();
    }
  });
}

if (deletarModal) {
  deletarModal.addEventListener("click", () => {
    if (!modoEdicao || !obraSelecionadaId) return;

    const confirmar = confirm(
      "Tem certeza que deseja deletar esta obra do catálogo?",
    );

    if (!confirmar) return;

    obras = obras.filter((obra) => obra.id !== obraSelecionadaId);

    salvarLocalStorage();
    renderizarObras();
    fecharPopup();
  });
}

if (formObra) {
  formObra.addEventListener("submit", (event) => {
    event.preventDefault();

    const campos = formObra.querySelectorAll("input, select");
    const sinopse = document.getElementById("sinopse");

    if (campos.length > 7) {
      const dadosObra = {
        titulo: campos[0].value,
        subtitulo: campos[1].value,
        autores: campos[2].value,
        isbn: campos[3].value,
        edicao: campos[4].value,
        volume: campos[5].value,
        ano: campos[6].value,
        status: campos[7].value,
        // 3. No salvamento, troque isto por isto:
        idioma: idiomaObra ? idiomaObra.value : "Português",
        paginas: quantidadePaginas ? quantidadePaginas.value : "",
        
        tags: [...tagsSelecionadas],
        sinopse: sinopse ? sinopse.value : "",
        capa:
          capaPreview &&
          capaPreview.src &&
          !capaPreview.src.endsWith(window.location.pathname)
            ? capaPreview.src
            : "",
      };

      if (modoEdicao && obraSelecionadaId) {
        obras = obras.map((obra) =>
          obra.id === obraSelecionadaId ? { ...obra, ...dadosObra } : obra,
        );
      } else {
        obras.push({
          id: crypto.randomUUID(),
          ...dadosObra,
        });
      }

      salvarLocalStorage();
      renderizarObras();
      fecharPopup();
    }
  });
}

if (inputCapa && capaPreview) {
  inputCapa.addEventListener("change", () => {
    const arquivo = inputCapa.files[0];

    if (!arquivo) return;

    if (fileName) {
      fileName.textContent = arquivo.name;
    }

    const leitor = new FileReader();

    leitor.onload = () => {
      capaPreview.src = leitor.result;
      capaPreview.style.display = "block";

      if (zoomImage) {
        zoomImage.src = leitor.result;
      }

      if (coverPreviewBox) {
        coverPreviewBox.classList.add("has-image");
      }
    };

    leitor.readAsDataURL(arquivo);
  });
}

if (zoomCoverBtn && imageZoomOverlay) {
  zoomCoverBtn.addEventListener("click", () => {
    imageZoomOverlay.classList.add("active");
  });
}

if (imageZoomClose) {
  imageZoomClose.addEventListener("click", () => {
    imageZoomOverlay.classList.remove("active");
  });
}

if (imageZoomOverlay) {
  imageZoomOverlay.addEventListener("click", (event) => {
    if (event.target === imageZoomOverlay) {
      imageZoomOverlay.classList.remove("active");
    }
  });
}

// ==========================================
// INICIALIZAÇÃO DA APLICAÇÃO
// ==========================================
limparTagsSelecionadas();
renderizarObras();