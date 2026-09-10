// ======================================================
// REPOSITÓRIO.JS
// Cadastro, edição, exclusão, tags e upload de capas
// Integração: Thymeleaf + Spring Boot + PostgreSQL
// ======================================================

"use strict";

// ======================================================
// 1. SELETORES PRINCIPAIS
// ======================================================

const modal = document.getElementById("modalObra");
const modalBox = document.querySelector(".modal-box");
const modalTitulo = document.getElementById("modalTitulo");

const abrirModal = document.getElementById("abrirModal");
const abrirModalCard = document.getElementById("abrirModalCard");
const fecharModal = document.getElementById("fecharModal");
const cancelarModal = document.getElementById("cancelarModal");

const formObra = document.querySelector(".obra-form");
const btnSalvar = document.querySelector(".btn-salvar");
const btnDeletar = document.getElementById("deletarModal");

const campoId = document.getElementById("obra-id");
const campoTitulo = document.getElementById("obra-titulo");
const campoSubtitulo = document.getElementById("obra-subtitulo");
const campoAutores = document.getElementById("obra-autores");
const campoIsbn = document.getElementById("obra-isbn");
const campoEdicao = document.getElementById("obra-edicao");
const campoVolume = document.getElementById("obra-volume");
const campoAno = document.getElementById("obra-ano");
const campoStatus = document.getElementById("obra-status");
const campoIdioma = document.getElementById("idiomaObra");
const campoPaginas = document.getElementById("quantidadePaginas");
const campoDescricao = document.getElementById("obra-descricao");

const categoriasHidden = document.getElementById("categoriasHidden");
const tagChips = document.querySelectorAll(".tag-chip");

const inputCapa = document.getElementById("inputCapa");
const fileName = document.querySelector(".file-name");
const coverPreviewBox = document.getElementById("coverPreviewBox");
const capaPreview = document.getElementById("capaPreview");

const zoomCoverBtn = document.getElementById("zoomCoverBtn");
const imageZoomOverlay = document.getElementById("imageZoomOverlay");
const imageZoomClose = document.getElementById("imageZoomClose");
const zoomImage = document.getElementById("zoomImage");

const campoBusca = document.getElementById("campoBusca");
const botaoCampoFiltro = document.getElementById("botaoCampoFiltro");
const campoFiltroTexto = document.getElementById("campoFiltroTexto");
const contadorObras = document.getElementById("contadorObras");
const contadorExibicao = document.getElementById("contadorExibicao");

// Seletores do Menu Mobile
const sidebar = document.getElementById("sidebar");
const sidebarOverlay = document.getElementById("sidebarOverlay");
const abrirMenuMobile = document.getElementById("abrirMenuMobile");
const fecharMenuMobile = document.getElementById("fecharMenuMobile");

// ======================================================
// 2. ESTADO DA INTERFACE
// ======================================================

let tagsSelecionadas = [];
let campoFiltroAtual = "titulo";

const camposFiltro = ["titulo", "autores", "data", "tag"];

const labelsFiltro = {
  titulo: "Título",
  autores: "Autor",
  data: "Data",
  tag: "Tag",
};

// Mapeamento de todos os elementos da DOM e definição do estado local.
// A constante TAMANHO_MAXIMO_CAPA impõe uma restrição de 5MB no cliente.

const TAMANHO_MAXIMO_CAPA = 5 * 1024 * 1024;

function definirValor(elemento, valor, valorPadrao = "") {
  if (elemento) {
    elemento.value = valor ?? valorPadrao;
  }
}

function normalizarTexto(texto) {
  return String(texto ?? "")
    .toLowerCase()
    .normalize("NFD")
    .replace(/[\u0300-\u036f]/g, "")
    .trim();
}

