import { iniciarAtualizacaoNotificacoes } from "./atualizacao-notificacoes.js";
import { criarApresentacaoNotificacoes } from "./apresentacao-notificacoes.js";
import { toast } from "../../compartilhado/componentes/toast.js";
import {
  contarNotificacoesNaoLidas,
  excluirNotificacao,
  listarNotificacoes,
  marcarNotificacaoComoLida,
  marcarTodasNotificacoesComoLidas,
} from "../api/api-notificacoes.js";
import {
  contarNaoLidas,
  destinoSeguro,
  marcarTodasComoLidas,
} from "../regras/regras-notificacoes.js";

"use strict";

  /*
   * Central de notificações compartilhada.
   * Mantém lista e contador locais, sincroniza ações com a API e faz polling
   * leve somente do contador; a lista completa é renovada quando necessário.
   */

  const FULL_REFRESH_INTERVAL_MS = 30_000;
  const COUNT_POLL_INTERVAL_MS = 30_000;
  const centrosInicializados = new WeakSet();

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

    if (centrosInicializados.has(center)) return;
    centrosInicializados.add(center);

    let notifications = [];
    let unreadCount = 0;
    let loading = false;
    let countLoading = false;
    let lastLoadAt = 0;
    let revisao = 0;
    let alteracoesPendentes = 0;
    let consultaContador = 0;

    function iniciarAlteracao() {
      alteracoesPendentes++;
      revisao++;
    }

    function concluirAlteracao() {
      alteracoesPendentes--;
      revisao++;
    }

    const { renderNotifications, renderLoading, renderError } = criarApresentacaoNotificacoes(list, {
      onOpen: openNotification,
      onDelete: deleteNotification,
      onRetry: () => loadNotifications({ showLoading: true }),
    });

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

    async function loadNotifications({ showLoading = false } = {}) {
      // Não aplicar leituras iniciadas antes de uma alteração local.
      if (loading || alteracoesPendentes > 0) {
        return;
      }

      loading = true;
      const revisaoDaConsulta = revisao;
      const contadorDaConsulta = ++consultaContador;

      if (showLoading) {
        renderLoading();
      }

      try {
        const [lista, quantidade] = await Promise.all([
          listarNotificacoes(),
          contarNotificacoesNaoLidas().catch(() => null),
        ]);

        if (revisaoDaConsulta !== revisao) return;
        notifications = lista;

        if (!Array.isArray(notifications)) {
          notifications = [];
        }

        const previousCount = unreadCount;

        if (contadorDaConsulta === consultaContador) {
          unreadCount = quantidade ?? contarNaoLidas(notifications);
        }

        lastLoadAt = Date.now();

        updateBadge(previousCount);
        updateSummary();
        renderNotifications(notifications);
      } catch (error) {
        if (revisaoDaConsulta !== revisao) return;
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
      if (countLoading || loading || alteracoesPendentes > 0 || document.hidden) {
        return;
      }

      countLoading = true;
      const revisaoDaConsulta = revisao;
      const contadorDaConsulta = ++consultaContador;

      try {
        const previousCount = unreadCount;
        const nextCount = await contarNotificacoesNaoLidas();
        if (revisaoDaConsulta !== revisao || contadorDaConsulta !== consultaContador) return;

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
        iniciarAlteracao();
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
        } finally {
          concluirAlteracao();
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
      iniciarAlteracao();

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
        renderNotifications(notifications);
      } catch (error) {
        button.disabled = false;

        console.error(
          "[notificacoes] Não foi possível excluir a notificação.",
          error,
        );

        toast.error("Não foi possível excluir a notificação.");
      } finally {
        concluirAlteracao();
      }
    }

    async function markAllAsRead() {
      if (readAllButton.disabled || unreadCount <= 0) {
        return;
      }

      readAllButton.disabled = true;
      iniciarAlteracao();

      try {
        await marcarTodasNotificacoesComoLidas();

        notifications = marcarTodasComoLidas(notifications);

        const previousCount = unreadCount;
        unreadCount = 0;

        updateBadge(previousCount);
        updateSummary();
        renderNotifications(notifications);
      } catch (error) {
        console.error(
          "[notificacoes] Não foi possível marcar todas como lidas.",
          error,
        );

        updateSummary();

        toast.error(
          "Não foi possível marcar todas as notificações como lidas.",
        );
      } finally {
        concluirAlteracao();
      }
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

    loadNotifications({ showLoading: true });
    iniciarAtualizacaoNotificacoes(refreshUnreadCount, COUNT_POLL_INTERVAL_MS);
  }

export { iniciarNotificacoes };
