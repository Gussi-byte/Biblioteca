export function iniciarExibicaoGaleria(raiz) {
  const grade = raiz.querySelector("[data-gallery-grid]");
  if (!grade) return;
  const botoes = [...raiz.querySelectorAll("[data-gallery-layout]")];
  const alterar = (modo) => {
    grade.dataset.layout = modo === "compacto" ? "compacto" : "completo";
    botoes.forEach((botao) => botao.setAttribute("aria-pressed",
      String(botao.dataset.galleryLayout === grade.dataset.layout)));
  };
  botoes.forEach((botao) => botao.addEventListener("click", () => alterar(botao.dataset.galleryLayout)));
  alterar("completo");
}
