import { notificar } from "../../compartilhado/componentes/toast.js";
import { obterUrlCapa } from "../../compartilhado/utilitarios/recursos.js";
import {
  extrairNomes,
  normalizarCategorias,
  validarArquivoCapa,
} from "../regras/regras-obras.js";

function criarFormularioObra({ aoEditar, aoSolicitarExclusao }) {
  const modal = document.getElementById("modalObra");
  const dialogo = modal?.querySelector(".modal-box");
  const tituloModal = document.getElementById("modalTitulo");
  const botaoAbrir = document.getElementById("abrirModal");
  const botaoAbrirCard = document.getElementById("abrirModalCard");
  const botaoFechar = document.getElementById("fecharModal");
  const botaoCancelar = document.getElementById("cancelarModal");
  const formulario = document.querySelector(".obra-form");
  const botaoSalvar = document.querySelector(".btn-salvar");
  const botaoExcluir = document.getElementById("deletarModal");
  const campos = {
    id: document.getElementById("obra-id"),
    titulo: document.getElementById("obra-titulo"),
    subtitulo: document.getElementById("obra-subtitulo"),
    autores: document.getElementById("obra-autores"),
    isbn: document.getElementById("obra-isbn"),
    edicao: document.getElementById("obra-edicao"),
    volume: document.getElementById("obra-volume"),
    ano: document.getElementById("obra-ano"),
    status: document.getElementById("obra-status"),
    idioma: document.getElementById("idiomaObra"),
    paginas: document.getElementById("quantidadePaginas"),
    descricao: document.getElementById("obra-descricao"),
  };
  const categoriasOcultas = document.getElementById("categoriasHidden");
  const chipsCategorias = Array.from(document.querySelectorAll(".tag-chip"));
  const inputCapa = document.getElementById("inputCapa");
  const nomeArquivo = document.querySelector(".file-name");
  const caixaPrevia = document.getElementById("coverPreviewBox");
  const imagemPrevia = document.getElementById("capaPreview");
  const botaoZoom = document.getElementById("zoomCoverBtn");
  const sobreposicaoZoom = document.getElementById("imageZoomOverlay");
  const botaoFecharZoom = document.getElementById("imageZoomClose");
  const imagemZoom = document.getElementById("zoomImage");
  let categoriasSelecionadas = [];

  const definirValor = (elemento, valor, valorPadrao = "") => {
    if (elemento) elemento.value = valor ?? valorPadrao;
  };

  const obterId = () => campos.id?.value?.trim() || "";

  const sincronizarCategorias = () => {
    if (categoriasOcultas) {
      categoriasOcultas.value = categoriasSelecionadas.join(",");
    }
  };

  const preencherCategorias = (categorias = []) => {
    categoriasSelecionadas = normalizarCategorias(categorias);
    chipsCategorias.forEach((chip) => {
      chip.classList.toggle(
        "active",
        categoriasSelecionadas.includes(chip.dataset.tag),
      );
    });
    sincronizarCategorias();
  };

  const alternarCategoria = (chip) => {
    const categoria = chip.dataset.tag;
    if (!categoria) return;

    categoriasSelecionadas = chip.classList.toggle("active")
      ? normalizarCategorias([...categoriasSelecionadas, categoria])
      : categoriasSelecionadas.filter((item) => item !== categoria);
    sincronizarCategorias();
  };

  const limparPreviaCapa = (mensagem = "Nenhum arquivo selecionado") => {
    if (inputCapa) inputCapa.value = "";
    if (nomeArquivo) nomeArquivo.textContent = mensagem;
    if (imagemPrevia) {
      imagemPrevia.src = "";
      imagemPrevia.style.display = "none";
    }
    if (imagemZoom) imagemZoom.src = "";
    caixaPrevia?.classList.remove("has-image");
  };

  const exibirPreviaCapa = (caminho) => {
    if (!caminho) {
      limparPreviaCapa("Nenhuma capa cadastrada");
      return;
    }
    if (imagemPrevia) {
      imagemPrevia.src = caminho;
      imagemPrevia.style.display = "block";
    }
    if (imagemZoom) imagemZoom.src = caminho;
    caixaPrevia?.classList.add("has-image");
  };

  const exibirCapaExistente = (nome) => {
    if (inputCapa) inputCapa.value = "";
    if (!nome) {
      limparPreviaCapa("Nenhuma capa cadastrada");
      return;
    }

    exibirPreviaCapa(obterUrlCapa(nome));
    if (nomeArquivo) {
      nomeArquivo.textContent =
        "Capa atual — selecione outra imagem apenas para substituí-la";
    }
  };

  const visualizarNovaCapa = (arquivo) => {
    const validacao = validarArquivoCapa(arquivo);
    if (!validacao.valido) {
      if (validacao.mensagem) {
        notificar("warning", validacao.mensagem, { title: validacao.titulo });
      }
      limparPreviaCapa();
      return;
    }

    if (nomeArquivo) nomeArquivo.textContent = arquivo.name;
    const leitor = new FileReader();
    leitor.addEventListener("load", () => exibirPreviaCapa(leitor.result));
    leitor.addEventListener("error", () => {
      notificar("error", "Não foi possível carregar a prévia da imagem.", {
        title: "Erro ao carregar imagem",
      });
      limparPreviaCapa();
    });
    leitor.readAsDataURL(arquivo);
  };

  const fecharZoom = () => sobreposicaoZoom?.classList.remove("active");

  const abrirZoom = () => {
    if (imagemZoom?.getAttribute("src")) {
      sobreposicaoZoom?.classList.add("active");
    }
  };

  const resetar = () => {
    formulario?.reset();
    definirValor(campos.id, "");
    preencherCategorias();
    limparPreviaCapa();
    fecharZoom();
  };

  const definirEstadoEdicao = (editando) => {
    if (tituloModal) {
      tituloModal.textContent = editando ? "Editar obra" : "Adicionar item";
    }
    if (botaoSalvar) {
      botaoSalvar.textContent = editando ? "Salvar alterações" : "Salvar obra";
      botaoSalvar.disabled = false;
    }
    if (botaoExcluir) botaoExcluir.hidden = !editando;
    dialogo?.classList.toggle("edit-mode", editando);
  };

  const abrirCadastro = () => {
    resetar();
    definirEstadoEdicao(false);
    modal?.classList.add("active");
  };

  const abrirEdicao = (obra) => {
    resetar();
    definirValor(campos.id, obra.id);
    definirValor(campos.titulo, obra.titulo);
    definirValor(campos.subtitulo, obra.subtitulo);
    definirValor(campos.isbn, obra.isbn);
    definirValor(campos.edicao, obra.edicao);
    definirValor(campos.volume, obra.volume);
    definirValor(campos.ano, obra.anoPublicacao);
    definirValor(campos.status, obra.status, "DISPONIVEL");
    definirValor(campos.idioma, obra.idioma, "Português");
    definirValor(campos.paginas, obra.quantidadePaginas);
    definirValor(campos.descricao, obra.descricao);
    definirValor(
      campos.autores,
      extrairNomes(obra.autores, obra.autoresNomes).join(", "),
    );
    preencherCategorias(extrairNomes(obra.categorias, obra.categoriasNomes));
    exibirCapaExistente(obra.nomeArquivoCapa);
    definirEstadoEdicao(true);
    modal?.classList.add("active");
  };

  const fechar = () => {
    modal?.classList.remove("active");
    resetar();
    definirEstadoEdicao(false);
  };

  const definirSalvando = (salvando) => {
    if (!botaoSalvar) return;
    botaoSalvar.disabled = salvando;
    botaoSalvar.textContent = salvando ? "Salvando..." : "Salvar alterações";
  };

  const obterSelecao = () => ({
    id: obterId(),
    titulo: campos.titulo?.value?.trim() || "",
  });

  chipsCategorias.forEach((chip) =>
    chip.addEventListener("click", () => alternarCategoria(chip)),
  );
  botaoAbrir?.addEventListener("click", abrirCadastro);
  botaoAbrirCard?.addEventListener("click", abrirCadastro);
  botaoFechar?.addEventListener("click", fechar);
  botaoCancelar?.addEventListener("click", fechar);
  botaoExcluir?.addEventListener("click", () =>
    aoSolicitarExclusao({ ...obterSelecao(), elementoRetorno: botaoExcluir }),
  );
  formulario?.addEventListener("submit", (evento) => {
    sincronizarCategorias();
    const id = obterId();
    if (!id) return;

    evento.preventDefault();
    const dados = new FormData(formulario);
    dados.set("categoriasNomes", categoriasSelecionadas.join(","));
    void aoEditar({ id, dados });
  });
  inputCapa?.addEventListener("change", () => {
    const arquivo = inputCapa.files?.[0];
    if (arquivo) visualizarNovaCapa(arquivo);
  });
  botaoZoom?.addEventListener("click", abrirZoom);
  botaoFecharZoom?.addEventListener("click", fecharZoom);
  sobreposicaoZoom?.addEventListener("click", (evento) => {
    if (evento.target === sobreposicaoZoom) fecharZoom();
  });
  modal?.addEventListener("click", (evento) => {
    if (evento.target === modal) fechar();
  });

  definirEstadoEdicao(false);
  limparPreviaCapa();
  return {
    abrirEdicao,
    definirSalvando,
    estaAberto: () => Boolean(modal?.classList.contains("active")),
    fechar,
    fecharZoom,
    zoomEstaAberto: () => Boolean(sobreposicaoZoom?.classList.contains("active")),
  };
}

export { criarFormularioObra };
