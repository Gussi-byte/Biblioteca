// Renderiza a caixa sem consultar a rede, manter polling ou executar comandos.
export function criarApresentacaoNotificacoes(list, { onOpen, onDelete, onRetry }) {
  const document = list.ownerDocument;
  function formatDate(value) {
    if (!value) {
      return "";
    }

    const date = new Date(value);

    if (Number.isNaN(date.getTime())) {
      return "";
    }

    return new Intl.DateTimeFormat("pt-BR", {
      day: "2-digit",
      month: "short",
      hour: "2-digit",
      minute: "2-digit",
    })
      .format(date)
      .replace(",", " •");
  }

  function iconFor(type) {
    switch (type) {
      case "RESERVA_APROVADA":
        return "fa-bookmark";

      case "RESERVA_REJEITADA":
        return "fa-circle-xmark";

      case "RESERVA_EXPIRANDO":
        return "fa-hourglass-half";

      case "EMPRESTIMO_REALIZADO":
        return "fa-book-open-reader";

      case "EMPRESTIMO_VENCENDO":
        return "fa-clock";

      case "AVISO_ADMINISTRATIVO":
        return "fa-message";

      default:
        return "fa-bell";
    }
  }

  function createState({
    icon = "fa-bell-slash",
    title,
    message,
    retry = false,
  }) {
    const state = document.createElement("div");
    state.className = "notification-state";

    const iconElement = document.createElement("i");
    iconElement.className = `fa-solid ${icon}`;
    iconElement.setAttribute("aria-hidden", "true");

    const titleElement = document.createElement("strong");
    titleElement.textContent = title;

    const messageElement = document.createElement("span");
    messageElement.textContent = message;

    state.append(iconElement, titleElement, messageElement);

    if (retry) {
      const retryButton = document.createElement("button");
      retryButton.type = "button";
      retryButton.className = "notification-retry";
      retryButton.textContent = "Tentar novamente";
      retryButton.addEventListener("click", () => {
        onRetry();
      });

      state.appendChild(retryButton);
    }

    return state;
  }

  function createNotificationItem(notification) {
    const item = document.createElement("article");
    item.className = "notification-item";
    item.dataset.notificationId = String(notification.id);

    if (!notification.lida) {
      item.classList.add("notification-item--unread");
    }

    const openButton = document.createElement("button");
    openButton.type = "button";
    openButton.className = "notification-item__open";
    openButton.setAttribute(
      "aria-label",
      `Abrir notificação: ${notification.titulo || "Notificação"}`,
    );

    const iconWrapper = document.createElement("span");
    iconWrapper.className = "notification-item__icon";
    iconWrapper.setAttribute("aria-hidden", "true");

    const icon = document.createElement("i");
    icon.className = `fa-solid ${iconFor(notification.tipo)}`;
    iconWrapper.appendChild(icon);

    const content = document.createElement("span");
    content.className = "notification-item__content";

    const titleRow = document.createElement("span");
    titleRow.className = "notification-item__title-row";

    const title = document.createElement("span");
    title.className = "notification-item__title";
    title.textContent = notification.titulo || "Notificação";
    titleRow.appendChild(title);

    if (!notification.lida) {
      const dot = document.createElement("span");
      dot.className = "notification-item__dot";
      dot.setAttribute("aria-label", "Não lida");
      titleRow.appendChild(dot);
    }

    const message = document.createElement("span");
    message.className = "notification-item__message";
    message.textContent = notification.mensagem || "";

    const time = document.createElement("span");
    time.className = "notification-item__time";
    time.textContent = formatDate(notification.criadoEm);

    content.append(titleRow, message);

    if (time.textContent) {
      content.appendChild(time);
    }

    openButton.append(iconWrapper, content);

    const deleteButton = document.createElement("button");
    deleteButton.type = "button";
    deleteButton.className = "notification-item__delete";
    deleteButton.title = "Excluir notificação";
    deleteButton.setAttribute(
      "aria-label",
      `Excluir notificação: ${notification.titulo || "Notificação"}`,
    );

    const deleteIcon = document.createElement("i");
    deleteIcon.className = "fa-regular fa-trash-can";
    deleteIcon.setAttribute("aria-hidden", "true");
    deleteButton.appendChild(deleteIcon);

    openButton.addEventListener("click", () => {
      onOpen(notification, openButton);
    });

    deleteButton.addEventListener("click", () => {
      onDelete(notification, deleteButton);
    });

    item.append(openButton, deleteButton);

    return item;
  }

  function renderNotifications(notifications) {
    // A lista é recriada a partir do estado local para evitar itens duplicados.
    list.replaceChildren();
    list.setAttribute("aria-busy", "false");

    if (notifications.length === 0) {
      list.appendChild(
        createState({
          title: "Nenhuma notificação",
          message:
            "Quando houver novidades da biblioteca, elas aparecerão aqui.",
        }),
      );
      return;
    }

    const fragment = document.createDocumentFragment();

    notifications.forEach((notification) => {
      fragment.appendChild(createNotificationItem(notification));
    });

    list.appendChild(fragment);
  }

  function renderLoading() {
    list.setAttribute("aria-busy", "true");
    list.replaceChildren(
      createState({
        icon: "fa-spinner fa-spin",
        title: "Carregando notificações",
        message: "Buscando as novidades da sua conta.",
      }),
    );
  }

  function renderError() {
    list.setAttribute("aria-busy", "false");
    list.replaceChildren(
      createState({
        icon: "fa-triangle-exclamation",
        title: "Não foi possível carregar",
        message: "Verifique sua conexão e tente novamente.",
        retry: true,
      }),
    );
  }

  return { renderNotifications, renderLoading, renderError };
}
