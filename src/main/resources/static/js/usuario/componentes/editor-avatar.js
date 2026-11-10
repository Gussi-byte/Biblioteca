/* Editor simples da foto de perfil: seleção local, recorte circular e upload. */
import { requisicaoComCsrf } from "../../compartilhado/api/csrf.js";
import { notificar } from "../../compartilhado/componentes/toast.js";
import { lerRespostaHttp } from "../../compartilhado/api/http.js";
import { obterIniciais } from "../../compartilhado/utilitarios/textos.js";
import {
  canvasParaBlob,
  criarCanvasNoFormato,
} from "../../compartilhado/imagem/recorte.js";
import {
  dimensoesImagemPermitidas,
  limitarSelecaoAoRetangulo,
} from "../regras/regras-avatar.js";

export function iniciarEditorAvatar() {
  const avatar = document.getElementById("profileAvatar");
  const input = document.getElementById("profileAvatarInput");
  const openButton = document.getElementById("profileAvatarButton");
  const modal = document.getElementById("avatarCropModal");
  const dialog = modal?.querySelector(".avatar-crop-dialog");
  const workspace = document.getElementById("avatarCropWorkspace");
  const stage = document.getElementById("avatarCropStage");
  const source = document.getElementById("avatarCropSource");
  const emptyState = document.getElementById("avatarCropEmptyState");
  const toolbar = document.getElementById("avatarCropToolbar");
  const preview = document.getElementById("avatarCropPreview");
  const toolButtons = Array.from(
    modal?.querySelectorAll("[data-avatar-crop-action]") || [],
  );
  const closeButton = document.getElementById("avatarCropClose");
  const selectButton = document.getElementById("avatarCropSelect");
  const selectLabel = document.getElementById("avatarCropSelectLabel");
  const saveButton = document.getElementById("avatarCropSave");
  const removeButton = document.getElementById("avatarRemoveButton");
  const fallbackNotice = document.getElementById("avatarFallbackNotice");
  const instructions = document.getElementById("avatarCropInstructions");
  const status = document.getElementById("avatarCropStatus");

  if (!avatar || !input || !openButton || !modal || !source || !stage) return;

  let cropper = null;
  let objectUrl = null;
  let previousFocus = null;
  let currentUser = null;
  let isBusy = false;
  let operationController = null;
  let canSave = false;
  let previewRevision = 0;
  let previewFrame = null;
  let editorRevision = 0;

  const setStatus = (message = "", error = false) => {
    if (!status) return;
    status.textContent = message;
    status.classList.toggle("has-error", error);
  };

  const notify = (type, message, title = "Foto de perfil") => {
    notificar(type, message, { title });
  };

  const setInstructions = (hasImage) => {
    if (!instructions) return;
    const title = instructions.querySelector("strong");
    const description = instructions.querySelector("span");
    if (title) title.textContent = hasImage ? "Posicione o recorte" : "Escolha uma foto";
    if (description) {
      description.textContent = hasImage
        ? "Mova ou amplie a imagem e arraste as bordas do círculo para definir o enquadramento"
        : "Use PNG, JPG ou WebP de até 5 MB, 6000 px por lado e 25 megapixels";
    }
  };

  const setImageActions = (hasImage, readyToSave = false) => {
    canSave = hasImage && readyToSave;
    if (selectLabel) {
      selectLabel.textContent = hasImage ? "Trocar foto" : "Selecionar foto";
    }
    if (selectButton) selectButton.disabled = isBusy;
    if (!saveButton) return;
    const icon = saveButton.querySelector("i");
    if (icon) {
      icon.className = canSave ? "fa-solid fa-check" : "fa-solid fa-lock";
    }
    saveButton.disabled = isBusy || !canSave;
    saveButton.classList.toggle("is-locked", !canSave);
    saveButton.setAttribute(
      "aria-label",
      canSave
        ? "Salvar foto selecionada"
        : "Salvar foto — selecione uma imagem primeiro",
    );
  };

  const setEditorImageState = (hasImage) => {
    if (workspace) workspace.hidden = false;
    if (emptyState) emptyState.hidden = hasImage;
    if (toolbar) toolbar.hidden = !hasImage;
    source.hidden = !hasImage;
  };

  const renderImage = (container, url, fallback) => {
    const img = container.querySelector("[data-avatar-image]");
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
    const fallback = obterIniciais(user?.nomeUsuario, "U");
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
    previewRevision += 1;
    if (previewFrame !== null) {
      window.cancelAnimationFrame(previewFrame);
      previewFrame = null;
    }
    cropper?.destroy();
    cropper = null;
    preview?.replaceChildren();
  };

  const renderPreview = async (revision) => {
    const activeCropper = cropper;
    const selection = activeCropper?.getCropperSelection();
    if (!preview || !selection || selection.width <= 0 || selection.height <= 0) return;

    try {
      const sourceCanvas = await selection.$toCanvas({ width: 112, height: 112 });
      if (revision !== previewRevision || cropper !== activeCropper) return;
      const previewCanvas = criarCanvasNoFormato(sourceCanvas, "circle");
      previewCanvas.setAttribute("aria-hidden", "true");
      preview.replaceChildren(previewCanvas);
    } catch {
      if (revision === previewRevision) preview.replaceChildren();
    }
  };

  const schedulePreview = () => {
    if (!preview || !cropper) return;
    previewRevision += 1;
    const revision = previewRevision;
    if (previewFrame !== null) window.cancelAnimationFrame(previewFrame);
    previewFrame = window.requestAnimationFrame(() => {
      previewFrame = null;
      void renderPreview(revision);
    });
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
    if (selectButton) selectButton.disabled = busy;
    if (saveButton) saveButton.disabled = busy || !canSave;
    if (removeButton) {
      removeButton.disabled = busy || !currentUser?.fotoPersonalizada;
    }
    toolButtons.forEach((button) => {
      button.disabled = busy;
    });
  };

  const requestWithTimeout = async (url, options) => {
    const controller = new AbortController();
    operationController = controller;
    const timeout = window.setTimeout(() => controller.abort(), 15000);
    try {
      return await requisicaoComCsrf(url, { ...options, signal: controller.signal });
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
      setEditorImageState(false);
      setImageActions(false);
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
      setEditorImageState(false);
      setImageActions(false);
      return;
    }

    await image.$ready();
    if (cropper !== activeCropper) return;
    image.initialCenterSize = "contain";
    image.$resetTransform();
    image.$center("contain");
    await image.$nextTick();
    await new Promise((resolve) => requestAnimationFrame(resolve));

    image.translatable = true;
    image.scalable = true;
    image.rotatable = false;
    image.skewable = false;
    selection.aspectRatio = 1;
    selection.keyboard = true;
    selection.movable = true;
    selection.resizable = true;
    selection.zoomable = true;
    selection.dataset.shape = "circle";
    canvas.scaleStep = 0.1;

    canvas.querySelector('cropper-handle[action="select"]')?.remove();

    let ajustandoSelecao = false;
    selection.addEventListener("change", (event) => {
      if (ajustandoSelecao || !event.detail) return;

      const canvasRect = canvas.getBoundingClientRect();
      const imageRect = image.getBoundingClientRect();
      const limites = {
        left: Math.max(0, imageRect.left - canvasRect.left),
        top: Math.max(0, imageRect.top - canvasRect.top),
        right: Math.min(canvasRect.width, imageRect.right - canvasRect.left),
        bottom: Math.min(canvasRect.height, imageRect.bottom - canvasRect.top),
      };
      const limitada = limitarSelecaoAoRetangulo(event.detail, limites);

      if (
        limitada.x === event.detail.x &&
        limitada.y === event.detail.y &&
        limitada.width === event.detail.width &&
        limitada.height === event.detail.height
      ) {
        schedulePreview();
        return;
      }

      event.preventDefault();
      ajustandoSelecao = true;
      selection.$change(
        limitada.x,
        limitada.y,
        limitada.width,
        limitada.height,
        1,
        true,
      );
      ajustandoSelecao = false;
      schedulePreview();
    });
    image.addEventListener("transform", schedulePreview);

    const guide = document.createElement("span");
    guide.className = "avatar-circle-guide";
    guide.setAttribute("aria-hidden", "true");
    selection.append(guide);

    await selection.$nextTick();
    centerSelection();
    schedulePreview();
    setStatus();
    setImageActions(true, true);
  };

  const openEditor = () => {
    const revisao = ++editorRevision;
    previousFocus = document.activeElement;
    const perfil = openButton.closest("details");
    if (perfil) perfil.open = false;
    modal.hidden = false;
    modal.setAttribute("aria-hidden", "false");
    modal.showModal();
    document.body.classList.add("avatar-editor-open");
    setEditorImageState(false);
    setInstructions(false);
    setImageActions(false);
    setStatus();
    requestAnimationFrame(() => dialog?.focus());
    void requestWithTimeout("/api/usuarios/me/foto", {
      method: "GET", credentials: "same-origin", headers: { Accept: "application/json" },
    }).then(readResponse).then((usuario) => {
      if (revisao === editorRevision && !modal.hidden) render(usuario);
    }).catch((erro) => {
      if (revisao === editorRevision && !modal.hidden) setStatus(erro.message, true);
    });
  };

  const loadSelectedImage = (file) => {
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

    destroyCropper();
    if (objectUrl) URL.revokeObjectURL(objectUrl);
    objectUrl = URL.createObjectURL(file);
    setEditorImageState(true);
    setInstructions(true);
    setImageActions(true);
    setStatus("Carregando imagem...");
    source.onload = () => {
      if (!dimensoesImagemPermitidas(source.naturalWidth, source.naturalHeight)) {
        setEditorImageState(false);
        source.removeAttribute("src");
        if (objectUrl) URL.revokeObjectURL(objectUrl);
        objectUrl = null;
        input.value = "";
        setInstructions(false);
        setImageActions(false);
        setStatus(
          "A imagem é muito grande. Use até 6000 px por lado e 25 megapixels.",
          true,
        );
        return;
      }
      void initializeCropper();
    };
    source.onerror = () => {
      setEditorImageState(false);
      setInstructions(false);
      setImageActions(false);
      setStatus("Não foi possível abrir esta imagem.", true);
    };
    source.src = objectUrl;
  };

  const closeEditor = (force = false) => {
    if (isBusy && !force) return;
    editorRevision += 1;
    operationController?.abort();
    destroyCropper();
    source.onload = null;
    source.onerror = null;
    source.removeAttribute("src");
    if (objectUrl) URL.revokeObjectURL(objectUrl);
    objectUrl = null;
    input.value = "";
    setEditorImageState(false);
    setInstructions(false);
    setImageActions(false);
    setStatus();
    modal.hidden = true;
    modal.setAttribute("aria-hidden", "true");
    document.body.classList.remove("avatar-editor-open");
    const perfil = openButton.closest("details");
    if (perfil) perfil.open = true;
    if (modal.open) modal.close();
    previousFocus?.focus?.();
  };

  const readResponse = (response) => lerRespostaHttp(response, {
    redirecionarParaLogin: true,
  });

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
      const blob = await canvasParaBlob(
        criarCanvasNoFormato(square, "circle"),
        "Falha ao gerar o recorte.",
      );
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

  const resetCrop = async () => {
    const activeCropper = cropper;
    const image = activeCropper?.getCropperImage();
    if (!image) return;

    try {
      await image.$ready();
      if (cropper !== activeCropper) return;
      image.$resetTransform();
      image.$center("contain");
      await image.$nextTick();
      await new Promise((resolve) => requestAnimationFrame(resolve));
      centerSelection();
      schedulePreview();
      setStatus("Imagem e recorte centralizados.");
    } catch {
      setStatus("Não foi possível centralizar a imagem.", true);
    }
  };

  openButton.addEventListener("click", openEditor);
  input.addEventListener("change", () => {
    const file = input.files?.[0];
    if (file) loadSelectedImage(file);
  });
  toolButtons.forEach((button) => {
    button.addEventListener("click", () => {
      const action = button.dataset.avatarCropAction;
      const image = cropper?.getCropperImage();
      if (!image) return;
      if (action === "zoom-in") image.$zoom(0.1);
      if (action === "zoom-out") image.$zoom(-0.1);
      if (action === "reset") void resetCrop();
    });
  });
  selectButton?.addEventListener("click", () => {
    input.value = "";
    input.click();
  });
  closeButton?.addEventListener("click", () => closeEditor());
  saveButton?.addEventListener("click", () => void save());
  removeButton?.addEventListener("click", () => void remove());
  modal.addEventListener("click", (event) => {
    if (event.target === modal) closeEditor();
  });
  modal.addEventListener("cancel", (event) => {
    event.preventDefault();
    closeEditor();
  });
}
