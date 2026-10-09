import { toast } from "./toast.js";
import {
  contarNotificacoesNaoLidas,
  excluirNotificacao,
  listarNotificacoes,
  marcarNotificacaoComoLida,
  marcarTodasNotificacoesComoLidas,
} from "../funcionalidades/notificacoes/api-notificacoes.js";
import {
  contarNaoLidas,
  destinoSeguro,
  marcarTodasComoLidas,
} from "../funcionalidades/notificacoes/regras-notificacoes.js";

(() => {
  "use strict";

  /*
   * Central de notificações compartilhada.
   * Mantém lista e contador locais, sincroniza ações com a API e faz polling
   * leve somente do contador; a lista completa é renovada quando necessário.
   */

  const FULL_REFRESH_INTERVAL_MS = 30_000;
  const COUNT_POLL_INTERVAL_MS = 30_000;

  function iniciarNotificacoes() {
    const center = document.querySelector("[data-notification-center]");

    if (!center) {
      return;
    }

    const trigger = center.querySelector("[data-notification-trigger]");
    const badge = center.querySelector("[data-notification-badge]");
    const panel = center.querySelector("[data-notification-panel]");
    const summary = center.querySelector("[data-notification-summary]");
    const list = center.querySelector("[data-notification-list]");
    const readAllButton = center.querySelector("[data-notification-read-all]");

    if (
      !trigger ||
      !badge ||
      !panel ||
      !summary ||
      !list ||
      !readAllButton
    ) {
      console.warn(
        "[notificacoes] Estrutura do componente de notificações incompleta.",
      );
      return;
    }

    let notifications = [];
    let unreadCount = 0;
    let loading = false;
    let countLoading = false;
    let lastLoadAt = 0;
    let pollTimer = null;

    function isOpen() {
      return !panel.hidden;
    }

    function setOpen(open) {
      panel.hidden = !open;
      trigger.setAttribute("aria-expanded", String(open));

      if (open && Date.now() - lastLoadAt > FULL_REFRESH_INTERVAL_MS) {
        loadNotifications({ showLoading: notifications.length === 0 });
      }
    }

    function pulseBell() {
      trigger.classList.remove("notification-button--pulse");

      requestAnimationFrame(() => {
        trigger.classList.add("notification-button--pulse");
      });

      window.setTimeout(() => {
        trigger.classList.remove("notification-button--pulse");
      }, 900);
    }

    function updateBadge(previousCount = unreadCount) {
      // Além do número, sincroniza rótulo acessível e anima apenas novas chegadas.
      const quantity = Math.max(0, Number(unreadCount) || 0);

      trigger.classList.toggle(
        "notification-button--has-unread",
        quantity > 0,
      );

      if (quantity === 0) {
        badge.hidden = true;
        badge.textContent = "0";
        badge.setAttribute("aria-hidden", "true");
        trigger.setAttribute("aria-label", "Notificações");
        return;
      }

      badge.hidden = false;
      badge.textContent = quantity > 99 ? "99+" : String(quantity);
      badge.setAttribute("aria-hidden", "true");

      trigger.setAttribute(
        "aria-label",
        quantity === 1
          ? "Notificações, 1 não lida"
          : `Notificações, ${quantity} não lidas`,
      );

      if (quantity > previousCount) {
        pulseBell();
      }
    }

    function updateSummary() {
      if (unreadCount <= 0) {
        summary.textContent = "Tudo em dia";
        readAllButton.disabled = true;
        return;
      }

      summary.textContent =
        unreadCount === 1
          ? "1 notificação não lida"
          : `${unreadCount} notificações não lidas`;

      readAllButton.disabled = false;
    }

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
          loadNotifications({ showLoading: true });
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
        openNotification(notification, openButton);
      });

      deleteButton.addEventListener("click", () => {
        deleteNotification(notification, deleteButton);
      });

      item.append(openButton, deleteButton);

      return item;
    }

    function renderNotifications() {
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

    async function loadNotifications({ showLoading = false } = {}) {
      // Uma trava impede respostas fora de ordem quando abertura e polling coincidem.
      if (loading) {
        return;
      }

      loading = true;

      if (showLoading) {
        renderLoading();
      }

      try {
        const [lista, quantidade] = await Promise.all([
          listarNotificacoes(),
          contarNotificacoesNaoLidas().catch(() => null),
        ]);

        notifications = lista;

        if (!Array.isArray(notifications)) {
          notifications = [];
        }

        const previousCount = unreadCount;

        unreadCount = quantidade ?? contarNaoLidas(notifications);

        lastLoadAt = Date.now();

        updateBadge(previousCount);
        updateSummary();
        renderNotifications();
      } catch (error) {
        console.error("[notificacoes] Falha ao carregar notificações.", error);

        if (notifications.length === 0) {
          renderError();
        }
      } finally {
        loading = false;
      }
    }

    async function refreshUnreadCount() {
      // O polling do contador transfere menos dados enquanto o painel está fechado.
      if (countLoading || document.hidden) {
        return;
      }

      countLoading = true;

      try {
        const previousCount = unreadCount;
        const nextCount = await contarNotificacoesNaoLidas();

        unreadCount = nextCount;

        updateBadge(previousCount);
        updateSummary();

        if (isOpen() && nextCount !== previousCount) {
          await loadNotifications();
        }
      } catch (error) {
        console.debug(
          "[notificacoes] Não foi possível atualizar o contador agora.",
          error,
        );
      } finally {
        countLoading = false;
      }
    }

    async function openNotification(notification, button) {
      // Marca como lida antes de navegar, mantendo o badge coerente na próxima tela.
      if (!notification) {
        return;
      }

      if (button) {
        button.disabled = true;
      }

      if (!notification.lida) {
        try {
          const updated = await marcarNotificacaoComoLida(notification.id);

          notifications = notifications.map((current) =>
            current.id === updated.id ? updated : current,
          );

          const previousCount = unreadCount;
          unreadCount = Math.max(0, unreadCount - 1);

          updateBadge(previousCount);
          updateSummary();
        } catch (error) {
          console.error(
            "[notificacoes] Não foi possível marcar a notificação como lida.",
            error,
          );
        }
      }

      window.location.assign(destinoSeguro(notification.link));
    }

    async function deleteNotification(notification, button) {
      // Remove localmente apenas depois que o servidor confirma a propriedade/ação.
      if (!notification || !notification.id) {
        return;
      }

      button.disabled = true;

      try {
        await excluirNotificacao(notification.id);

        notifications = notifications.filter(
          (current) => current.id !== notification.id,
        );

        const previousCount = unreadCount;

        if (!notification.lida) {
          unreadCount = Math.max(0, unreadCount - 1);
        }

        updateBadge(previousCount);
        updateSummary();
        renderNotifications();
      } catch (error) {
        button.disabled = false;

        console.error(
          "[notificacoes] Não foi possível excluir a notificação.",
          error,
        );

        toast.error("Não foi possível excluir a notificação.");
      }
    }

    async function markAllAsRead() {
      if (readAllButton.disabled || unreadCount <= 0) {
        return;
      }

      readAllButton.disabled = true;

      try {
        await marcarTodasNotificacoesComoLidas();

        notifications = marcarTodasComoLidas(notifications);

        const previousCount = unreadCount;
        unreadCount = 0;

        updateBadge(previousCount);
        updateSummary();
        renderNotifications();
      } catch (error) {
        console.error(
          "[notificacoes] Não foi possível marcar todas como lidas.",
          error,
        );

        updateSummary();

        toast.error(
          "Não foi possível marcar todas as notificações como lidas.",
        );
      }
    }

    function startPolling() {
      // A aba oculta não precisa gerar consultas; visibilitychange retoma depois.
      if (pollTimer !== null) {
        window.clearInterval(pollTimer);
      }

      pollTimer = window.setInterval(
        refreshUnreadCount,
        COUNT_POLL_INTERVAL_MS,
      );
    }

    trigger.addEventListener("click", () => {
      setOpen(!isOpen());
    });

    readAllButton.addEventListener("click", markAllAsRead);

    document.addEventListener("click", (event) => {
      if (isOpen() && !center.contains(event.target)) {
        setOpen(false);
      }
    });

    document.addEventListener("keydown", (event) => {
      if (event.key !== "Escape" || !isOpen()) {
        return;
      }

      setOpen(false);
      trigger.focus();
    });

    document.addEventListener("visibilitychange", () => {
      if (!document.hidden) {
        refreshUnreadCount();
      }
    });

    loadNotifications({ showLoading: true });
    startPolling();
  }

  if (document.readyState === "loading") {
    document.addEventListener("DOMContentLoaded", iniciarNotificacoes);
  } else {
    iniciarNotificacoes();
  }
})();
