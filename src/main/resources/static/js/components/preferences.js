(() => {
  /*
   * Editor de preferências visuais disponível ao administrador.
   * Mantém uma prévia local das preferências. A paleta geral já possui
   * persistência; as demais seções continuam como protótipo nesta etapa.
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

  const slotNames = {
    publicHeader: "Header",
    adminSidebar: "Sidebar admin",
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

  const assets = Array.from(gallery?.querySelectorAll("[data-brand-asset]") || []).map(
    (card) => {
      const assignments = emptyAssignments();
      const activeSlots = (card.dataset.slots || "").split(",").filter(Boolean);
      activeSlots.forEach((slot) => {
        if (assignments[slot]) assignments[slot].enabled = true;
      });

      return {
        id: card.dataset.brandAsset,
        name: card.dataset.name || "Imagem da marca",
        src: card.querySelector("img")?.src || "",
        alt: card.dataset.name || "",
        effect: "none",
        metadata: "Imagem padrão do sistema",
        removable: false,
        assignments,
      };
    },
  );
  let selectedAssetId =
    gallery?.querySelector(".is-selected")?.dataset.brandAsset || assets[0]?.id;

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

  const close = ({ restoreTheme = true } = {}) => {
    if (restoreTheme) applyTheme(themeAtOpen);
    modal.classList.remove("is-open");
    modal.setAttribute("aria-hidden", "true");
    document.body.classList.remove("preferences-modal-open");
    previousFocus?.focus();
  };

  const formatAssetDestinations = (asset) => {
    const active = Object.entries(asset.assignments)
      .filter(([, assignment]) => assignment.enabled)
      .map(([slot]) => slotNames[slot]);
    return active.length ? active.join(" · ") : "Sem destino definido";
  };

  const createAssetCard = (asset) => {
    const card = document.createElement("button");
    card.type = "button";
    card.className = "branding-asset";
    card.classList.toggle("is-selected", asset.id === selectedAssetId);
    card.dataset.brandAsset = asset.id;

    const thumbnail = document.createElement("span");
    thumbnail.className = "branding-asset__thumbnail";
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
    }
    if (editorTitle) editorTitle.textContent = asset.name;
    if (imageMetadata) imageMetadata.textContent = asset.metadata;
    if (imageName) imageName.value = asset.name;
    if (imageAlt) imageAlt.value = asset.alt;
    if (imageEffect) imageEffect.value = asset.effect;
    if (removeImageButton) {
      removeImageButton.disabled = !asset.removable;
      removeImageButton.title = asset.removable
        ? "Remover imagem da galeria"
        : "Imagens padrão não podem ser removidas no protótipo";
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
    const files = Array.from(uploadInput.files || []).slice(
      0,
      Math.min(5, availableSpaces),
    );
    const allowedTypes = ["image/png", "image/jpeg", "image/webp"];
    const validFiles = files.filter(
      (file) => allowedTypes.includes(file.type) && file.size <= 2 * 1024 * 1024,
    );

    validFiles.forEach((file, index) => {
      const source = URL.createObjectURL(file);
      const asset = {
        id: `upload-${Date.now()}-${index}`,
        name: file.name.replace(/\.[^.]+$/, ""),
        src: source,
        alt: "",
        effect: "none",
        metadata: `${Math.max(1, Math.round(file.size / 1024))} KB · ${file.type.replace("image/", "").toUpperCase()}`,
        removable: true,
        objectUrl: source,
        assignments: emptyAssignments(),
      };
      assets.push(asset);
      selectedAssetId = asset.id;

      const probe = new Image();
      probe.addEventListener("load", () => {
        asset.metadata = `${probe.naturalWidth} × ${probe.naturalHeight} px · ${asset.metadata}`;
        if (selectedAssetId === asset.id) renderEditor();
      });
      probe.src = source;
    });

    if (uploadStatus) {
      const rejected = files.length - validFiles.length;
      uploadStatus.textContent = availableSpaces === 0
        ? "A galeria do protótipo aceita no máximo 12 imagens."
        : validFiles.length
        ? `${validFiles.length} ${validFiles.length === 1 ? "imagem adicionada" : "imagens adicionadas"}${rejected ? `; ${rejected} arquivo rejeitado.` : "."}`
        : "Nenhuma imagem válida. Use PNG, JPG ou WebP com até 2 MB.";
      uploadStatus.classList.toggle("has-error", validFiles.length === 0);
    }
    uploadInput.value = "";
    renderGallery();
    renderEditor();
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

  removeImageButton?.addEventListener("click", () => {
    const index = assets.findIndex((asset) => asset.id === selectedAssetId);
    const asset = assets[index];
    if (!asset?.removable) return;
    if (asset.objectUrl) URL.revokeObjectURL(asset.objectUrl);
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
          "Prévia ativa. Salve para aplicar a paleta em todo o sistema.";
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

  validateButton?.addEventListener("click", async () => {
    const selectedTheme = themeRadios.find((radio) => radio.checked)?.value;

    if (!selectedTheme) {
      if (footerStatus) {
        footerStatus.textContent = "Selecione uma paleta antes de salvar.";
        footerStatus.classList.add("has-error");
      }
      return;
    }

    validateButton.disabled = true;
    validateButton.innerHTML =
      '<i class="fa-solid fa-spinner fa-spin" aria-hidden="true"></i> Salvando...';
    footerStatus?.classList.remove("has-error");

    try {
      if (typeof window.csrfFetch !== "function") {
        throw new Error("Não foi possível validar a segurança da requisição.");
      }

      const response = await window.csrfFetch("/api/preferencias/tema", {
        method: "PUT",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ tema: selectedTheme }),
      });
      const body = await response.json().catch(() => ({}));

      if (!response.ok) {
        throw new Error(body.mensagem || "Não foi possível salvar o tema.");
      }

      const savedTheme = normalizeTheme(body.tema);
      applyTheme(savedTheme);
      themeAtOpen = savedTheme;

      if (footerStatus) {
        footerStatus.textContent =
          "Tema salvo. A paleta será carregada automaticamente nas outras páginas.";
      }
      validateButton.innerHTML =
        '<i class="fa-solid fa-check" aria-hidden="true"></i> Alterações salvas';
      validateButton.classList.add("is-confirmed");
    } catch (error) {
      if (footerStatus) {
        footerStatus.textContent =
          error instanceof Error
            ? error.message
            : "Não foi possível salvar o tema.";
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
    assets.forEach((asset) => {
      if (asset.objectUrl) URL.revokeObjectURL(asset.objectUrl);
    });
  });

  renderGallery();
  renderEditor();
  updateRangeOutputs();
  syncThemeControls(currentTheme());
})();