function extrairNomes(lista, propriedadeAlternativa) {
  if (Array.isArray(lista)) {
    return lista
      .map((item) => {
        if (typeof item === "string") return item;
        return item?.nome;
      })
      .filter(Boolean);
  }

  if (Array.isArray(propriedadeAlternativa)) {
    return propriedadeAlternativa.filter(Boolean);
  }

  if (typeof propriedadeAlternativa === "string") {
    return propriedadeAlternativa
      .split(",")
      .map((nome) => nome.trim())
      .filter(Boolean);
  }

  return [];
}

function definirEstadoBotaoSalvar(texto, desabilitado = false) {
  if (!btnSalvar) return;

  btnSalvar.textContent = texto;
  btnSalvar.disabled = desabilitado;
}

function obterIdObraAtual() {
  return campoId?.value?.trim() || "";
}

/**
 * Sincroniza o array de tags selecionadas com o input hidden
 * que é enviado no formulário para o backend.
 */

function sincronizarCategoriasHidden() {
  if (categoriasHidden) {
    categoriasHidden.value = tagsSelecionadas.join(",");
  }
}

function limparTagsSelecionadas() {
  tagsSelecionadas = [];

  tagChips.forEach((chip) => {
    chip.classList.remove("active");
  });

  sincronizarCategoriasHidden();
}

function preencherTagsSelecionadas(tags = []) {
  limparTagsSelecionadas();

  const tagsNormalizadas = tags
    .map((tag) => String(tag).trim())
    .filter(Boolean);

  tagsSelecionadas = [...new Set(tagsNormalizadas)];

  tagChips.forEach((chip) => {
    const tag = chip.dataset.tag;

    if (tagsSelecionadas.includes(tag)) {
      chip.classList.add("active");
    }
  });

  sincronizarCategoriasHidden();
}

function alternarTag(chip) {
  const tag = chip.dataset.tag;

  if (!tag) return;

  chip.classList.toggle("active");

  if (chip.classList.contains("active")) {
    if (!tagsSelecionadas.includes(tag)) {
      tagsSelecionadas.push(tag);
    }
  } else {
    tagsSelecionadas = tagsSelecionadas.filter(
      (tagSelecionada) => tagSelecionada !== tag,
    );
  }

  sincronizarCategoriasHidden();
}

// ======================================================
// 5. CONTROLE DA CAPA
// ======================================================

function limparPreviewCapa(mensagem = "Nenhum arquivo selecionado") {
  if (inputCapa) {
    inputCapa.value = "";
  }

  if (fileName) {
    fileName.textContent = mensagem;
  }

  if (capaPreview) {
    capaPreview.src = "";
    capaPreview.style.display = "none";
  }

  if (zoomImage) {
    zoomImage.src = "";
  }

  if (coverPreviewBox) {
    coverPreviewBox.classList.remove("has-image");
  }
}

function exibirImagemNoPreview(caminhoImagem) {
  if (!caminhoImagem) {
    limparPreviewCapa("Nenhuma capa cadastrada");
    return;
  }

  if (capaPreview) {
    capaPreview.src = caminhoImagem;
    capaPreview.style.display = "block";
  }

  if (zoomImage) {
    zoomImage.src = caminhoImagem;
  }

  if (coverPreviewBox) {
    coverPreviewBox.classList.add("has-image");
  }
}

function exibirCapaExistente(nomeArquivoCapa) {
  if (inputCapa) {
    inputCapa.value = "";
  }

  if (!nomeArquivoCapa) {
    limparPreviewCapa("Nenhuma capa cadastrada");
    return;
  }

  const caminhoCapa = `/uploads/${encodeURIComponent(nomeArquivoCapa)}`;

  exibirImagemNoPreview(caminhoCapa);

  if (fileName) {
    fileName.textContent =
      "Capa atual — selecione outra imagem apenas para substituí-la";
  }
}

/**
 * Validação de cliente para garantir que apenas imagens dentro
 * do limite de tamanho sejam processadas antes do envio.
 */

