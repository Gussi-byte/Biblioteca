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

const idiomaObra = document.getElementById("idiomaObra");
const quantidadePaginas = document.getElementById("quantidadePaginas");

const formObra = document.querySelector(".obra-form");
const categoriasHidden = document.getElementById("categoriasHidden");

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

  if (categoriasHidden) categoriasHidden.value = "";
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
}

function abrirCadastro() {
  if (modalTitulo) modalTitulo.textContent = "Adicionar item";
  if (btnSalvar) btnSalvar.textContent = "Salvar";
  if (deletarModal) deletarModal.style.display = "none";
  if (modalBox) modalBox.classList.remove("edit-mode");

  limparTagsSelecionadas();

  if (modal) modal.classList.add("active");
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

    const tagsAtivas = Array.from(
      document.querySelectorAll(".tag-chip.active"),
    ).map((c) => c.dataset.tag);
    categoriasHidden.value = tagsAtivas.join(",");
  });
});

if (iconeTitulo) {
  iconeTitulo.addEventListener("click", () => {
    const indexAtual = camposFiltro.indexOf(campoFiltroAtual);
    const proximoIndex = (indexAtual + 1) % camposFiltro.length;

    campoFiltroAtual = camposFiltro[proximoIndex];
    if (campoFiltroTexto) {
      campoFiltroTexto.textContent = labelsFiltro[campoFiltroAtual];
    }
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
