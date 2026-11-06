import { configurarCarrosselHero } from "./carrossel-hero.js";

export function rotuloDetalhes(expandido) {
  return expandido ? "Recolher" : "Expandir";
}

function configurarDetalhes(cartao) {
  const botao = cartao.querySelector("[data-library-expand]");
  const detalhes = cartao.querySelector("[data-library-details]");
  const rotulo = botao?.querySelector("[data-expand-label]");

  if (!botao || !detalhes || !rotulo) {
    return;
  }

  botao.addEventListener("click", () => {
    const expandido = botao.getAttribute("aria-expanded") !== "true";
    botao.setAttribute("aria-expanded", String(expandido));
    detalhes.hidden = !expandido;
    rotulo.textContent = rotuloDetalhes(expandido);
  });
}

function iniciarPortal() {
  configurarCarrosselHero(document.querySelector("[data-hero-carousel]"));

  const cartoes = [...document.querySelectorAll("[data-library-card]")];

  cartoes.forEach(configurarDetalhes);
}

if (typeof document !== "undefined") {
  iniciarPortal();
}