function validarArquivoCapa(arquivo) {
  if (!arquivo) return false;

  if (!arquivo.type.startsWith("image/")) {
    alert("Selecione um arquivo de imagem válido.");
    return false;
  }

  if (arquivo.size > TAMANHO_MAXIMO_CAPA) {
    alert("A imagem deve ter no máximo 5 MB.");
    return false;
  }

  return true;
}

function visualizarNovaCapa(arquivo) {
  if (!validarArquivoCapa(arquivo)) {
    limparPreviewCapa();
    return;
  }

  if (fileName) {
    fileName.textContent = arquivo.name;
  }

  const leitor = new FileReader();

  leitor.onload = () => {
    exibirImagemNoPreview(leitor.result);
  };

  leitor.onerror = () => {
    alert("Não foi possível carregar a prévia da imagem.");
    limparPreviewCapa();
  };

  leitor.readAsDataURL(arquivo);
}

// ======================================================
// 6. CONTROLE DO MODAL
// ======================================================

function resetarFormulario() {
  if (formObra) {
    formObra.reset();
  }

  definirValor(campoId, "");
  limparTagsSelecionadas();
  limparPreviewCapa();

  if (imageZoomOverlay) {
    imageZoomOverlay.classList.remove("active");
  }
}

function abrirCadastro() {
  resetarFormulario();

  if (modalTitulo) {
    modalTitulo.textContent = "Adicionar item";
  }

  definirEstadoBotaoSalvar("Salvar obra");

  if (btnDeletar) {
    btnDeletar.style.display = "none";
  }

  if (modalBox) {
    modalBox.classList.remove("edit-mode");
  }

  if (modal) {
    modal.classList.add("active");
  }
}

function fecharPopup() {
  if (modal) {
    modal.classList.remove("active");
  }

  resetarFormulario();

  if (btnDeletar) {
    btnDeletar.style.display = "none";
  }

  if (modalBox) {
    modalBox.classList.remove("edit-mode");
  }
}

// ======================================================
// 7. POPULAR FORMULÁRIO DE EDIÇÃO
// ======================================================

function popularFormulario(obra) {
  definirValor(campoId, obra.id);
  definirValor(campoTitulo, obra.titulo);
  definirValor(campoSubtitulo, obra.subtitulo);
  definirValor(campoIsbn, obra.isbn);
  definirValor(campoEdicao, obra.edicao);
  definirValor(campoVolume, obra.volume);
  definirValor(campoAno, obra.anoPublicacao);
  definirValor(campoStatus, obra.status, "DISPONIVEL");
  definirValor(campoIdioma, obra.idioma, "Português");
  definirValor(campoPaginas, obra.quantidadePaginas);
  definirValor(campoDescricao, obra.descricao);

  const nomesAutores = extrairNomes(obra.autores, obra.autoresNomes);

  definirValor(campoAutores, nomesAutores.join(", "));

  const nomesCategorias = extrairNomes(obra.categorias, obra.categoriasNomes);

  preencherTagsSelecionadas(nomesCategorias);
  exibirCapaExistente(obra.nomeArquivoCapa);
}

// ======================================================
// 8. CONTROLE DA SIDEBAR MOBILE
// ======================================================

function abrirSidebarMobile() {
  sidebar?.classList.add("active");
  sidebarOverlay?.classList.add("active");

  document.body.style.overflow = "hidden";
}

function fecharSidebarMobile() {
  sidebar?.classList.remove("active");
  sidebarOverlay?.classList.remove("active");

  document.body.style.overflow = "";
}

// ======================================================
// 9. INTEGRAÇÃO API (Fetch)
// ======================================================

/**
 * Busca os dados da obra via GET na API.
 * Utiliza o ID do elemento selecionado para popular o modal.
 */

