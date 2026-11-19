export function iniciarExibicaoGaleria(raiz) {
  const grade = raiz.querySelector("[data-gallery-grid]");
  if (!grade) return;
  const botao = raiz.querySelector("[data-gallery-layout-toggle]");
  if (!botao) return;
  const alterar = (modo) => {
    grade.dataset.layout = modo === "compacto" ? "compacto" : "completo";
    const compacto = grade.dataset.layout === "compacto";
    botao.setAttribute("aria-checked", String(compacto));
    botao.title = compacto ? "Usar exibição completa" : "Usar exibição compacta";
  };
  botao.addEventListener("click", () => alterar(grade.dataset.layout === "compacto" ? "completo" : "compacto"));
  alterar("completo");
}
