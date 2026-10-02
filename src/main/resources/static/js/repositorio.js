"use strict";

/*
 * Administração do repositório de obras.
 * Centraliza estado do formulário, categorias e capa; o mesmo modal atende
 * criação e edição, enquanto busca, exclusão e visualização ficam sincronizadas.
 */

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
const modalExcluirObra = document.getElementById("modalExcluirObra");
const dialogExcluirObra = modalExcluirObra?.querySelector(".delete-dialog");
const textoModalExcluirObra = document.getElementById("textoModalExcluirObra");
const btnCancelarExclusao = document.getElementById("cancelarExclusaoObra");
const btnConfirmarExclusao = document.getElementById("confirmarExclusaoObra");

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
let exclusaoEmAndamento = false;

const camposFiltro = ["titulo", "autores", "data", "tag"];

const labelsFiltro = {
  titulo: "Título",
  autores: "Autor",
  data: "Data",
  tag: "Tag",
};

const TAMANHO_MAXIMO_CAPA = 5 * 1024 * 1024;

// ======================================================
// 3. FUNÇÕES AUXILIARES
// ======================================================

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
        if (typeof item === "string") {
          return item;
        }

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
  if (!btnSalvar) {
    return;
  }

  btnSalvar.textContent = texto;
  btnSalvar.disabled = desabilitado;
}

function obterIdObraAtual() {
  return campoId?.value?.trim() || "";
}

/*
 * Helper para manter o uso do componente centralizado
 * dentro deste módulo.
 */
function notificar(tipo, mensagem, opcoes = {}) {
  if (window.toast && typeof window.toast[tipo] === "function") {
    window.toast[tipo](mensagem, opcoes);
    return;
  }

  console.warn(`[repositorio] Toast "${tipo}" não disponível:`, mensagem);
}

async function lerMensagemErro(response, mensagemPadrao) {
  try {
    const corpo = (await response.text()).trim();

    if (!corpo) {
      return mensagemPadrao;
    }

    try {
      const dados = JSON.parse(corpo);

      return dados.mensagem || dados.message || mensagemPadrao;
    } catch {
      return corpo;
    }
  } catch {
    return mensagemPadrao;
  }
}

// ======================================================
// 4. CONTROLE DAS TAGS
// ======================================================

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

  if (!tag) {
    return;
  }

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

/*
 * Validação da capa no cliente.
 */
