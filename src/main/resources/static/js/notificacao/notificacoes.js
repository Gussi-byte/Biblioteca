import { iniciarNotificacoes } from "./componentes/painel-notificacoes.js";

if (document.readyState === "loading") {
  document.addEventListener("DOMContentLoaded", iniciarNotificacoes);
} else {
  iniciarNotificacoes();
}
