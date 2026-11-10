import { configurarAvatares } from "../../compartilhado/componentes/avatar.js";

/** Dialog nativo fornece foco contido e fechamento por Escape no mobile. */
export function iniciarMenuPortal(raiz, janela = window) {
  const menu = raiz.querySelector("[data-portal-menu]");
  const botao = raiz.querySelector("[data-portal-menu-toggle]");
  if (!menu || !botao) return;

  const desktop = janela.matchMedia("(min-width: 42.501rem)");
  const perfil = raiz.querySelector("[data-portal-profile]");
  let abrirPerfilAoFechar = false;
  configurarAvatares(menu);
  const fechar = () => { if (menu.open) menu.close(); };
  botao.addEventListener("click", () => {
    if (desktop.matches) return;
    if (perfil) perfil.open = false;
    menu.showModal();
    botao.setAttribute("aria-expanded", "true");
    raiz.body.classList.add("portal-menu-open");
  });
  menu.querySelector("[data-portal-menu-close]").addEventListener("click", fechar);
  menu.querySelector("[data-portal-account]")?.addEventListener("click", () => {
    abrirPerfilAoFechar = true;
    fechar();
  });
  menu.addEventListener("click", (evento) => {
    if (evento.target === menu || evento.target.closest("a")) fechar();
  });
  menu.addEventListener("close", () => {
    botao.setAttribute("aria-expanded", "false");
    raiz.body.classList.remove("portal-menu-open");
    // O navegador restaura o foco do dialog; não focar um botão oculto no desktop.
    if (abrirPerfilAoFechar && perfil) {
      perfil.open = true;
      perfil.querySelector("summary").focus();
    } else if (!desktop.matches) botao.focus();
    abrirPerfilAoFechar = false;
  });
  desktop.addEventListener("change", () => { if (desktop.matches) fechar(); });
}
