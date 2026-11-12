import { configurarAvatares } from "../../compartilhado/componentes/avatar.js";
import { iniciarEditorAvatar } from "../../usuario/componentes/editor-avatar.js";

export function iniciarPerfilPortal(raiz) {
  const perfil = raiz.querySelector("[data-portal-profile]");
  if (!perfil) return;
  configurarAvatares(perfil);
  const gatilho = perfil.querySelector("summary");
  if (typeof document !== "undefined" && raiz.querySelector("#profileAvatarButton")) iniciarEditorAvatar();

  raiz.addEventListener("click", (evento) => {
    // O editor restaura o painel/foco ao fechar; seu clique não é uma saída da conta.
    if (evento.target.closest?.("#avatarCropModal")) return;
    if (!perfil.contains(evento.target)) perfil.open = false;
  });
  raiz.addEventListener("keydown", (evento) => {
    if (evento.key === "Escape" && perfil.open) {
      perfil.open = false;
      gatilho.focus();
    }
  });
  perfil.addEventListener("focusout", (evento) => {
    if (!perfil.contains(evento.relatedTarget)) perfil.open = false;
  });
}
