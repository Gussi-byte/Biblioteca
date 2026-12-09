/** Move a mesma prévia para Apresentação no celular, preservando dados e foco. */
export function iniciarPreviaResponsiva(raiz, secoes) {
  const previa = raiz.querySelector("[data-create-preview]");
  const secao = raiz.querySelector("[data-create-preview-section]");
  const destino = secao.querySelector("[data-preview-mobile]");
  const ancora = document.createComment("Posição da prévia no desktop");
  previa.before(ancora);
  const celular = window.matchMedia("(max-width: 40rem)");
  let revisao = 0;

  async function posicionar() {
    const atual = ++revisao;
    const ativo = document.activeElement;
    const focoNaPrevia = previa.contains(ativo);
    const focoNoResumo = secao.querySelector(":scope > summary") === ativo;
    if (celular.matches) destino.append(previa);
    else ancora.after(previa);
    // O resumo só é ocultado após capturar o foco, antes de restaurá-lo na prévia.
    secao.hidden = !celular.matches;
    if (focoNaPrevia) {
      if (celular.matches && !(await secoes.abrir(secao))) return;
      if (atual === revisao) ativo.focus({ preventScroll: true });
    } else if (!celular.matches && focoNoResumo) {
      previa.querySelector("#preview-title").focus({ preventScroll: true });
    }
  }

  celular.addEventListener("change", posicionar);
  window.addEventListener("pagehide", evento => {
    revisao++;
    if (!evento.persisted) celular.removeEventListener("change", posicionar);
  });
  posicionar();
}
