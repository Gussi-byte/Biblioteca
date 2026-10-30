import { criarEditorRecorte } from "./editor-recorte.js";
import {
  clonarImagem,
  criarAtribuicoesVazias,
  formatarDestinos,
} from "../regras/regras-identidade-visual.js";

const LIMITE_IMAGENS = 12;
const LIMITE_BYTES = 2 * 1024 * 1024;
const TIPOS_PERMITIDOS = Object.freeze([
  "image/png",
  "image/jpeg",
  "image/webp",
]);

function validarArquivoImagemMarca(arquivo, quantidadeAtual = 0) {
  if (quantidadeAtual >= LIMITE_IMAGENS) {
    return { valido: false, mensagem: "Limite de 12 imagens na galeria" };
  }
  if (!arquivo || !TIPOS_PERMITIDOS.includes(arquivo.type)) {
    return {
      valido: false,
      mensagem: "Use PNG, JPG ou WebP com até 2 MB",
    };
  }
  if (arquivo.size > LIMITE_BYTES) {
    return {
      valido: false,
      mensagem: "Use PNG, JPG ou WebP com até 2 MB",
    };
  }
  return { valido: true, mensagem: "" };
}

function criarGerenciadorImagensMarca({ modal }) {
  const inputUpload = document.getElementById("logoPreferencias");
  const statusUpload = document.getElementById("statusLogoPreferencias");
  const galeria = document.getElementById("galeriaImagensMarca");
  const contador = document.getElementById("contadorImagensMarca");
  const imagemSelecionada = document.getElementById("imagemSelecionadaMarca");
  const tituloEditor = document.getElementById("tituloEditorImagem");
  const metadados = document.getElementById("metadadosImagemMarca");
  const campoNome = document.getElementById("nomeImagemMarca");
  const campoAlt = document.getElementById("altImagemMarca");
  const campoEfeito = document.getElementById("efeitoImagemMarca");
  const botaoEditarRecorte = document.getElementById("editarRecorteMarca");
  const botaoRemover = document.getElementById("removerImagemMarca");
  const alternadoresDestino = Array.from(
    modal.querySelectorAll("[data-slot-toggle]"),
  );
  const seletoresTamanho = Array.from(
    modal.querySelectorAll("[data-slot-size]"),
  );

  let imagens = Array.from(
    galeria?.querySelectorAll("[data-brand-asset]") || [],
  ).map((cartao) => {
    const atribuicoes = criarAtribuicoesVazias();
    const destinosAtivos = (cartao.dataset.slots || "")
      .split(",")
      .filter(Boolean);
    destinosAtivos.forEach((destino) => {
      if (!atribuicoes[destino]) return;
      atribuicoes[destino].enabled = true;
      atribuicoes[destino].size =
        cartao.dataset[`${destino}Size`] || "standard";
    });

    const origem = cartao.querySelector("img")?.src || "";
    return {
      id: cartao.dataset.brandAsset,
      name: cartao.dataset.name || "Imagem da marca",
      src: origem,
      alt: cartao.dataset.alt || "",
      effect: cartao.dataset.effect || "none",
      cropShape: cartao.dataset.cropShape || "free",
      originalSrc: origem,
      metadata: cartao.dataset.metadata || "Imagem da identidade visual",
      baseMetadata: cartao.dataset.metadata || "Imagem da identidade visual",
      defaultResource: cartao.dataset.defaultResource || null,
      removable: cartao.dataset.removable === "true",
      assignments: atribuicoes,
    };
  });
  let idSelecionado =
    galeria?.querySelector(".is-selected")?.dataset.brandAsset || imagens[0]?.id;
  let imagensPersistidas = imagens.map(clonarImagem);
  let idSelecionadoPersistido = idSelecionado;

  const definirStatus = (mensagem, erro = false) => {
    if (!statusUpload) return;
    statusUpload.textContent = mensagem;
    statusUpload.classList.toggle("has-error", erro);
  };

  const obterSelecionada = () =>
    imagens.find((imagem) => imagem.id === idSelecionado) || null;

  const liberarUrlsPendentes = () => {
    const urls = new Set();
    imagens.forEach((imagem) => {
      if (imagem.originalObjectUrl) urls.add(imagem.originalObjectUrl);
      if (imagem.croppedObjectUrl) urls.add(imagem.croppedObjectUrl);
    });
    urls.forEach((url) => URL.revokeObjectURL(url));
  };

  const criarCartao = (imagemMarca) => {
    const cartao = document.createElement("button");
    cartao.type = "button";
    cartao.className = "branding-asset";
    cartao.classList.toggle("is-selected", imagemMarca.id === idSelecionado);
    cartao.dataset.brandAsset = imagemMarca.id;

    const miniatura = document.createElement("span");
    miniatura.className = "branding-asset__thumbnail";
    miniatura.dataset.shape = imagemMarca.cropShape || "free";
    const imagem = document.createElement("img");
    imagem.src = imagemMarca.src;
    imagem.alt = "";
    imagem.dataset.effect = imagemMarca.effect;
    miniatura.append(imagem);

    const informacoes = document.createElement("span");
    informacoes.className = "branding-asset__info";
    const nome = document.createElement("strong");
    nome.textContent = imagemMarca.name;
    const destinos = document.createElement("small");
    destinos.textContent = formatarDestinos(imagemMarca);
    informacoes.append(nome, destinos);

    const confirmacao = document.createElement("i");
    confirmacao.className = "fa-solid fa-check";
    confirmacao.setAttribute("aria-hidden", "true");
    cartao.append(miniatura, informacoes, confirmacao);
    cartao.addEventListener("click", () => {
      idSelecionado = imagemMarca.id;
      renderizarGaleria();
      renderizarEditor();
    });
    return cartao;
  };

  const renderizarGaleria = () => {
    if (!galeria) return;
    galeria.replaceChildren(...imagens.map(criarCartao));
    if (contador) {
      contador.textContent = `${imagens.length} ${
        imagens.length === 1 ? "imagem" : "imagens"
      }`;
    }
  };

  const renderizarEditor = () => {
    const imagem = obterSelecionada();
    if (!imagem) return;

    if (imagemSelecionada) {
      imagemSelecionada.src = imagem.src;
      imagemSelecionada.alt = imagem.alt;
      imagemSelecionada.dataset.effect = imagem.effect;
      imagemSelecionada.closest(
        ".branding-asset-editor__thumbnail",
      ).dataset.shape = imagem.cropShape || "free";
    }
    if (tituloEditor) tituloEditor.textContent = imagem.name;
    if (metadados) metadados.textContent = imagem.metadata;
    if (campoNome) campoNome.value = imagem.name;
    if (campoAlt) campoAlt.value = imagem.alt;
    if (campoEfeito) campoEfeito.value = imagem.effect;
    if (botaoEditarRecorte) botaoEditarRecorte.disabled = !imagem.originalSrc;
    if (botaoRemover) {
      botaoRemover.disabled = !imagem.removable;
      botaoRemover.title = imagem.removable
        ? "Remover imagem da galeria"
        : "Imagens padrão não podem ser removidas";
    }

    alternadoresDestino.forEach((alternador) => {
      const atribuicao = imagem.assignments[alternador.dataset.slotToggle];
      alternador.checked = Boolean(atribuicao?.enabled);
      alternador.closest(".branding-slot")?.classList.toggle(
        "is-enabled",
        Boolean(atribuicao?.enabled),
      );
    });
    seletoresTamanho.forEach((seletor) => {
      const atribuicao = imagem.assignments[seletor.dataset.slotSize];
      seletor.value = atribuicao?.size || "standard";
      seletor.disabled = !atribuicao?.enabled;
    });
  };

  const editorRecorte = criarEditorRecorte({
    modalPai: modal,
    aoIndisponivel: (mensagem) => definirStatus(mensagem, true),
    aoConcluir: ({ contexto, urlRecortada, formato, largura, altura }) => {
      let imagem = contexto.asset;

      if (imagem) {
        if (imagem.croppedObjectUrl) {
          URL.revokeObjectURL(imagem.croppedObjectUrl);
        }
        imagem.src = urlRecortada;
        imagem.croppedObjectUrl = urlRecortada;
        imagem.defaultResource = null;
        imagem.cropShape = formato;
        imagem.metadata = `${largura} × ${altura} px · ${contexto.baseMetadata}`;
      } else {
        imagem = {
          id: window.crypto?.randomUUID?.() || `upload-${Date.now()}`,
          name: contexto.name,
          src: urlRecortada,
          originalSrc: contexto.source,
          alt: "",
          effect: "none",
          cropShape: formato,
          metadata: `${largura} × ${altura} px · ${contexto.baseMetadata}`,
          baseMetadata: contexto.baseMetadata,
          removable: true,
          defaultResource: null,
          originalObjectUrl: contexto.originalObjectUrl,
          croppedObjectUrl: urlRecortada,
          assignments: criarAtribuicoesVazias(),
        };
        imagens.push(imagem);
      }

      idSelecionado = imagem.id;
      renderizarGaleria();
      renderizarEditor();
      definirStatus("Recorte pronto para ser salvo");
    },
  });

  const restaurar = () => {
    liberarUrlsPendentes();
    imagens = imagensPersistidas.map(clonarImagem);
    idSelecionado = imagens.some(
      (imagem) => imagem.id === idSelecionadoPersistido,
    )
      ? idSelecionadoPersistido
      : imagens[0]?.id;
    renderizarGaleria();
    renderizarEditor();
  };

  const confirmarPersistencia = (imagensSalvas = []) => {
    imagensSalvas.forEach((imagemSalva) => {
      const imagem = imagens.find((candidata) => candidata.id === imagemSalva.id);
      if (!imagem) return;
      if (imagem.originalObjectUrl) URL.revokeObjectURL(imagem.originalObjectUrl);
      if (imagem.croppedObjectUrl) URL.revokeObjectURL(imagem.croppedObjectUrl);
      imagem.src = imagemSalva.url;
      imagem.originalSrc = imagemSalva.url;
      imagem.alt = imagemSalva.textoAlternativo || "";
      imagem.effect = imagemSalva.efeito;
      imagem.cropShape = imagemSalva.formatoRecorte;
      imagem.metadata = imagemSalva.metadados || "Imagem da identidade visual";
      imagem.baseMetadata = imagem.metadata;
      imagem.defaultResource = imagemSalva.recursoPadrao || null;
      imagem.removable = imagemSalva.removivel;
      imagem.originalObjectUrl = null;
      imagem.croppedObjectUrl = null;
    });

    imagensPersistidas = imagens.map(clonarImagem);
    idSelecionadoPersistido = idSelecionado;
    renderizarGaleria();
    renderizarEditor();
  };

  inputUpload?.addEventListener("change", () => {
    const arquivo = inputUpload.files?.[0];
    inputUpload.value = "";
    if (!arquivo) return;

    const validacao = validarArquivoImagemMarca(arquivo, imagens.length);
    if (!validacao.valido) {
      definirStatus(validacao.mensagem, true);
      return;
    }

    const origem = URL.createObjectURL(arquivo);
    const sonda = new Image();
    sonda.addEventListener("load", () => {
      const tamanho = Math.max(1, Math.round(arquivo.size / 1024));
      const tipo = arquivo.type.replace("image/", "").toUpperCase();
      definirStatus("Imagem carregada — ajuste o recorte para continuar");
      editorRecorte.abrir({
        isNew: true,
        asset: null,
        name: arquivo.name.replace(/\.[^.]+$/, ""),
        source: origem,
        originalObjectUrl: origem,
        sourceWidth: sonda.naturalWidth,
        sourceHeight: sonda.naturalHeight,
        baseMetadata: `${sonda.naturalWidth} × ${sonda.naturalHeight} px · ${tamanho} KB · ${tipo}`,
      });
    });
    sonda.addEventListener("error", () => {
      URL.revokeObjectURL(origem);
      definirStatus("Não foi possível ler a imagem", true);
    });
    sonda.src = origem;
  });

  campoNome?.addEventListener("input", () => {
    const imagem = obterSelecionada();
    if (!imagem) return;
    imagem.name = campoNome.value.trim() || "Imagem sem nome";
    if (tituloEditor) tituloEditor.textContent = imagem.name;
    renderizarGaleria();
  });

  campoAlt?.addEventListener("input", () => {
    const imagem = obterSelecionada();
    if (!imagem) return;
    imagem.alt = campoAlt.value;
    if (imagemSelecionada) imagemSelecionada.alt = imagem.alt;
  });

  campoEfeito?.addEventListener("change", () => {
    const imagem = obterSelecionada();
    if (!imagem) return;
    imagem.effect = campoEfeito.value;
    renderizarGaleria();
    renderizarEditor();
  });

  botaoEditarRecorte?.addEventListener("click", () => {
    const imagem = obterSelecionada();
    if (!imagem?.originalSrc) return;

    const sonda = new Image();
    sonda.addEventListener("load", () => {
      editorRecorte.abrir({
        isNew: false,
        asset: imagem,
        name: imagem.name,
        source: imagem.originalSrc,
        sourceWidth: sonda.naturalWidth,
        sourceHeight: sonda.naturalHeight,
        baseMetadata: imagem.baseMetadata || imagem.metadata,
      });
    });
    sonda.addEventListener("error", () => {
      definirStatus("Não foi possível abrir a imagem original", true);
    });
    sonda.src = imagem.originalSrc;
  });

  botaoRemover?.addEventListener("click", () => {
    const indice = imagens.findIndex((imagem) => imagem.id === idSelecionado);
    const imagem = imagens[indice];
    if (!imagem?.removable) return;
    if (imagem.originalObjectUrl) URL.revokeObjectURL(imagem.originalObjectUrl);
    if (imagem.croppedObjectUrl) URL.revokeObjectURL(imagem.croppedObjectUrl);
    imagens.splice(indice, 1);
    idSelecionado = imagens[Math.max(0, indice - 1)]?.id;
    renderizarGaleria();
    renderizarEditor();
  });

  alternadoresDestino.forEach((alternador) => {
    alternador.addEventListener("change", () => {
      const imagem = obterSelecionada();
      const destino = alternador.dataset.slotToggle;
      if (!imagem?.assignments[destino]) return;

      if (alternador.checked) {
        imagens.forEach((candidata) => {
          candidata.assignments[destino].enabled = candidata.id === imagem.id;
        });
      } else {
        imagem.assignments[destino].enabled = false;
      }
      renderizarGaleria();
      renderizarEditor();
    });
  });

  seletoresTamanho.forEach((seletor) => {
    seletor.addEventListener("change", () => {
      const imagem = obterSelecionada();
      const destino = seletor.dataset.slotSize;
      if (imagem?.assignments[destino]) {
        imagem.assignments[destino].size = seletor.value;
      }
    });
  });

  renderizarGaleria();
  renderizarEditor();

  return Object.freeze({
    confirmarPersistencia,
    imagens: () => imagens,
    liberarUrlsPendentes,
    restaurar,
  });
}

export { criarGerenciadorImagensMarca, validarArquivoImagemMarca };
