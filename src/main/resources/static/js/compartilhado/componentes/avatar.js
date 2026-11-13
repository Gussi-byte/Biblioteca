import { obterIniciais } from "../utilitarios/textos.js";

const estados = new WeakMap();

function configurarAvatar(avatar, aoFalhar) {
  const existente = estados.get(avatar);
  if (existente) {
    if (aoFalhar) existente.aoFalhar = aoFalhar;
    return existente;
  }
  const imagem = avatar.querySelector("[data-avatar-image]");
  const iniciais = avatar.querySelector("[data-avatar-initials]");
  if (!imagem || !iniciais) return null;
  const estado = { imagem, iniciais, aoFalhar };
  estado.exibirIniciais = (falhou = false) => {
    imagem.hidden = true;
    iniciais.hidden = false;
    if (falhou) estado.aoFalhar?.(imagem);
  };
  estado.exibirImagem = () => {
    imagem.hidden = false;
    iniciais.hidden = true;
  };
  imagem.addEventListener("load", estado.exibirImagem);
  imagem.addEventListener("error", () => estado.exibirIniciais(true));
  estados.set(avatar, estado);
  return estado;
}

function sincronizarImagem(estado) {
  if (!estado.imagem.getAttribute("src")) estado.exibirIniciais();
  else if (estado.imagem.complete) {
    if (estado.imagem.naturalWidth > 0) estado.exibirImagem();
    else estado.exibirIniciais(true);
  }
}

/** Reutiliza o mesmo fallback sem depender do tema ou do menu da biblioteca. */
export function configurarAvatares(raiz, aoFalhar = () => {}) {
  raiz.querySelectorAll("[data-profile-avatar]").forEach((avatar) => {
    const estado = configurarAvatar(avatar, aoFalhar);
    if (!estado) return;
    if (avatar.dataset.avatarName) {
      estado.iniciais.textContent = obterIniciais(avatar.dataset.avatarName, "U");
    }
    sincronizarImagem(estado);
  });
}

/** Atualiza a foto após edição usando os mesmos listeners e fallback da navbar. */
export function atualizarAvatar(avatar, url, nome) {
  const estado = configurarAvatar(avatar);
  if (!estado) return;
  avatar.dataset.avatarName = nome || "";
  estado.iniciais.textContent = obterIniciais(nome, "U");
  estado.exibirIniciais();
  if (url) estado.imagem.setAttribute("src", url);
  else estado.imagem.removeAttribute("src");
  sincronizarImagem(estado);
}
