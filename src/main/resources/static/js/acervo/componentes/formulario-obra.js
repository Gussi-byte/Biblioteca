import { notificar } from "../../compartilhado/componentes/toast.js";
import { obterUrlCapa } from "../../compartilhado/utilitarios/recursos.js";
import {
  abrirSecaoExclusiva,
  calcularRolagemDaSecao,
  extrairNomes,
  normalizarCategorias,
  validarArquivoCapa,
} from "../regras/regras-obras.js";

function criarFormularioObra({
  aoEditar,
  aoSolicitarExclusao,
  aoAbrirCadastro = () => {},
  aoFechar = () => {},
}) {
  const modal = document.getElementById("modalObra");
  const dialogo = modal?.querySelector(".modal-box");
  const tituloModal = document.getElementById("modalTitulo");
  const botaoAbrir = document.getElementById("abrirModal");
  const botaoAbrirCard = document.getElementById("abrirModalCard");
  const botaoFechar = document.getElementById("fecharModal");
  const botaoCancelar = document.getElementById("cancelarModal");
  const formulario = document.querySelector(".obra-form");
  const areaRolavel = formulario?.querySelector(".obra-form__scroll");
  const botaoSalvar = document.getElementById("salvarObra");
  const botaoExcluir = document.getElementById("deletarModal");
  const obraCatalogoId = document.getElementById("obra-bibliografica-id");
  const edicaoCatalogoId = document.getElementById("edicao-catalogo-id");
  const obraExternaId = document.getElementById("open-library-obra-id");
  const edicaoExternaId = document.getElementById("open-library-edicao-id");
  const selecaoCatalogo = document.getElementById("catalogoSelecaoAtual");
  const nomeSelecaoCatalogo = document.getElementById("catalogoObraSelecionada");
  const dadosGeraisDisclosure = document.getElementById("dadosGeraisDisclosure");
  const secoesExpansiveis = Array.from(
    formulario?.querySelectorAll(".form-disclosure") || [],
  );
  const campos = {
    id: document.getElementById("obra-id"),
    titulo: document.getElementById("obra-titulo"),
    subtitulo: document.getElementById("obra-subtitulo"),
    autores: document.getElementById("obra-autores"),
    tipo: document.getElementById("obra-tipo"),
    isbn: document.getElementById("obra-isbn"),
    edicao: document.getElementById("obra-edicao"),
    volume: document.getElementById("obra-volume"),
    ano: document.getElementById("obra-ano"),
    editora: document.getElementById("obra-editora"),
    status: document.getElementById("obra-status"),
    idioma: document.getElementById("idiomaObra"),
    paginas: document.getElementById("quantidadePaginas"),
    cdu: document.getElementById("obra-cdu"),
    tombo: document.getElementById("codigoTombo"),
    condicao: document.getElementById("condicaoExemplar"),
    localizacao: document.getElementById("localizacaoExemplar"),
    observacoes: document.getElementById("observacoesExemplar"),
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
  const camposObraCatalogo = [
    campos.titulo,
    campos.subtitulo,
    campos.autores,
    campos.tipo,
    campos.descricao,
  ];
  const camposEdicaoCatalogo = [
    campos.isbn,
    campos.edicao,
    campos.volume,
    campos.ano,
    campos.editora,
    campos.idioma,
    campos.paginas,
  ];

  const definirValor = (elemento, valor, valorPadrao = "") => {
    if (elemento) elemento.value = valor ?? valorPadrao;
  };

  const obterId = () => campos.id?.value?.trim() || "";

  const abrirSecao = (secaoAtiva) => {
    abrirSecaoExclusiva(secoesExpansiveis, secaoAtiva);
  };

  const rolarAteSecao = (secao) => {
    if (!areaRolavel || !secao || !modal?.classList.contains("active")) return;

    window.requestAnimationFrame(() => {
      window.requestAnimationFrame(() => {
        if (!secao.open || !modal?.classList.contains("active")) return;
        const area = areaRolavel.getBoundingClientRect();
        const limitesSecao = secao.getBoundingClientRect();
        const destino = calcularRolagemDaSecao({
          rolagemAtual: areaRolavel.scrollTop,
          topoVisivel: area.top,
          baseVisivel: area.bottom,
          topoSecao: limitesSecao.top,
          baseSecao: limitesSecao.bottom,
        });

        if (destino === areaRolavel.scrollTop) return;
        const reduzirMovimento = window.matchMedia?.(
          "(prefers-reduced-motion: reduce)",
        ).matches;
        areaRolavel.scrollTo({
          top: destino,
          behavior: reduzirMovimento ? "auto" : "smooth",
        });
      });
    });
  };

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

  const definirCamposDesabilitados = (elementos, desabilitados) => {
    elementos.forEach((elemento) => {
      if (elemento) elemento.disabled = desabilitados;
    });
  };

  const definirObraCatalogoSelecionada = (selecionada) => {
    definirCamposDesabilitados(camposObraCatalogo, selecionada);
    chipsCategorias.forEach((chip) => {
      chip.disabled = selecionada;
    });
  };

  const definirEdicaoCatalogoSelecionada = (selecionada) => {
    definirCamposDesabilitados(camposEdicaoCatalogo, selecionada);
    if (inputCapa) inputCapa.disabled = selecionada;
    inputCapa
      ?.closest(".file-upload")
      ?.classList.toggle("is-disabled", selecionada);
  };

  const preencherObraCatalogo = (obra) => {
    definirValor(obraExternaId, "");
    definirValor(edicaoExternaId, "");
    definirValor(campos.titulo, obra.titulo);
    definirValor(campos.subtitulo, obra.subtitulo);
    definirValor(campos.autores, obra.autores?.join(", "));
    definirValor(campos.tipo, obra.tipo, "LIVRO");
    definirValor(campos.descricao, obra.descricao);
    preencherCategorias(obra.categorias || []);
    limparEdicaoCatalogo();
    definirObraCatalogoSelecionada(true);
  };

  const preencherEdicaoCatalogo = (edicao) => {
    definirValor(campos.isbn, edicao.isbn);
    definirValor(campos.edicao, edicao.numeroEdicao);
    definirValor(campos.volume, edicao.volume);
    definirValor(campos.ano, edicao.anoPublicacao);
    definirValor(campos.editora, edicao.editora);
    definirValor(campos.idioma, edicao.idioma, "Português");
    definirValor(campos.paginas, edicao.quantidadePaginas);
    exibirCapaExistente(edicao.nomeArquivoCapa);
    definirEdicaoCatalogoSelecionada(true);
  };

  function limparEdicaoCatalogo() {
    definirCamposDesabilitados(camposEdicaoCatalogo, false);
    definirValor(campos.isbn, "");
    definirValor(campos.edicao, "");
    definirValor(campos.volume, "");
    definirValor(campos.ano, "");
    definirValor(campos.editora, "");
    definirValor(campos.idioma, "Português");
    definirValor(campos.paginas, "");
    definirEdicaoCatalogoSelecionada(false);
    limparPreviaCapa();
  }

  const limparSelecaoCatalogo = () => {
    definirValor(obraExternaId, "");
    definirValor(edicaoExternaId, "");
    definirCamposDesabilitados(camposObraCatalogo, false);
    definirValor(campos.titulo, "");
    definirValor(campos.subtitulo, "");
    definirValor(campos.autores, "");
    definirValor(campos.tipo, "LIVRO");
    definirValor(campos.descricao, "");
    preencherCategorias();
    limparEdicaoCatalogo();
  };

  const preencherImportacaoExterna = ({ obra, edicao }) => {
    definirObraCatalogoSelecionada(false);
    definirEdicaoCatalogoSelecionada(false);
    definirValor(obraCatalogoId, "");
    definirValor(edicaoCatalogoId, "");
    definirValor(obraExternaId, obra.idExterno);
    definirValor(edicaoExternaId, edicao.idExterno);
    if (nomeSelecaoCatalogo) {
      nomeSelecaoCatalogo.textContent = [obra.titulo, edicao.numeroEdicao]
        .filter(Boolean)
        .join(" — ");
    }
    if (selecaoCatalogo) selecaoCatalogo.hidden = false;
    definirValor(campos.titulo, obra.titulo);
    definirValor(campos.subtitulo, obra.subtitulo);
    definirValor(campos.autores, obra.autores?.join(", "));
    definirValor(campos.tipo, obra.tipo, "LIVRO");
    definirValor(campos.descricao, obra.descricao);
    definirValor(campos.isbn, edicao.isbn);
    definirValor(campos.edicao, edicao.numeroEdicao);
    definirValor(campos.volume, edicao.volume);
    definirValor(campos.ano, edicao.anoPublicacao);
    definirValor(campos.editora, edicao.editora);
    definirValor(campos.idioma, edicao.idioma, "Português");
    definirValor(campos.paginas, edicao.quantidadePaginas);
    preencherCategorias(obra.categoriasSugeridas || []);

    const capaExterna = edicao.urlCapa || obra.urlCapa;
    if (capaExterna) {
      exibirPreviaCapa(capaExterna);
      if (nomeArquivo) {
        nomeArquivo.textContent =
          "Capa da Open Library — será validada e armazenada ao importar";
      }
    } else {
      limparPreviaCapa("Nenhuma capa disponível na Open Library");
    }

    if (tituloModal) tituloModal.textContent = "Revisar importação";
    if (botaoSalvar) botaoSalvar.textContent = "Importar para o acervo";
    abrirSecao(dadosGeraisDisclosure);
    rolarAteSecao(dadosGeraisDisclosure);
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
    abrirSecao(dadosGeraisDisclosure);
    if (areaRolavel) areaRolavel.scrollTop = 0;
    definirObraCatalogoSelecionada(false);
    definirEdicaoCatalogoSelecionada(false);
    definirValor(campos.id, "");
    definirValor(obraExternaId, "");
    definirValor(edicaoExternaId, "");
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
    aoAbrirCadastro();
    modal?.classList.add("active");
  };

  const abrirEdicao = (obra) => {
    resetar();
    definirValor(campos.id, obra.id);
    definirValor(campos.titulo, obra.titulo);
    definirValor(campos.subtitulo, obra.subtitulo);
    definirValor(campos.tipo, obra.tipo, "LIVRO");
    definirValor(campos.isbn, obra.isbn);
    definirValor(campos.edicao, obra.edicao);
    definirValor(campos.volume, obra.volume);
    definirValor(campos.ano, obra.anoPublicacao);
    definirValor(campos.status, obra.status, "DISPONIVEL");
    definirValor(campos.idioma, obra.idioma, "Português");
    definirValor(campos.paginas, obra.quantidadePaginas);
    definirValor(campos.cdu, obra.codigoCdu);
    definirValor(campos.tombo, obra.codigoTombo);
    definirValor(campos.condicao, obra.condicao, "BOM");
    definirValor(campos.localizacao, obra.localizacao);
    definirValor(campos.observacoes, obra.observacoes);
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
    aoFechar();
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
  secoesExpansiveis.forEach((secao) => {
    secao.addEventListener("toggle", () => {
      if (secao.open) {
        abrirSecao(secao);
        rolarAteSecao(secao);
      }
    });
  });
  formulario?.addEventListener(
    "invalid",
    (evento) => {
      const secaoComErro = evento.target.closest(".form-disclosure");
      if (secaoComErro) abrirSecao(secaoComErro);
    },
    true,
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
    if (!id) {
      definirSalvando(true);
      return;
    }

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
  abrirSecao(dadosGeraisDisclosure);
  limparPreviaCapa();
  return {
    abrirEdicao,
    definirSalvando,
    estaAberto: () => Boolean(modal?.classList.contains("active")),
    fechar,
    fecharZoom,
    limparEdicaoCatalogo,
    limparSelecaoCatalogo,
    preencherEdicaoCatalogo,
    preencherImportacaoExterna,
    preencherObraCatalogo,
    zoomEstaAberto: () => Boolean(sobreposicaoZoom?.classList.contains("active")),
  };
}

export { criarFormularioObra };