async function prepararEdicao(elemento) {
  const id = elemento?.dataset?.id;

  if (!id) {
    console.error("O elemento clicado não possui data-id.");
    alert("Não foi possível identificar a obra selecionada.");
    return;
  }

  try {
    const response = await fetch(`/api/obras/${id}`, {
      method: "GET",
      headers: {
        Accept: "application/json",
      },
    });

    if (!response.ok) {
      throw new Error(`Falha ao buscar obra. Código: ${response.status}`);
    }

    const obra = await response.json();

    resetarFormulario();
    popularFormulario(obra);

    if (modalTitulo) {
      modalTitulo.textContent = "Editar obra";
    }

    definirEstadoBotaoSalvar("Salvar alterações");

    if (btnDeletar) {
      btnDeletar.style.display = "block";
    }

    if (modalBox) {
      modalBox.classList.add("edit-mode");
    }

    if (modal) {
      modal.classList.add("active");
    }
  } catch (erro) {
    console.error("Erro ao carregar a obra:", erro);
    alert("Não foi possível carregar os dados da obra.");
  }
}

// Torna a função acessível para onclick="prepararEdicao(this)"
window.prepararEdicao = prepararEdicao;

/**
 * Envia os dados atualizados via PUT.
 * Utiliza FormData para garantir que campos de texto e arquivos
 * sejam enviados corretamente como multipart/form-data.
 */

async function salvarEdicao(event) {
  const id = obterIdObraAtual();

  sincronizarCategoriasHidden();

  // Sem ID: permite o POST normal para /repositorio/salvar
  if (!id) {
    return;
  }

  // Com ID: edição via API
  event.preventDefault();

  const formData = new FormData(formObra);

  formData.set("categoriasNomes", tagsSelecionadas.join(","));

  definirEstadoBotaoSalvar("Salvando...", true);

  try {
    const response = await fetch(`/api/obras/${id}`, {
      method: "PUT",
      body: formData,
    });

    if (!response.ok) {
      const mensagem = await response.text();

      throw new Error(
        mensagem || `Falha ao atualizar obra. Código: ${response.status}`,
      );
    }

    alert("Obra atualizada com sucesso!");
    window.location.reload();
  } catch (erro) {
    console.error("Erro ao atualizar a obra:", erro);
    alert("Não foi possível atualizar a obra.");

    definirEstadoBotaoSalvar("Salvar alterações");
  }
}

/**
 * Executa a remoção da obra via DELETE.
 */

async function excluirObra() {
  const id = obterIdObraAtual();

  if (!id) {
    alert("Nenhuma obra foi selecionada.");
    return;
  }

  const confirmado = confirm(
    "Esta ação removerá a obra do banco de dados. Deseja continuar?",
  );

  if (!confirmado) return;

  if (btnDeletar) {
    btnDeletar.disabled = true;
    btnDeletar.textContent = "Excluindo...";
  }

  try {
    const response = await fetch(`/api/obras/${id}`, {
      method: "DELETE",
    });

    if (!response.ok) {
      throw new Error(`Falha ao excluir obra. Código: ${response.status}`);
    }

    alert("Obra excluída com sucesso!");
    window.location.reload();
  } catch (erro) {
    console.error("Erro ao excluir a obra:", erro);
    alert("Não foi possível excluir a obra.");

    if (btnDeletar) {
      btnDeletar.disabled = false;
      btnDeletar.textContent = "Excluir";
    }
  }
}

// ======================================================
// 11. FILTRAGEM VISUAL DOS CARDS
// ======================================================

function obterTextoCard(card) {
  const titulo = card.querySelector("h4")?.textContent ?? "";

  const autor = card.querySelector("p")?.textContent ?? "";

  const tags = Array.from(card.querySelectorAll(".book-tag"))
    .map((tag) => tag.textContent)
    .join(" ");

  return {
    titulo: normalizarTexto(titulo),
    autores: normalizarTexto(autor),
    tag: normalizarTexto(tags),
    data: normalizarTexto(card.dataset.ano ?? ""),
    completo: normalizarTexto(card.textContent),
  };
}

// ======================================================
// 4. FILTRAGEM DE UI
// ======================================================

/**
 * Filtra os cards exibidos na tela baseando-se no texto e no critério selecionado,
 * atualizando o contador de exibição em tempo real.
 */

