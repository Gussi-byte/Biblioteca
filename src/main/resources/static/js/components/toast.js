/*
 * TOAST.JS — CÓDIGO ATUAL VALIDADO PARA RESERVAS
 *
 * Nenhuma alteração funcional foi necessária neste componente.
 * O acervo_atualizado utiliza diretamente window.toast.success()
 * e window.toast.error(), que já são expostos pelo arquivo atual.
 */

(() => {
  "use strict";

  // Evita reinicialização caso o arquivo seja carregado mais de uma vez.
  if (window.toast?.__bibliotecaToast) {
    return;
  }

  const DEFAULT_DURATION = 4200;
  const MAX_VISIBLE_TOASTS = 4;

  const TYPE_CONFIG = {
    success: {
      title: "Sucesso",
      icon: "fa-check",
    },
    error: {
      title: "Erro",
      icon: "fa-xmark",
    },
    warning: {
      title: "Atenção",
      icon: "fa-triangle-exclamation",
    },
    info: {
      title: "Informação",
      icon: "fa-circle-info",
    },
  };

  function getContainer() {
    let container = document.getElementById("toast-container");

    // Fallback de segurança: o fragmento Thymeleaf continua sendo o caminho
    // preferencial, mas o componente não quebra caso o container não exista.
    if (!container) {
      container = document.createElement("div");
      container.id = "toast-container";
      container.className = "toast-container";
      container.setAttribute("aria-live", "polite");
      container.setAttribute("aria-atomic", "false");
      document.body.appendChild(container);
    }

    return container;
  }

  function removeToast(element, immediate = false) {
    if (!element || element.dataset.closing === "true") {
      return;
    }

    element.dataset.closing = "true";

    if (element._toastTimer) {
      clearTimeout(element._toastTimer);
    }

    if (immediate) {
      element.remove();
      return;
    }

    element.classList.add("toast--closing");

    const finish = () => element.remove();

    element.addEventListener("animationend", finish, { once: true });

    // Fallback para navegadores/configurações sem animação.
    setTimeout(() => {
      if (element.isConnected) {
        element.remove();
      }
    }, 350);
  }

  function limitVisibleToasts(container) {
    const currentToasts = container.querySelectorAll(".toast");

    while (currentToasts.length >= MAX_VISIBLE_TOASTS) {
      removeToast(currentToasts[0], true);
      break;
    }
  }

  function createIcon(iconClass) {
    const wrapper = document.createElement("div");
    wrapper.className = "toast__icon";
    wrapper.setAttribute("aria-hidden", "true");

    const icon = document.createElement("i");
    icon.className = `fa-solid ${iconClass}`;

    wrapper.appendChild(icon);
    return wrapper;
  }

  function createContent(title, message) {
    const content = document.createElement("div");
    content.className = "toast__content";

    const titleElement = document.createElement("strong");
    titleElement.className = "toast__title";
    titleElement.textContent = title;

    const messageElement = document.createElement("span");
    messageElement.className = "toast__message";
    messageElement.textContent = String(message);

    content.append(titleElement, messageElement);
    return content;
  }

  function createCloseButton(element) {
    const button = document.createElement("button");
    button.type = "button";
    button.className = "toast__close";
    button.setAttribute("aria-label", "Fechar notificação");

    const icon = document.createElement("i");
    icon.className = "fa-solid fa-xmark";
    icon.setAttribute("aria-hidden", "true");

    button.appendChild(icon);
    button.addEventListener("click", () => removeToast(element));

    return button;
  }

  function createProgress(duration) {
    const progress = document.createElement("div");
    progress.className = "toast__progress";
    progress.setAttribute("aria-hidden", "true");

    if (duration > 0) {
      progress.style.setProperty("--toast-duration", `${duration}ms`);
    } else {
      progress.hidden = true;
    }

    return progress;
  }

  function show(type, message, options = {}) {
    const normalizedType = TYPE_CONFIG[type] ? type : "info";
    const config = TYPE_CONFIG[normalizedType];

    if (
      message === undefined ||
      message === null ||
      String(message).trim() === ""
    ) {
      console.warn("[toast] Uma mensagem válida deve ser informada.");
      return null;
    }

    const container = getContainer();
    limitVisibleToasts(container);

    const duration = Number.isFinite(Number(options.duration))
      ? Math.max(0, Number(options.duration))
      : DEFAULT_DURATION;

    const title = options.title || config.title;
    const closable = options.closable !== false;

    const element = document.createElement("div");
    element.className = `toast toast--${normalizedType}`;
    element.setAttribute(
      "role",
      normalizedType === "error" ? "alert" : "status",
    );
    element.setAttribute(
      "aria-live",
      normalizedType === "error" ? "assertive" : "polite",
    );

    element.appendChild(createIcon(config.icon));
    element.appendChild(createContent(title, message));

    if (closable) {
      element.appendChild(createCloseButton(element));
    }

    element.appendChild(createProgress(duration));
    container.appendChild(element);

    if (duration > 0) {
      element._toastTimer = setTimeout(() => {
        removeToast(element);
      }, duration);
    }

    return element;
  }

  function clear() {
    const container = document.getElementById("toast-container");

    if (!container) {
      return;
    }

    container.querySelectorAll(".toast").forEach((element) => {
      removeToast(element, true);
    });
  }

  window.toast = {
    __bibliotecaToast: true,

    show,

    success(message, options) {
      return show("success", message, options);
    },

    error(message, options) {
      return show("error", message, options);
    },

    warning(message, options) {
      return show("warning", message, options);
    },

    info(message, options) {
      return show("info", message, options);
    },

    clear,
  };
})();
