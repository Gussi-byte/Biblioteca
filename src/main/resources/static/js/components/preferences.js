import { salvarIdentidadeVisual } from "../funcionalidades/preferencias/api-identidade-visual.js";
import { criarEditorRecorte } from "../funcionalidades/preferencias/editor-recorte.js";
import {
  PALETAS,
  clonarImagem,
  criarAtribuicoesVazias,
  formatarDestinos,
  normalizarTema,
} from "../funcionalidades/preferencias/regras-identidade-visual.js";

(() => {
  /*
   * Editor de preferências visuais disponível ao administrador.
   * Mantém uma prévia local e persiste tema e identidade visual juntos.
   * As demais seções continuam como protótipo nesta etapa.
   */
  const modal = document.getElementById("modalPreferencias");
  const openButton = document.getElementById("abrirPreferencias");

  // O componente não é renderizado para bibliotecários ou leitores.
  if (!modal || !openButton) return;

  const dialog = modal.querySelector(".preferences-modal");
  const closeButtons = [
    document.getElementById("fecharPreferencias"),
    document.getElementById("cancelarPreferencias"),
  ].filter(Boolean);
  const tabs = Array.from(modal.querySelectorAll("[data-preferences-tab]"));
  const panels = Array.from(modal.querySelectorAll("[data-preferences-panel]"));
  const uploadInput = document.getElementById("logoPreferencias");
  const uploadStatus = document.getElementById("statusLogoPreferencias");
  const gallery = document.getElementById("galeriaImagensMarca");
  const imageCount = document.getElementById("contadorImagensMarca");
  const selectedImage = document.getElementById("imagemSelecionadaMarca");
  const editorTitle = document.getElementById("tituloEditorImagem");
  const imageMetadata = document.getElementById("metadadosImagemMarca");
  const imageName = document.getElementById("nomeImagemMarca");
  const imageAlt = document.getElementById("altImagemMarca");
  const imageEffect = document.getElementById("efeitoImagemMarca");
  const editCropButton = document.getElementById("editarRecorteMarca");
  const removeImageButton = document.getElementById("removerImagemMarca");
  const slotToggles = Array.from(modal.querySelectorAll("[data-slot-toggle]"));
  const slotSizes = Array.from(modal.querySelectorAll("[data-slot-size]"));
  const fontScale = document.getElementById("escalaFontePreferencias");
  const fontScaleValue = document.getElementById("valorEscalaFonte");
  const borderRadius = document.getElementById("arredondamentoPreferencias");
  const borderRadiusValue = document.getElementById("valorArredondamento");
  const validateButton = document.getElementById("validarPreferencias");
  const footerStatus = document.getElementById("statusPreferencias");
  const defaultValidateLabel = validateButton?.innerHTML || "";
  const defaultFooterStatus = footerStatus?.textContent.trim() || "";
  let validateFeedbackTimeout = null;
  let previousFocus = null;
  let themeAtOpen = "verde";

  const colorControls = {
    primary: document.getElementById("corPrincipal"),
    accent: document.getElementById("corDestaque"),
    background: document.getElementById("corFundo"),
    text: document.getElementById("corTexto"),
    sidebar: document.getElementById("corSidebarAdmin"),
  };
  const themeRadios = Array.from(
    modal.querySelectorAll("input[name='temaBiblioteca']"),
  );
  const themeCards = Array.from(modal.querySelectorAll("[data-theme-card]"));

  const currentTheme = () =>
    normalizarTema(document.documentElement.dataset.theme);

  let assets = Array.from(gallery?.querySelectorAll("[data-brand-asset]") || []).map(
    (card) => {
      const assignments = criarAtribuicoesVazias();
      const activeSlots = (card.dataset.slots || "").split(",").filter(Boolean);
      activeSlots.forEach((slot) => {
        if (!assignments[slot]) return;
        assignments[slot].enabled = true;
        assignments[slot].size =
          card.dataset[`${slot}Size`] || "standard";
      });

      const source = card.querySelector("img")?.src || "";

      return {
        id: card.dataset.brandAsset,
        name: card.dataset.name || "Imagem da marca",
        src: source,
        alt: card.dataset.alt || "",
        effect: card.dataset.effect || "none",
        cropShape: card.dataset.cropShape || "free",
        originalSrc: source,
        metadata: card.dataset.metadata || "Imagem da identidade visual",
        baseMetadata: card.dataset.metadata || "Imagem da identidade visual",
        defaultResource: card.dataset.defaultResource || null,
        removable: card.dataset.removable === "true",
        assignments,
      };
    },
  );
  let selectedAssetId =
    gallery?.querySelector(".is-selected")?.dataset.brandAsset || assets[0]?.id;
  let persistedAssets = assets.map(clonarImagem);
  let persistedSelectedAssetId = selectedAssetId;

  const focusableSelector = [
    "button:not([disabled])",
    "input:not([disabled])",
    "textarea:not([disabled])",
    "select:not([disabled])",
    "[href]",
    "[tabindex]:not([tabindex='-1'])",
  ].join(",");

  const getSelectedAsset = () =>
    assets.find((asset) => asset.id === selectedAssetId) || null;

  const selectTab = (selectedTab, moveFocus = false) => {
    // Atualiza seleção visual, ARIA, painel ativo e foco como uma única operação.
    const selectedName = selectedTab.dataset.preferencesTab;

    tabs.forEach((tab) => {
      const isSelected = tab === selectedTab;
      tab.classList.toggle("is-active", isSelected);
      tab.setAttribute("aria-selected", String(isSelected));
      tab.setAttribute("tabindex", isSelected ? "0" : "-1");
    });

    panels.forEach((panel) => {
      const isSelected = panel.dataset.preferencesPanel === selectedName;
      panel.classList.toggle("is-active", isSelected);
      panel.hidden = !isSelected;
    });

    if (moveFocus) selectedTab.focus();
  };

  const syncThemeControls = (theme) => {
    const normalizedTheme = normalizarTema(theme);
    const palette = PALETAS[normalizedTheme];

    themeRadios.forEach((radio) => {
      radio.checked = radio.value === normalizedTheme;
    });
    themeCards.forEach((card) => {
      card.classList.toggle(
        "is-selected",
        card.dataset.themeCard === normalizedTheme,
      );
    });
    Object.entries(palette).forEach(([name, value]) => {
      const input = colorControls[name];
      if (!input) return;
      input.value = value;
      updateColorOutput(input);
    });
  };

  const applyTheme = (theme) => {
    const normalizedTheme = normalizarTema(theme);
    document.documentElement.dataset.theme = normalizedTheme;
    syncThemeControls(normalizedTheme);
  };

  const open = () => {
    // Preserva o foco anterior para restaurar a navegação ao fechar o diálogo.
    previousFocus = document.activeElement;
    themeAtOpen = currentTheme();
    syncThemeControls(themeAtOpen);
    if (footerStatus) {
      footerStatus.textContent = defaultFooterStatus;
      footerStatus.classList.remove("has-error");
    }
    modal.classList.add("is-open");
    modal.setAttribute("aria-hidden", "false");
    document.body.classList.add("preferences-modal-open");
    window.requestAnimationFrame(() => dialog?.focus());
  };

  const releasePendingObjectUrls = () => {
    const urls = new Set();
    assets.forEach((asset) => {
      if (asset.originalObjectUrl) urls.add(asset.originalObjectUrl);
      if (asset.croppedObjectUrl) urls.add(asset.croppedObjectUrl);
    });
    urls.forEach((url) => URL.revokeObjectURL(url));
  };

  const restorePersistedAssets = () => {
    releasePendingObjectUrls();
    assets = persistedAssets.map(clonarImagem);
    selectedAssetId = assets.some(
      (asset) => asset.id === persistedSelectedAssetId,
    )
      ? persistedSelectedAssetId
      : assets[0]?.id;
    renderGallery();
    renderEditor();
  };

  const close = ({ restoreTheme = true, restoreAssets = true } = {}) => {
    if (restoreTheme) applyTheme(themeAtOpen);
    if (restoreAssets) restorePersistedAssets();
    modal.classList.remove("is-open");
    modal.setAttribute("aria-hidden", "true");
    document.body.classList.remove("preferences-modal-open");
    previousFocus?.focus();
  };

  const createAssetCard = (asset) => {
    const card = document.createElement("button");
    card.type = "button";
    card.className = "branding-asset";
    card.classList.toggle("is-selected", asset.id === selectedAssetId);
    card.dataset.brandAsset = asset.id;

    const thumbnail = document.createElement("span");
    thumbnail.className = "branding-asset__thumbnail";
    thumbnail.dataset.shape = asset.cropShape || "free";
    const image = document.createElement("img");
    image.src = asset.src;
    image.alt = "";
    image.dataset.effect = asset.effect;
    thumbnail.append(image);

    const info = document.createElement("span");
    info.className = "branding-asset__info";
    const name = document.createElement("strong");
    name.textContent = asset.name;
    const destinations = document.createElement("small");
    destinations.textContent = formatarDestinos(asset);
    info.append(name, destinations);

    const check = document.createElement("i");
    check.className = "fa-solid fa-check";
    check.setAttribute("aria-hidden", "true");
    card.append(thumbnail, info, check);
    card.addEventListener("click", () => {
      selectedAssetId = asset.id;
      renderGallery();
      renderEditor();
    });
    return card;
  };

  const renderGallery = () => {
    // A galeria sempre deriva da coleção em memória e da seleção atual.
    if (!gallery) return;
    gallery.replaceChildren(...assets.map(createAssetCard));
    if (imageCount) {
      imageCount.textContent = `${assets.length} ${assets.length === 1 ? "imagem" : "imagens"}`;
    }
  };

  const renderEditor = () => {
    // O painel reflete metadados e destinos do ativo selecionado sem persistir.
    const asset = getSelectedAsset();
    if (!asset) return;

    if (selectedImage) {
      selectedImage.src = asset.src;
      selectedImage.alt = asset.alt;
      selectedImage.dataset.effect = asset.effect;
      selectedImage.closest(".branding-asset-editor__thumbnail").dataset.shape =
        asset.cropShape || "free";
    }
    if (editorTitle) editorTitle.textContent = asset.name;
    if (imageMetadata) imageMetadata.textContent = asset.metadata;
    if (imageName) imageName.value = asset.name;
    if (imageAlt) imageAlt.value = asset.alt;
    if (imageEffect) imageEffect.value = asset.effect;
    if (editCropButton) editCropButton.disabled = !asset.originalSrc;
    if (removeImageButton) {
      removeImageButton.disabled = !asset.removable;
      removeImageButton.title = asset.removable
        ? "Remover imagem da galeria"
        : "Imagens padrão não podem ser removidas";
    }

    slotToggles.forEach((toggle) => {
      const assignment = asset.assignments[toggle.dataset.slotToggle];
      toggle.checked = Boolean(assignment?.enabled);
      toggle.closest(".branding-slot")?.classList.toggle(
        "is-enabled",
        Boolean(assignment?.enabled),
      );
    });
    slotSizes.forEach((select) => {
      const assignment = asset.assignments[select.dataset.slotSize];
      select.value = assignment?.size || "standard";
      select.disabled = !assignment?.enabled;
    });
  };

  const editorRecorte = criarEditorRecorte({
    modalPai: modal,
    aoIndisponivel: (mensagem) => {
      if (!uploadStatus) return;
      uploadStatus.textContent = mensagem;
      uploadStatus.classList.add("has-error");
    },
    aoConcluir: ({
      contexto,
      urlRecortada,
      formato,
      largura,
      altura,
    }) => {
      let asset = contexto.asset;

      if (asset) {
        if (asset.croppedObjectUrl) URL.revokeObjectURL(asset.croppedObjectUrl);
        asset.src = urlRecortada;
        asset.croppedObjectUrl = urlRecortada;
        asset.defaultResource = null;
        asset.cropShape = formato;
        asset.metadata = `${largura} × ${altura} px · ${contexto.baseMetadata}`;
      } else {
        asset = {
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
        assets.push(asset);
      }

      selectedAssetId = asset.id;
      renderGallery();
      renderEditor();
      if (uploadStatus) {
        uploadStatus.textContent = "Recorte pronto para ser salvo";
        uploadStatus.classList.remove("has-error");
      }
    },
  });

  const updateColorOutput = (input) => {
    const output = input?.parentElement?.querySelector("output");
    if (output && input) output.textContent = input.value.toUpperCase();
  };

  const updateRangeOutputs = () => {
    if (fontScaleValue) fontScaleValue.textContent = `${fontScale?.value || 100}%`;
    if (borderRadiusValue) {
      borderRadiusValue.textContent = `${borderRadius?.value || 14} px`;
    }
  };

  openButton.addEventListener("click", open);
  closeButtons.forEach((button) =>
    button.addEventListener("click", () => close()),
  );
  modal.addEventListener("click", (event) => {
    if (event.target === modal) close();
  });

  tabs.forEach((tab, index) => {
    tab.addEventListener("click", () => selectTab(tab));
    tab.addEventListener("keydown", (event) => {
      const navigationKeys = [
        "ArrowLeft",
        "ArrowRight",
        "ArrowUp",
        "ArrowDown",
        "Home",
        "End",
      ];
      if (!navigationKeys.includes(event.key)) return;

      event.preventDefault();
      let nextIndex = index;
      if (["ArrowRight", "ArrowDown"].includes(event.key)) {
        nextIndex = (index + 1) % tabs.length;
      }
      if (["ArrowLeft", "ArrowUp"].includes(event.key)) {
        nextIndex = (index - 1 + tabs.length) % tabs.length;
      }
      if (event.key === "Home") nextIndex = 0;
      if (event.key === "End") nextIndex = tabs.length - 1;
      selectTab(tabs[nextIndex], true);
    });
  });

  modal.addEventListener("keydown", (event) => {
    if (event.key === "Escape") {
      event.preventDefault();
      close();
      return;
    }
    if (event.key !== "Tab") return;

    const focusable = Array.from(modal.querySelectorAll(focusableSelector)).filter(
      (element) => !element.closest("[hidden]") && element.offsetParent !== null,
    );
    if (!focusable.length) return;
    const first = focusable[0];
    const last = focusable[focusable.length - 1];
    if (event.shiftKey && document.activeElement === first) {
      event.preventDefault();
      last.focus();
    } else if (!event.shiftKey && document.activeElement === last) {
      event.preventDefault();
      first.focus();
    }
  });

  uploadInput?.addEventListener("change", () => {
    const availableSpaces = Math.max(0, 12 - assets.length);
    const file = uploadInput.files?.[0];
    const allowedTypes = ["image/png", "image/jpeg", "image/webp"];
    uploadInput.value = "";

    if (!file) return;
    if (availableSpaces === 0) {
      uploadStatus.textContent = "Limite de 12 imagens na galeria";
      uploadStatus.classList.add("has-error");
      return;
    }
    if (!allowedTypes.includes(file.type) || file.size > 2 * 1024 * 1024) {
      uploadStatus.textContent =
        "Use PNG, JPG ou WebP com até 2 MB";
      uploadStatus.classList.add("has-error");
      return;
    }

    const source = URL.createObjectURL(file);
    const probe = new Image();
    probe.addEventListener("load", () => {
      const fileMetadata = `${Math.max(1, Math.round(file.size / 1024))} KB · ${file.type.replace("image/", "").toUpperCase()}`;
      uploadStatus.textContent = "Imagem carregada — ajuste o recorte para continuar";
      uploadStatus.classList.remove("has-error");
      editorRecorte.abrir({
        isNew: true,
        asset: null,
        name: file.name.replace(/\.[^.]+$/, ""),
        source,
        originalObjectUrl: source,
        sourceWidth: probe.naturalWidth,
        sourceHeight: probe.naturalHeight,
        baseMetadata: `${probe.naturalWidth} × ${probe.naturalHeight} px · ${fileMetadata}`,
      });
    });
    probe.addEventListener("error", () => {
      URL.revokeObjectURL(source);
      uploadStatus.textContent = "Não foi possível ler a imagem";
      uploadStatus.classList.add("has-error");
    });
    probe.src = source;
  });

  imageName?.addEventListener("input", () => {
    const asset = getSelectedAsset();
    if (!asset) return;
    asset.name = imageName.value.trim() || "Imagem sem nome";
    if (editorTitle) editorTitle.textContent = asset.name;
    renderGallery();
  });

  imageAlt?.addEventListener("input", () => {
    const asset = getSelectedAsset();
    if (!asset) return;
    asset.alt = imageAlt.value;
    if (selectedImage) selectedImage.alt = asset.alt;
  });

  imageEffect?.addEventListener("change", () => {
    const asset = getSelectedAsset();
    if (!asset) return;
    asset.effect = imageEffect.value;
    renderGallery();
    renderEditor();
  });

  editCropButton?.addEventListener("click", () => {
    const asset = getSelectedAsset();
    if (!asset?.originalSrc) return;

    const probe = new Image();
    probe.addEventListener("load", () => {
      editorRecorte.abrir({
        isNew: false,
        asset,
        name: asset.name,
        source: asset.originalSrc,
        sourceWidth: probe.naturalWidth,
        sourceHeight: probe.naturalHeight,
        baseMetadata: asset.baseMetadata || asset.metadata,
      });
    });
    probe.addEventListener("error", () => {
      if (uploadStatus) {
        uploadStatus.textContent = "Não foi possível abrir a imagem original";
        uploadStatus.classList.add("has-error");
      }
    });
    probe.src = asset.originalSrc;
  });

  removeImageButton?.addEventListener("click", () => {
    const index = assets.findIndex((asset) => asset.id === selectedAssetId);
    const asset = assets[index];
    if (!asset?.removable) return;
    if (asset.originalObjectUrl) URL.revokeObjectURL(asset.originalObjectUrl);
    if (asset.croppedObjectUrl) URL.revokeObjectURL(asset.croppedObjectUrl);
    assets.splice(index, 1);
    selectedAssetId = assets[Math.max(0, index - 1)]?.id;
    renderGallery();
    renderEditor();
  });

  slotToggles.forEach((toggle) => {
    toggle.addEventListener("change", () => {
      const asset = getSelectedAsset();
      const slot = toggle.dataset.slotToggle;
      if (!asset?.assignments[slot]) return;

      if (toggle.checked) {
        // Cada área aceita apenas uma imagem ativa.
        assets.forEach((candidate) => {
          candidate.assignments[slot].enabled = candidate.id === asset.id;
        });
      } else {
        asset.assignments[slot].enabled = false;
      }
      renderGallery();
      renderEditor();
    });
  });

  slotSizes.forEach((select) => {
    select.addEventListener("change", () => {
      const asset = getSelectedAsset();
      const slot = select.dataset.slotSize;
      if (asset?.assignments[slot]) asset.assignments[slot].size = select.value;
    });
  });

  themeRadios.forEach((radio) => {
    radio.addEventListener("change", () => {
      applyTheme(radio.value);
      if (footerStatus) {
        footerStatus.textContent =
          "Prévia ativa — salve para aplicar o tema";
        footerStatus.classList.remove("has-error");
      }
    });
  });

  Object.values(colorControls).forEach((input) => {
    input?.addEventListener("input", () => {
      updateColorOutput(input);
      themeRadios.forEach((radio) => {
        radio.checked = false;
      });
      themeCards.forEach((card) => {
        card.classList.remove("is-selected");
      });
    });
  });

  [fontScale, borderRadius]
    .filter(Boolean)
    .forEach((control) => control.addEventListener("input", updateRangeOutputs));

  const salvarPreferenciasVisuais = async (tema) => {
    const resposta = await salvarIdentidadeVisual(tema, assets);

    for (const imagemSalva of resposta.imagens || []) {
      const asset = assets.find((candidato) => candidato.id === imagemSalva.id);
      if (!asset) continue;
      if (asset.originalObjectUrl) URL.revokeObjectURL(asset.originalObjectUrl);
      if (asset.croppedObjectUrl) URL.revokeObjectURL(asset.croppedObjectUrl);
      asset.src = imagemSalva.url;
      asset.originalSrc = imagemSalva.url;
      asset.alt = imagemSalva.textoAlternativo || "";
      asset.effect = imagemSalva.efeito;
      asset.cropShape = imagemSalva.formatoRecorte;
      asset.metadata = imagemSalva.metadados || "Imagem da identidade visual";
      asset.baseMetadata = asset.metadata;
      asset.defaultResource = imagemSalva.recursoPadrao || null;
      asset.removable = imagemSalva.removivel;
      asset.originalObjectUrl = null;
      asset.croppedObjectUrl = null;
    }

    persistedAssets = assets.map(clonarImagem);
    persistedSelectedAssetId = selectedAssetId;
    renderGallery();
    renderEditor();
    return resposta;
  };

  validateButton?.addEventListener("click", async () => {
    const selectedTheme = themeRadios.find((radio) => radio.checked)?.value;

    if (!selectedTheme) {
      if (footerStatus) {
        footerStatus.textContent = "Selecione um tema antes de salvar";
        footerStatus.classList.add("has-error");
      }
      return;
    }

    validateButton.disabled = true;
    validateButton.innerHTML =
      '<i class="fa-solid fa-spinner fa-spin" aria-hidden="true"></i> Salvando';
    footerStatus?.classList.remove("has-error");

    try {
      await salvarPreferenciasVisuais(selectedTheme);
      const savedTheme = normalizarTema(selectedTheme);
      applyTheme(savedTheme);
      themeAtOpen = savedTheme;

      if (footerStatus) {
        footerStatus.textContent =
          "Preferências salvas em todo o sistema";
      }
      validateButton.innerHTML =
        '<i class="fa-solid fa-check" aria-hidden="true"></i> Alterações salvas';
      validateButton.classList.add("is-confirmed");
    } catch (error) {
      if (footerStatus) {
        footerStatus.textContent =
          error instanceof Error
            ? error.message
            : "Não foi possível salvar o tema";
        footerStatus.classList.add("has-error");
      }
      validateButton.innerHTML = defaultValidateLabel;
      validateButton.classList.remove("is-confirmed");
    } finally {
      validateButton.disabled = false;
      window.clearTimeout(validateFeedbackTimeout);
      validateFeedbackTimeout = window.setTimeout(() => {
        validateButton.innerHTML = defaultValidateLabel;
        validateButton.classList.remove("is-confirmed");
      }, 2200);
    }
  });

  window.addEventListener("beforeunload", () => {
    releasePendingObjectUrls();
  });

  renderGallery();
  renderEditor();
  updateRangeOutputs();
  syncThemeControls(currentTheme());
})();