function filtrarCards() {
  const termo = normalizarTexto(campoBusca?.value);

  const cards = document.querySelectorAll(".book-card:not(.add-card)");

  let quantidadeVisivel = 0;
  const totalObras = cards.length;

  cards.forEach((card) => {
    const textos = obterTextoCard(card);

    const textoFiltro = textos[campoFiltroAtual] || textos.completo;

    const visivel = !termo || textoFiltro.includes(termo);

    card.style.display = visivel ? "" : "none";

    if (visivel) {
      quantidadeVisivel++;
    }
  });

  if (contadorObras) {
    contadorObras.textContent = `${totalObras} livros armazenados`;
  }

  if (contadorExibicao) {
    const inicio = quantidadeVisivel > 0 ? 1 : 0;
    const fim = quantidadeVisivel;

    contadorExibicao.innerHTML = `
      Exibindo
      <strong>${inicio}–${fim}</strong>
      de
      <strong>${totalObras}</strong>
      obras
    `;
  }
}
function alternarCampoFiltro() {
  const indiceAtual = camposFiltro.indexOf(campoFiltroAtual);

  const proximoIndice = (indiceAtual + 1) % camposFiltro.length;

  campoFiltroAtual = camposFiltro[proximoIndice];

  if (campoFiltroTexto) {
    campoFiltroTexto.textContent = labelsFiltro[campoFiltroAtual];
  }

  filtrarCards();
}

// ======================================================
// 12. ZOOM DA CAPA
// ======================================================

function abrirZoomCapa() {
  if (!zoomImage?.src) return;

  imageZoomOverlay?.classList.add("active");
}

function fecharZoomCapa() {
  imageZoomOverlay?.classList.remove("active");
}

// ======================================================
// 13. EVENTOS
// ======================================================

// Listeners da Sidebar Mobile
// Sidebar compartilhada: evento controlado por /js/components/sidebar.js
// Sidebar compartilhada: fechamento controlado pelo componente
// Sidebar compartilhada: overlay controlado pelo componente

tagChips.forEach((chip) => {
  chip.addEventListener("click", () => {
    alternarTag(chip);
  });
});

abrirModal?.addEventListener("click", abrirCadastro);

abrirModalCard?.addEventListener("click", abrirCadastro);

fecharModal?.addEventListener("click", fecharPopup);

cancelarModal?.addEventListener("click", fecharPopup);

btnDeletar?.addEventListener("click", excluirObra);

formObra?.addEventListener("submit", salvarEdicao);

inputCapa?.addEventListener("change", () => {
  const arquivo = inputCapa.files?.[0];

  if (arquivo) {
    visualizarNovaCapa(arquivo);
  }
});

zoomCoverBtn?.addEventListener("click", abrirZoomCapa);

imageZoomClose?.addEventListener("click", fecharZoomCapa);

imageZoomOverlay?.addEventListener("click", (event) => {
  if (event.target === imageZoomOverlay) {
    fecharZoomCapa();
  }
});

modal?.addEventListener("click", (event) => {
  if (event.target === modal) {
    fecharPopup();
  }
});

// Listener Global de Teclas
document.addEventListener("keydown", (event) => {
  if (event.key !== "Escape") return;

  if (sidebar?.classList.contains("active")) {
    fecharSidebarMobile();
    return;
  }

  if (imageZoomOverlay?.classList.contains("active")) {
    fecharZoomCapa();
    return;
  }

  if (modal?.classList.contains("active")) {
    fecharPopup();
  }
});

campoBusca?.addEventListener("input", filtrarCards);

botaoCampoFiltro?.addEventListener("click", alternarCampoFiltro);

// ======================================================
// 14. INICIALIZAÇÃO
// ======================================================

function inicializarRepositorio() {
  limparTagsSelecionadas();

  if (btnDeletar) {
    btnDeletar.style.display = "none";
  }

  if (fileName) {
    fileName.textContent = "Nenhum arquivo selecionado";
  }
}

inicializarRepositorio();
