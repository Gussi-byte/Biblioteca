/* Editor simples da foto de perfil: seleção local, recorte circular e upload. */
document.addEventListener("DOMContentLoaded", () => {
  const avatar = document.getElementById("profileAvatar");
  const avatarImage = document.getElementById("profileAvatarImage");
  const avatarInitials = document.getElementById("profileAvatarInitials");
  const input = document.getElementById("profileAvatarInput");
  const openButton = document.getElementById("profileAvatarButton");
  const modal = document.getElementById("avatarCropModal");
  const dialog = modal?.querySelector(".avatar-crop-dialog");
  const stage = document.getElementById("avatarCropStage");
  const source = document.getElementById("avatarCropSource");
  const closeButton = document.getElementById("avatarCropClose");
  const saveButton = document.getElementById("avatarCropSave");
  const removeButton = document.getElementById("avatarRemoveButton");
  const fallbackNotice = document.getElementById("avatarFallbackNotice");
  const status = document.getElementById("avatarCropStatus");

  if (!avatar || !input || !openButton || !modal || !source || !stage) return;

  let cropper = null;
  let objectUrl = null;
  let previousFocus = null;
  let currentUser = null;
  let isBusy = false;
  let operationController = null;

  const initials = (name) => {
    const parts = String(name || "U")
      .trim()
      .split(/\s+/)
      .filter(Boolean);
    return `${parts[0]?.[0] || "U"}${parts.length > 1 ? parts.at(-1)[0] : ""}`
      .toUpperCase();
  };

  const setStatus = (message = "", error = false) => {
    if (!status) return;
    status.textContent = message;
    status.classList.toggle("has-error", error);
  };

  const notify = (type, message, title = "Foto de perfil") => {
    if (window.toast && typeof window.toast[type] === "function") {
      window.toast[type](message, { title });
    }
  };

  const renderImage = (container, url, fallback) => {
    const img = container.querySelector("img");
    const text = container.querySelector("[data-avatar-initials]");
    if (!img || !text) return;
    text.textContent = fallback;
    if (!url) {
      img.hidden = true;
      img.removeAttribute("src");
      text.hidden = false;
      return;
    }
    img.onload = () => {
      img.hidden = false;
      text.hidden = true;
    };
    img.onerror = () => {
      img.hidden = true;
      text.hidden = false;
    };
    img.src = url;
  };

  const render = (user) => {
    currentUser = user;
    const fallback = initials(user?.nomeUsuario);
    avatarInitials.textContent = fallback;
    avatarInitials.hidden = Boolean(user?.fotoPerfilUrl);
    if (user?.fotoPerfilUrl) {
      avatarImage.onload = () => {
        avatarImage.hidden = false;
        avatarInitials.hidden = true;
      };
      avatarImage.onerror = () => {
        avatarImage.hidden = true;
        avatarInitials.hidden = false;
      };
      avatarImage.referrerPolicy = "no-referrer";
      avatarImage.src = user.fotoPerfilUrl;
    } else {
      avatarImage.hidden = true;
      avatarImage.removeAttribute("src");
    }

    document.querySelectorAll("[data-profile-avatar]").forEach((item) =>
      renderImage(item, user?.fotoPerfilUrl, fallback),
    );
    const hasCustomPhoto = Boolean(user?.fotoPersonalizada);
    const hasGoogleFallback = Boolean(user?.fotoPerfilUrl && !hasCustomPhoto);
    if (removeButton) {
      removeButton.hidden = !hasCustomPhoto;
      removeButton.disabled = isBusy || !hasCustomPhoto;
    }
    if (fallbackNotice) fallbackNotice.hidden = !hasGoogleFallback;
  };

  const destroyCropper = () => {
    cropper?.destroy();
    cropper = null;
  };

  const centerSelection = () => {
    const selection = cropper?.getCropperSelection();
    const canvas = cropper?.getCropperCanvas();
    const image = cropper?.getCropperImage();
    if (!selection || !canvas || !image) return false;

    const canvasWidth = canvas.clientWidth || 0;
    const canvasHeight = canvas.clientHeight || 0;
    const canvasRect = canvas.getBoundingClientRect();
    const imageRect = image.getBoundingClientRect();
    const left = Math.max(0, imageRect.left - canvasRect.left);
    const top = Math.max(0, imageRect.top - canvasRect.top);
    const right = Math.min(canvasWidth, imageRect.right - canvasRect.left);
    const bottom = Math.min(canvasHeight, imageRect.bottom - canvasRect.top);
    const visibleWidth = Math.max(0, right - left);
    const visibleHeight = Math.max(0, bottom - top);
    const size = Math.min(visibleWidth, visibleHeight) * 0.76;
    if (size <= 0) return false;

    selection.$change(
      left + (visibleWidth - size) / 2,
      top + (visibleHeight - size) / 2,
      size,
      size,
      1,
      true,
    );
    return true;
  };

  const setBusy = (busy) => {
    isBusy = busy;
    modal.classList.toggle("is-busy", busy);
    if (closeButton) closeButton.disabled = busy;
    if (saveButton) saveButton.disabled = busy;
    if (removeButton) {
      removeButton.disabled = busy || !currentUser?.fotoPersonalizada;
    }
  };

  const requestWithTimeout = async (url, options) => {
    if (typeof window.csrfFetch !== "function") {
      throw new Error("Componente de segurança indisponível. Recarregue a página.");
    }
    const controller = new AbortController();
    operationController = controller;
    const timeout = window.setTimeout(() => controller.abort(), 15000);
    try {
      return await window.csrfFetch(url, { ...options, signal: controller.signal });
    } catch (error) {
      if (error?.name === "AbortError") {
        throw new Error("A operação demorou demais. Tente novamente.");
      }
      throw error;
    } finally {
      window.clearTimeout(timeout);
      if (operationController === controller) operationController = null;
    }
  };

  const initializeCropper = async () => {
    const CropperConstructor = window.Cropper?.default;
    if (typeof CropperConstructor !== "function") {
      setStatus("Editor de recorte indisponível.", true);
      saveButton.disabled = true;
      return;
    }

    destroyCropper();
    cropper = new CropperConstructor(source, { container: stage });
    const activeCropper = cropper;
    const canvas = activeCropper.getCropperCanvas();
    const image = activeCropper.getCropperImage();
    const selection = activeCropper.getCropperSelection();
    if (!canvas || !image || !selection) {
      setStatus("Não foi possível iniciar o recorte.", true);
      return;
    }

    await image.$ready();
    if (cropper !== activeCropper) return;
    image.initialCenterSize = "contain";
    image.$resetTransform();
    image.$center("contain");
    await image.$nextTick();
    await new Promise((resolve) => requestAnimationFrame(resolve));

    image.translatable = false;
    image.scalable = false;
    image.rotatable = false;
    image.skewable = false;
    selection.aspectRatio = 1;
    selection.keyboard = true;
    selection.movable = true;
    selection.resizable = false;
    selection.zoomable = false;
    selection.dataset.shape = "circle";
    canvas.scaleStep = 0;

    canvas.querySelector('cropper-handle[action="select"]')?.remove();
    selection
      .querySelectorAll('cropper-handle:not([action="move"])')
      .forEach((handle) => handle.remove());

    const allowOnlyCircleMovement = (event) => {
      if (event.detail?.action === "move") return;
      event.preventDefault();
      event.stopImmediatePropagation();
    };
    canvas.addEventListener("actionstart", allowOnlyCircleMovement, true);
    canvas.addEventListener("action", allowOnlyCircleMovement, true);
    canvas.addEventListener(
      "wheel",
      (event) => {
        event.preventDefault();
        event.stopImmediatePropagation();
      },
      { capture: true, passive: false },
    );

    const guide = document.createElement("span");
    guide.className = "avatar-circle-guide";
    guide.setAttribute("aria-hidden", "true");
    selection.append(guide);

    await selection.$nextTick();
    centerSelection();
    setStatus();
    saveButton.disabled = false;
  };

  const openEditor = (file) => {
    if (file.size > 5 * 1024 * 1024) {
      notify("error", "A imagem deve ter no máximo 5 MB.");
      input.value = "";
      return;
    }
    if (!(["image/png", "image/jpeg", "image/webp"].includes(file.type))) {
      notify("error", "Use uma imagem PNG, JPG ou WebP.");
      input.value = "";
      return;
    }

    previousFocus = document.activeElement;
    objectUrl = URL.createObjectURL(file);
    modal.hidden = false;
    modal.setAttribute("aria-hidden", "false");
    document.body.classList.add("avatar-editor-open");
    setStatus("Carregando imagem...");
    saveButton.disabled = true;
    source.onload = () => void initializeCropper();
    source.onerror = () => setStatus("Não foi possível abrir esta imagem.", true);
    source.src = objectUrl;
    requestAnimationFrame(() => dialog?.focus());
  };

  const closeEditor = (force = false) => {
    if (isBusy && !force) return;
    destroyCropper();
    source.onload = null;
    source.onerror = null;
    source.removeAttribute("src");
    if (objectUrl) URL.revokeObjectURL(objectUrl);
    objectUrl = null;
    input.value = "";
    modal.hidden = true;
    modal.setAttribute("aria-hidden", "true");
    document.body.classList.remove("avatar-editor-open");
    previousFocus?.focus?.();
  };

  const canvasToBlob = (canvas) =>
    new Promise((resolve, reject) =>
      canvas.toBlob(
        (blob) => blob ? resolve(blob) : reject(new Error("Falha ao gerar o recorte.")),
        "image/png",
      ),
    );

  const circularCanvas = (sourceCanvas) => {
    const output = document.createElement("canvas");
    output.width = sourceCanvas.width;
    output.height = sourceCanvas.height;
    const context = output.getContext("2d");
    context.beginPath();
    context.arc(output.width / 2, output.height / 2, output.width / 2, 0, Math.PI * 2);
    context.clip();
    context.drawImage(sourceCanvas, 0, 0);
    return output;
  };

  const readResponse = async (response) => {
    const contentType = response.headers.get("content-type") || "";
    const body = contentType.includes("application/json")
      ? await response.json()
      : await response.text();
    if (!response.ok) {
      throw new Error(
        typeof body === "object"
          ? body?.mensagem || "Não foi possível atualizar a foto."
          : body || "Não foi possível atualizar a foto.",
      );
    }
    return body;
  };

  const save = async () => {
    if (isBusy) return;
    const selection = cropper?.getCropperSelection();
    if (!selection || selection.width <= 0 || selection.height <= 0) {
      setStatus("Escolha uma área válida da imagem.", true);
      return;
    }
    setBusy(true);
    setStatus("Salvando foto...");
    try {
      const square = await selection.$toCanvas({ width: 512, height: 512 });
      const blob = await canvasToBlob(circularCanvas(square));
      const form = new FormData();
      form.append("arquivo", blob, "foto-perfil.png");
      const response = await requestWithTimeout("/api/usuarios/me/foto", {
        method: "PUT",
        credentials: "same-origin",
        headers: { Accept: "application/json" },
        body: form,
      });
      const user = await readResponse(response);
      closeEditor(true);
      render(user);
      notify("success", "Sua foto foi atualizada.");
    } catch (error) {
      console.error("Foto de perfil", error);
      setStatus(error.message, true);
    } finally {
      setBusy(false);
    }
  };

  const remove = async () => {
    if (isBusy) return;
    if (!currentUser?.fotoPersonalizada) {
      setStatus("A foto do Google é usada como padrão e não pode ser removida aqui.");
      return;
    }
    setBusy(true);
    setStatus("Removendo foto...");
    try {
      const response = await requestWithTimeout("/api/usuarios/me/foto", {
        method: "DELETE",
        credentials: "same-origin",
        headers: { Accept: "application/json" },
      });
      const user = await readResponse(response);
      closeEditor(true);
      render(user);
      notify(
        "success",
        user.fotoPerfilUrl
          ? "A foto personalizada foi removida. A imagem do Google voltou a ser usada."
          : "Sua foto personalizada foi removida.",
      );
    } catch (error) {
      console.error("Remoção da foto de perfil", error);
      setStatus(error.message, true);
    } finally {
      setBusy(false);
    }
  };

  openButton.addEventListener("click", () => input.click());
  input.addEventListener("change", () => {
    const file = input.files?.[0];
    if (file) openEditor(file);
  });
  closeButton?.addEventListener("click", closeEditor);
  saveButton?.addEventListener("click", () => void save());
  removeButton?.addEventListener("click", () => void remove());
  modal.addEventListener("click", (event) => {
    if (event.target === modal) closeEditor();
  });
  document.addEventListener("keydown", (event) => {
    if (event.key === "Escape" && !modal.hidden) closeEditor();
  });

  window.profileAvatar = { render };
});
