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
  const cropModal = document.getElementById("modalRecorteMarca");
  const cropDialog = cropModal?.querySelector(".image-crop-modal");
  const cropStage = document.getElementById("areaRecorteMarca");
  const cropSourceImage = document.getElementById("imagemOriginalRecorteMarca");
  const cropPreview = document.getElementById("previewRecorteMarca");
  const cropFormatDescription = document.getElementById("descricaoFormatoRecorte");
  const cropStatus = document.getElementById("statusRecorteMarca");
  const cropApplyButton = document.getElementById("aplicarRecorteMarca");
  const cropCloseButtons = [
    document.getElementById("fecharRecorteMarca"),
    document.getElementById("cancelarRecorteMarca"),
  ].filter(Boolean);
  const cropFormatRadios = Array.from(
    cropModal?.querySelectorAll("input[name='formatoRecorteMarca']") || [],
  );
  const cropToolbarButtons = Array.from(
    cropModal?.querySelectorAll("[data-crop-action]") || [],
  );
  const defaultValidateLabel = validateButton?.innerHTML || "";
  const defaultFooterStatus = footerStatus?.textContent.trim() || "";
  let validateFeedbackTimeout = null;
  let previousFocus = null;
  let themeAtOpen = "verde";
  let cropper = null;
  let cropContext = null;
  let cropPreviousFocus = null;
  let cropFormatRevision = 0;
  let cropPreviewRevision = 0;
  let cropPreviewFrame = null;

  const cropFormats = {
    free: { ratio: Number.NaN, label: "Proporção livre", shape: "free" },
    horizontal: { ratio: 3, label: "Cabeçalho e rodapé", shape: "horizontal" },
    square: { ratio: 1, label: "Menu e ícones", shape: "square" },
    circle: { ratio: 1, label: "Avatares e selos", shape: "circle" },
  };

  const slotNames = {
    publicHeader: "Cabeçalho",
    adminSidebar: "Menu administrativo",
    authPages: "Acesso",
    footer: "Rodapé",
  };

  const palettes = {
    verde: {
      primary: "#2e7d32",
      accent: "#78b83c",
      background: "#f7faf7",
      text: "#263238",
      sidebar: "#fafcfb",
    },
    azul: {
      primary: "#2467a7",
      accent: "#238db5",
      background: "#f4f8fc",
      text: "#18324b",
      sidebar: "#f7fafd",
    },
    monocromatico: {
      primary: "#2b2d2f",
      accent: "#555a5e",
      background: "#f5f5f5",
      text: "#17191b",
      sidebar: "#ffffff",
    },
    amarelo: {
      primary: "#34383a",
      accent: "#d2aa00",
      background: "#f1f1ee",
      text: "#202426",
      sidebar: "#2d3133",
    },
  };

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

  const normalizeTheme = (theme) =>
    Object.prototype.hasOwnProperty.call(palettes, theme) ? theme : "verde";

  const currentTheme = () =>
    normalizeTheme(document.documentElement.dataset.theme);

  const emptyAssignments = () =>
    Object.fromEntries(
      Object.keys(slotNames).map((slot) => [
        slot,
        { enabled: false, size: "standard" },
      ]),
    );

  const cloneAsset = (asset) => ({
    ...asset,
    originalObjectUrl: null,
    croppedObjectUrl: null,
    assignments: Object.fromEntries(
      Object.entries(asset.assignments).map(([slot, assignment]) => [
        slot,
        { ...assignment },
      ]),
    ),
  });

  let assets = Array.from(gallery?.querySelectorAll("[data-brand-asset]") || []).map(
    (card) => {
      const assignments = emptyAssignments();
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
  let persistedAssets = assets.map(cloneAsset);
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
    const normalizedTheme = normalizeTheme(theme);
    const palette = palettes[normalizedTheme];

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
    const normalizedTheme = normalizeTheme(theme);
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
    assets = persistedAssets.map(cloneAsset);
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

  const formatAssetDestinations = (asset) => {
    const active = Object.entries(asset.assignments)
      .filter(([, assignment]) => assignment.enabled)
      .map(([slot]) => slotNames[slot]);
    return active.length ? active.join(" · ") : "Sem área definida";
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
    destinations.textContent = formatAssetDestinations(asset);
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

  const selectedCropFormat = () =>
    cropFormatRadios.find((radio) => radio.checked)?.value || "horizontal";

  const setCropStatus = (message = "", isError = false) => {
    if (!cropStatus) return;
    cropStatus.textContent = message;
    cropStatus.classList.toggle("has-error", isError);
  };

  const destroyCropper = () => {
    cropFormatRevision += 1;
    cropPreviewRevision += 1;
    if (cropPreviewFrame !== null) {
      window.cancelAnimationFrame(cropPreviewFrame);
      cropPreviewFrame = null;
    }
    cropper?.destroy();
    cropper = null;
    cropPreview?.replaceChildren();
  };

  const canvasForCropFormat = (sourceCanvas, formatKey) => {
    if (formatKey !== "circle") return sourceCanvas;

    const circularCanvas = document.createElement("canvas");
    circularCanvas.width = sourceCanvas.width;
    circularCanvas.height = sourceCanvas.height;
    const context = circularCanvas.getContext("2d");
    if (!context) return sourceCanvas;

    const radius = Math.min(circularCanvas.width, circularCanvas.height) / 2;
    context.beginPath();
    context.arc(
      circularCanvas.width / 2,
      circularCanvas.height / 2,
      radius,
      0,
      Math.PI * 2,
    );
    context.clip();
    context.drawImage(sourceCanvas, 0, 0);
    return circularCanvas;
  };

  const cropPreviewSize = (selection, formatKey) => {
    const ratio = Math.max(0.05, selection.width / selection.height);
    const squarePreview = formatKey === "square" || formatKey === "circle";
    const maxWidth = squarePreview ? 72 : 176;
    const maxHeight = squarePreview ? 72 : 54;
    const width = Math.min(maxWidth, maxHeight * ratio);

    return {
      width: Math.max(1, Math.round(width)),
      height: Math.max(1, Math.round(width / ratio)),
    };
  };

  const renderCropPreview = async (revision) => {
    const activeCropper = cropper;
    if (!cropPreview || !activeCropper) return;

    const selection = activeCropper.getCropperSelection();
    if (!selection || selection.width <= 0 || selection.height <= 0) return;

    const formatKey = selectedCropFormat();
    const format = cropFormats[formatKey] || cropFormats.horizontal;
    try {
      const sourceCanvas = await selection.$toCanvas(
        cropPreviewSize(selection, formatKey),
      );
      if (revision !== cropPreviewRevision || cropper !== activeCropper) return;

      const previewCanvas = canvasForCropFormat(sourceCanvas, formatKey);
      previewCanvas.setAttribute("aria-hidden", "true");
      cropPreview.replaceChildren(previewCanvas);
    } catch (error) {
      if (revision === cropPreviewRevision) cropPreview.replaceChildren();
    }
  };

  const scheduleCropPreview = () => {
    if (!cropPreview || !cropper) return;
    cropPreviewRevision += 1;
    const revision = cropPreviewRevision;
    if (cropPreviewFrame !== null) {
      window.cancelAnimationFrame(cropPreviewFrame);
    }
    cropPreviewFrame = window.requestAnimationFrame(() => {
      cropPreviewFrame = null;
      void renderCropPreview(revision);
    });
  };

  const applyCropFormat = async () => {
    const activeCropper = cropper;
    const selection = activeCropper?.getCropperSelection();
    if (!selection) return;

    cropFormatRevision += 1;
    const revision = cropFormatRevision;
    const formatKey = selectedCropFormat();
    const format = cropFormats[formatKey] || cropFormats.horizontal;
    selection.aspectRatio = format.ratio;
    selection.dataset.shape = format.shape;
    cropPreview.dataset.shape = format.shape;
    if (cropFormatDescription) cropFormatDescription.textContent = format.label;

    await selection.$nextTick();
    if (revision !== cropFormatRevision || cropper !== activeCropper) return;

    const canvas = activeCropper.getCropperCanvas();
    const canvasWidth = canvas?.clientWidth || 0;
    const canvasHeight = canvas?.clientHeight || 0;
    if (canvasWidth <= 0 || canvasHeight <= 0) return;

    const sourceRatio = (cropContext?.sourceWidth || 1) / (cropContext?.sourceHeight || 1);
    const layoutRatio = Number.isFinite(format.ratio)
      ? format.ratio
      : Math.max(0.05, sourceRatio);
    const maxWidth = canvasWidth * 0.74;
    const maxHeight = canvasHeight * 0.74;
    let width = maxWidth;
    let height = width / layoutRatio;
    if (height > maxHeight) {
      height = maxHeight;
      width = height * layoutRatio;
    }

    selection.$change(
      (canvasWidth - width) / 2,
      (canvasHeight - height) / 2,
      width,
      height,
      format.ratio,
      true,
    );

    if (formatKey === "free") {
      setCropStatus("Livre — arraste qualquer borda ou canto");
    } else if (formatKey === "circle") {
      setCropStatus("Circular — a área externa ficará transparente");
    } else {
      setCropStatus("Arraste, redimensione ou use as setas para ajustar");
    }
    scheduleCropPreview();
  };

  const resetCropEditor = () => {
    const image = cropper?.getCropperImage();
    if (!image) return;

    image
      .$ready(() => {
        image.$resetTransform();
        image.$center("contain");
        window.requestAnimationFrame(applyCropFormat);
        setCropStatus("Imagem centralizada");
      })
      .catch(() => {
        setCropStatus("Não foi possível centralizar a imagem", true);
      });
  };

  const initializeCropper = () => {
    if (!cropContext || cropContext.initialized || !cropSourceImage || !cropStage) {
      return;
    }

    const CropperConstructor = window.Cropper?.default;
    if (typeof CropperConstructor !== "function") {
      setCropStatus("Editor de recorte indisponível", true);
      return;
    }

    cropContext.initialized = true;
    destroyCropper();
    cropper = new CropperConstructor(cropSourceImage, { container: cropStage });
    const selection = cropper.getCropperSelection();
    if (selection) {
      selection.id = "selecaoRecorteMarca";
      selection.keyboard = true;
      selection.zoomable = true;
      const circleGuide = document.createElement("span");
      circleGuide.className = "crop-circle-guide";
      circleGuide.setAttribute("aria-hidden", "true");
      selection.append(circleGuide);
      selection.addEventListener("change", scheduleCropPreview);
    }
    cropper.getCropperImage()?.addEventListener("transform", scheduleCropPreview);
    window.requestAnimationFrame(() => void applyCropFormat());
  };

  const openCropEditor = (context) => {
    if (!cropModal || !cropSourceImage || !window.Cropper?.default) {
      if (context.isNew && context.originalObjectUrl) {
        URL.revokeObjectURL(context.originalObjectUrl);
      }
      if (uploadStatus) {
        uploadStatus.textContent = "Editor de recorte indisponível";
        uploadStatus.classList.add("has-error");
      }
      return;
    }

    cropPreviousFocus = document.activeElement;
    cropContext = { ...context, initialized: false };
    const initialFormat = context.asset?.cropShape || "horizontal";
    cropFormatRadios.forEach((radio) => {
      radio.checked = radio.value === initialFormat;
    });
    if (!cropFormatRadios.some((radio) => radio.checked)) {
      const horizontal = cropFormatRadios.find(
        (radio) => radio.value === "horizontal",
      );
      if (horizontal) horizontal.checked = true;
    }

    setCropStatus("Arraste, redimensione ou use as setas para ajustar");
    cropModal.classList.add("is-open");
    cropModal.setAttribute("aria-hidden", "false");
    modal.inert = true;
    document.body.classList.add("image-crop-modal-open");

    cropSourceImage.onload = initializeCropper;
    cropSourceImage.onerror = () => {
      setCropStatus("Não foi possível carregar a imagem", true);
      if (cropApplyButton) cropApplyButton.disabled = true;
    };
    cropSourceImage.src = context.source;
    cropSourceImage.alt = `Imagem original de ${context.name}`;
    if (cropSourceImage.complete && cropSourceImage.naturalWidth > 0) {
      window.requestAnimationFrame(initializeCropper);
    }
    if (cropApplyButton) cropApplyButton.disabled = false;
    window.requestAnimationFrame(() => cropDialog?.focus());
  };

  const closeCropEditor = ({ discardPending = true } = {}) => {
    const context = cropContext;
    destroyCropper();
    cropContext = null;
    if (discardPending && context?.isNew && context.originalObjectUrl) {
      URL.revokeObjectURL(context.originalObjectUrl);
    }
    if (cropSourceImage) {
      cropSourceImage.onload = null;
      cropSourceImage.onerror = null;
      cropSourceImage.removeAttribute("src");
      cropSourceImage.alt = "";
    }
    cropModal?.classList.remove("is-open");
    cropModal?.setAttribute("aria-hidden", "true");
    modal.inert = false;
    document.body.classList.remove("image-crop-modal-open");
    cropPreviousFocus?.focus();
  };

  const canvasToBlob = (canvas) =>
    new Promise((resolve, reject) => {
      canvas.toBlob(
        (blob) => (blob ? resolve(blob) : reject(new Error("Falha ao gerar o recorte"))),
        "image/png",
      );
    });

  const croppedOutputSize = (selection, formatKey) => {
    const ratio = Math.max(0.05, selection.width / selection.height);
    const sourceWidth = Math.max(cropContext?.sourceWidth || 0, 1);
    const sourceHeight = Math.max(cropContext?.sourceHeight || 0, 1);
    const limit = formatKey === "square" || formatKey === "circle" ? 900 : 1200;

    if (ratio >= 1) {
      const width = Math.min(limit, sourceWidth, sourceHeight * ratio);
      return {
        width: Math.max(1, Math.round(width)),
        height: Math.max(1, Math.round(width / ratio)),
      };
    }

    const height = Math.min(limit, sourceHeight, sourceWidth / ratio);
    return {
      width: Math.max(1, Math.round(height * ratio)),
      height: Math.max(1, Math.round(height)),
    };
  };

  const applyCrop = async () => {
    const selection = cropper?.getCropperSelection();
    const context = cropContext;
    if (!selection || !context || selection.width <= 0 || selection.height <= 0) {
      setCropStatus("Selecione uma área válida", true);
      return;
    }

    const formatKey = selectedCropFormat();
    const outputSize = croppedOutputSize(selection, formatKey);
    if (cropApplyButton) cropApplyButton.disabled = true;
    setCropStatus("Gerando recorte");

    try {
      const sourceCanvas = await selection.$toCanvas(outputSize);
      const canvas = canvasForCropFormat(sourceCanvas, formatKey);
      const blob = await canvasToBlob(canvas);
      const croppedObjectUrl = URL.createObjectURL(blob);
      let asset = context.asset;

      if (asset) {
        if (asset.croppedObjectUrl) URL.revokeObjectURL(asset.croppedObjectUrl);
        asset.src = croppedObjectUrl;
        asset.croppedObjectUrl = croppedObjectUrl;
        asset.defaultResource = null;
        asset.cropShape = formatKey;
        asset.metadata = `${canvas.width} × ${canvas.height} px · ${context.baseMetadata}`;
      } else {
        asset = {
          id: window.crypto?.randomUUID?.() || `upload-${Date.now()}`,
          name: context.name,
          src: croppedObjectUrl,
          originalSrc: context.source,
          alt: "",
          effect: "none",
          cropShape: formatKey,
          metadata: `${canvas.width} × ${canvas.height} px · ${context.baseMetadata}`,
          baseMetadata: context.baseMetadata,
          removable: true,
          defaultResource: null,
          originalObjectUrl: context.originalObjectUrl,
          croppedObjectUrl,
          assignments: emptyAssignments(),
        };
        assets.push(asset);
      }

      selectedAssetId = asset.id;
      renderGallery();
      renderEditor();
      if (uploadStatus) {
        uploadStatus.textContent =
          "Recorte pronto para ser salvo";
        uploadStatus.classList.remove("has-error");
      }
      closeCropEditor({ discardPending: false });
    } catch (error) {
      setCropStatus(
        error instanceof Error ? error.message : "Não foi possível gerar o recorte",
        true,
      );
    } finally {
      if (cropApplyButton) cropApplyButton.disabled = false;
    }
  };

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
      openCropEditor({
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
      openCropEditor({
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

  cropCloseButtons.forEach((button) =>
    button.addEventListener("click", () => closeCropEditor()),
  );
  cropModal?.addEventListener("click", (event) => {
    if (event.target === cropModal) closeCropEditor();
  });
  cropFormatRadios.forEach((radio) =>
    radio.addEventListener("change", applyCropFormat),
  );
  cropToolbarButtons.forEach((button) => {
    button.addEventListener("click", () => {
      const action = button.dataset.cropAction;
      const image = cropper?.getCropperImage();
      const selection = cropper?.getCropperSelection();
      if (!image || !selection) return;
      if (action === "zoom-in") image.$zoom(0.1);
      if (action === "zoom-out") image.$zoom(-0.1);
      if (action === "reset") resetCropEditor();
    });
  });
  cropApplyButton?.addEventListener("click", applyCrop);

  cropModal?.addEventListener("keydown", (event) => {
    if (event.key === "Escape") {
      event.preventDefault();
      closeCropEditor();
      return;
    }
    if (event.key !== "Tab") return;

    const focusable = Array.from(
      cropModal.querySelectorAll(focusableSelector),
    ).filter((element) => element.offsetParent !== null);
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

  const assignedSize = (asset, slot) => {
    const assignment = asset.assignments[slot];
    return assignment?.enabled ? assignment.size || "standard" : null;
  };

  const saveVisualIdentity = async (theme) => {
    const formData = new FormData();
    const payload = {
      tema: theme,
      imagens: assets.map((asset) => ({
        id: asset.id,
        nome: asset.name,
        textoAlternativo: asset.alt || null,
        efeito: asset.effect,
        formatoRecorte: asset.cropShape || "free",
        metadados: asset.metadata || null,
        recursoPadrao: asset.defaultResource,
        cabecalhoPublicoTamanho: assignedSize(asset, "publicHeader"),
        menuAdministrativoTamanho: assignedSize(asset, "adminSidebar"),
        paginasAcessoTamanho: assignedSize(asset, "authPages"),
        rodapePublicoTamanho: assignedSize(asset, "footer"),
      })),
    };

    formData.append(
      "configuracao",
      new Blob([JSON.stringify(payload)], { type: "application/json" }),
    );

    for (const asset of assets) {
      if (!asset.croppedObjectUrl) continue;
      const response = await fetch(asset.src);
      if (!response.ok) throw new Error("Não foi possível preparar uma imagem");
      const blob = await response.blob();
      formData.append(`arquivo_${asset.id}`, blob, `${asset.id}.png`);
    }

    const response = await window.csrfFetch("/api/preferencias/identidade", {
      method: "PUT",
      body: formData,
    });
    const body = await response.json().catch(() => ({}));
    if (!response.ok) {
      throw new Error(
        body.mensagem || "Não foi possível salvar a identidade visual",
      );
    }
    for (const saved of body.imagens || []) {
      const asset = assets.find((candidate) => candidate.id === saved.id);
      if (!asset) continue;
      if (asset.originalObjectUrl) URL.revokeObjectURL(asset.originalObjectUrl);
      if (asset.croppedObjectUrl) URL.revokeObjectURL(asset.croppedObjectUrl);
      asset.src = saved.url;
      asset.originalSrc = saved.url;
      asset.alt = saved.textoAlternativo || "";
      asset.effect = saved.efeito;
      asset.cropShape = saved.formatoRecorte;
      asset.metadata = saved.metadados || "Imagem da identidade visual";
      asset.baseMetadata = asset.metadata;
      asset.defaultResource = saved.recursoPadrao || null;
      asset.removable = saved.removivel;
      asset.originalObjectUrl = null;
      asset.croppedObjectUrl = null;
    }
    persistedAssets = assets.map(cloneAsset);
    persistedSelectedAssetId = selectedAssetId;
    renderGallery();
    renderEditor();
    return body;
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
      if (typeof window.csrfFetch !== "function") {
        throw new Error("Não foi possível validar a requisição");
      }

      await saveVisualIdentity(selectedTheme);
      const savedTheme = normalizeTheme(selectedTheme);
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
