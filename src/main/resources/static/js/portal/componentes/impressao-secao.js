/** Imprime uma seção e remove o estado temporário ao concluir ou falhar. */
export function imprimirSecao(raiz, { classePagina, classeSecao }, ambiente = window) {
  const corpo = raiz.ownerDocument.body;
  const limpar = () => {
    corpo.classList.remove(classePagina);
    raiz.classList.remove(classeSecao);
    ambiente.removeEventListener('afterprint', limpar);
  };
  corpo.classList.add(classePagina);
  raiz.classList.add(classeSecao);
  ambiente.addEventListener('afterprint', limpar, { once: true });
  try { ambiente.print(); } catch (erro) { limpar(); throw erro; }
}
