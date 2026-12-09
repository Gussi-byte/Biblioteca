/** Move os mesmos controles: preserva valores e listeners ao alternar o viewport. */
export function iniciarFiltrosResponsivos(raiz, janela = window) {
  const campos = raiz.querySelector("[data-gallery-advanced]");
  const dialogo = raiz.querySelector("[data-gallery-filter-dialog]");
  const abrir = raiz.querySelector("[data-gallery-filter-open]");
  if (!campos || !dialogo || !abrir) return;
  const busca = raiz.querySelector("[data-gallery-term]");
  const placeholder = busca?.getAttribute("placeholder") ?? "";
  const origem = campos.parentElement;
  const destino = dialogo.querySelector("[data-gallery-filter-content]");
  const mobile = janela.matchMedia("(max-width: 40rem)");
  const fechar = () => { if (dialogo.open) dialogo.close(); };
  const ajustar = () => {
    if (!mobile.matches) fechar();
    (mobile.matches ? destino : origem).append(campos);
    origem.hidden = mobile.matches;
    abrir.hidden = !mobile.matches;
    if (busca) busca.placeholder = mobile.matches
      ? busca.dataset.galleryMobilePlaceholder || placeholder : placeholder;
  };
  abrir.addEventListener("click", () => {
    if (!mobile.matches) return;
    dialogo.showModal();
    abrir.setAttribute("aria-expanded", "true");
  });
  dialogo.querySelectorAll("[data-gallery-filter-close]")
    .forEach((botao) => botao.addEventListener("click", fechar));
  dialogo.addEventListener("click", (evento) => {
    if (evento.target !== dialogo) return;
    const rect = dialogo.getBoundingClientRect();
    if (evento.clientX < rect.left || evento.clientX > rect.right
        || evento.clientY < rect.top || evento.clientY > rect.bottom) fechar();
  });
  dialogo.addEventListener("close", () => {
    abrir.setAttribute("aria-expanded", "false");
    if (mobile.matches) abrir.focus();
  });
  mobile.addEventListener("change", ajustar);
  ajustar();
}
