import { obterIniciais } from "../utilitarios/textos.js";

/** Reutiliza o mesmo fallback sem depender do tema ou do menu da biblioteca. */
export function configurarAvatares(raiz, aoFalhar = () => {}) {
  raiz.querySelectorAll("[data-profile-avatar]").forEach((avatar) => {
    const imagem = avatar.querySelector("[data-avatar-image]");
    const iniciais = avatar.querySelector("[data-avatar-initials]");
    if (!imagem || !iniciais) return;

    if (avatar.dataset.avatarName) {
      iniciais.textContent = obterIniciais(avatar.dataset.avatarName, "U");
    }

    const exibirIniciais = (falhou = false) => {
      imagem.hidden = true;
      iniciais.hidden = false;
      if (falhou) aoFalhar(imagem);
    };
    const exibirImagem = () => {
      imagem.hidden = false;
      iniciais.hidden = true;
    };

    imagem.addEventListener("load", exibirImagem);
    imagem.addEventListener("error", () => exibirIniciais(true));
    if (!imagem.getAttribute("src")) exibirIniciais();
    else if (imagem.complete) {
      if (imagem.naturalWidth > 0) exibirImagem();
      else exibirIniciais(true);
    }
  });
}