function validarArquivoCapa(arquivo) {
  if (!arquivo) {
    return false;
  }

  if (!arquivo.type.startsWith("image/")) {
    notificar("warning", "Selecione um arquivo de imagem válido.", {
      title: "Arquivo inválido",
    });

    return false;
  }

  if (arquivo.size > TAMANHO_MAXIMO_CAPA) {
    notificar("warning", "A imagem deve ter no máximo 5 MB.", {
      title: "Imagem muito grande",
    });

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
    console.error("Não foi possível carregar a prévia da imagem.");

    notificar("error", "Não foi possível carregar a prévia da imagem.", {
      title: "Erro ao carregar imagem",
    });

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
// 9. INTEGRAÇÃO API
// ======================================================

/*
 * Busca os dados da obra para abrir o formulário
 * no modo de edição.
 */
async function prepararEdicao(elemento) {
  const id = elemento?.dataset?.id;

  if (!id) {
    console.error("O elemento clicado não possui data-id.");

    notificar("warning", "Não foi possível identificar a obra selecionada.", {
      title: "Obra não identificada",
    });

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

    notificar("error", "Não foi possível carregar os dados da obra.", {
      title: "Erro ao carregar obra",
      duration: 6000,
    });
  }
}

/*
 * Necessário porque o HTML chama:
 * onclick="prepararEdicao(this)"
 */
window.prepararEdicao = prepararEdicao;

/*
 * Atualização de obra via PUT.
 *
 * Quando não existe ID, o formulário continua seguindo
 * normalmente para POST /repositorio/salvar.
 */
async function salvarEdicao(event) {
  const id = obterIdObraAtual();

  sincronizarCategoriasHidden();

  /*
   * Sem ID:
   * cadastro de nova obra continua sendo tratado
   * pelo Controller Spring.
   */
  if (!id) {
    return;
  }

  /*
   * Com ID:
   * intercepta o submit e utiliza a API de edição.
   */
  event.preventDefault();

  const formData = new FormData(formObra);

  formData.set("categoriasNomes", tagsSelecionadas.join(","));

  definirEstadoBotaoSalvar("Salvando...", true);

  try {
    const response = await csrfFetch(`/api/obras/${id}`, {
      method: "PUT",
      body: formData,
    });

    if (!response.ok) {
      const mensagem = await lerMensagemErro(
        response,
        `Falha ao atualizar obra. Código: ${response.status}`,
      );

      throw new Error(mensagem);
    }

    fecharPopup();

    notificar("success", "As alterações da obra foram salvas com sucesso.", {
      title: "Obra atualizada",
      duration: 1500,
    });

    /*
     * Pequeno intervalo para permitir que o usuário
     * visualize o toast antes da atualização da página.
     */
    setTimeout(() => {
      window.location.reload();
    }, 1600);
  } catch (erro) {
    console.error("Erro ao atualizar a obra:", erro);

    notificar("error", erro.message || "Não foi possível atualizar a obra.", {
      title: "Erro ao atualizar obra",
      duration: 6000,
    });

    definirEstadoBotaoSalvar("Salvar alterações");
  }
}

function abrirConfirmacaoExclusao() {
  const id = obterIdObraAtual();

  if (!id) {
    notificar("warning", "Nenhuma obra foi selecionada.", {
      title: "Selecione uma obra",
    });

    return;
  }

  const titulo = campoTitulo?.value?.trim();

  if (textoModalExcluirObra) {
    textoModalExcluirObra.textContent = titulo
      ? `Tem certeza de que deseja excluir “${titulo}”?`
      : "Tem certeza de que deseja excluir esta obra?";
  }

  if (btnCancelarExclusao) {
    btnCancelarExclusao.disabled = false;
  }

  if (btnConfirmarExclusao) {
    btnConfirmarExclusao.disabled = false;
    btnConfirmarExclusao.innerHTML = `
      <i class="fa-regular fa-trash-can" aria-hidden="true"></i>
      <span>Excluir obra</span>
    `;
  }

  dialogExcluirObra?.setAttribute("aria-busy", "false");

  modalExcluirObra?.classList.add("active");
  modalExcluirObra?.setAttribute("aria-hidden", "false");

  requestAnimationFrame(() => {
    btnCancelarExclusao?.focus();
  });
}

function fecharConfirmacaoExclusao({ restaurarFoco = true } = {}) {
  if (exclusaoEmAndamento) {
    return;
  }

  modalExcluirObra?.classList.remove("active");
  modalExcluirObra?.setAttribute("aria-hidden", "true");

  if (restaurarFoco && modal?.classList.contains("active")) {
    btnDeletar?.focus();
  }
}

/*
 * Exclusão da obra via DELETE, executada após a confirmação no modal.
 */
async function excluirObra() {
  const id = obterIdObraAtual();

  if (!id || exclusaoEmAndamento) {
    return;
  }

  exclusaoEmAndamento = true;
  dialogExcluirObra?.setAttribute("aria-busy", "true");

  if (btnCancelarExclusao) {
    btnCancelarExclusao.disabled = true;
  }

  if (btnConfirmarExclusao) {
    btnConfirmarExclusao.disabled = true;
    btnConfirmarExclusao.innerHTML = `
      <i class="fa-solid fa-spinner fa-spin" aria-hidden="true"></i>
      <span>Excluindo...</span>
    `;
  }

  try {
    const response = await csrfFetch(`/api/obras/${id}`, {
      method: "DELETE",
    });

    if (!response.ok) {
      const mensagem = await lerMensagemErro(
        response,
        `Falha ao excluir obra. Código: ${response.status}`,
      );

      throw new Error(mensagem);
    }

    exclusaoEmAndamento = false;
    dialogExcluirObra?.setAttribute("aria-busy", "false");
    fecharConfirmacaoExclusao({ restaurarFoco: false });
    fecharPopup();

    notificar("success", "A obra foi excluída com sucesso.", {
      title: "Obra excluída",
      duration: 1500,
    });

    setTimeout(() => {
      window.location.reload();
    }, 1600);
  } catch (erro) {
    console.error("Erro ao excluir a obra:", erro);

    notificar("error", erro.message || "Não foi possível excluir a obra.", {
      title: "Erro ao excluir obra",
      duration: 6000,
    });

    exclusaoEmAndamento = false;
    dialogExcluirObra?.setAttribute("aria-busy", "false");

    if (btnCancelarExclusao) {
      btnCancelarExclusao.disabled = false;
    }

    if (btnConfirmarExclusao) {
      btnConfirmarExclusao.disabled = false;
      btnConfirmarExclusao.innerHTML = `
        <i class="fa-regular fa-trash-can" aria-hidden="true"></i>
        <span>Excluir obra</span>
      `;

      btnConfirmarExclusao.focus();
    }
  }
}

// ======================================================
// 10. FILTRAGEM VISUAL DOS CARDS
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
// 11. ZOOM DA CAPA
// ======================================================

function abrirZoomCapa() {
  if (!zoomImage?.src) {
    return;
  }

  imageZoomOverlay?.classList.add("active");
}

function fecharZoomCapa() {
  imageZoomOverlay?.classList.remove("active");
}

// ======================================================
// 12. EVENTOS
// ======================================================

tagChips.forEach((chip) => {
  chip.addEventListener("click", () => {
    alternarTag(chip);
  });
});

abrirModal?.addEventListener("click", abrirCadastro);

abrirModalCard?.addEventListener("click", abrirCadastro);

fecharModal?.addEventListener("click", fecharPopup);

cancelarModal?.addEventListener("click", fecharPopup);

btnDeletar?.addEventListener("click", abrirConfirmacaoExclusao);

btnCancelarExclusao?.addEventListener("click", fecharConfirmacaoExclusao);

btnConfirmarExclusao?.addEventListener("click", excluirObra);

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

modalExcluirObra?.addEventListener("click", (event) => {
  if (event.target === modalExcluirObra) {
    fecharConfirmacaoExclusao();
  }
});

// Listener Global de Teclas
document.addEventListener("keydown", (event) => {
  if (
    event.key === "Tab" &&
    modalExcluirObra?.classList.contains("active")
  ) {
    const botoesFocaveis = [btnCancelarExclusao, btnConfirmarExclusao].filter(
      (botao) => botao && !botao.disabled,
    );

    if (!botoesFocaveis.length) {
      event.preventDefault();
      return;
    }

    const primeiroBotao = botoesFocaveis[0];
    const ultimoBotao = botoesFocaveis[botoesFocaveis.length - 1];

    if (!botoesFocaveis.includes(document.activeElement)) {
      event.preventDefault();
      primeiroBotao.focus();
    } else if (event.shiftKey && document.activeElement === primeiroBotao) {
      event.preventDefault();
      ultimoBotao.focus();
    } else if (!event.shiftKey && document.activeElement === ultimoBotao) {
      event.preventDefault();
      primeiroBotao.focus();
    }

    return;
  }

  if (event.key !== "Escape") {
    return;
  }

  if (modalExcluirObra?.classList.contains("active")) {
    fecharConfirmacaoExclusao();
    return;
  }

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
// 13. INICIALIZAÇÃO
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
