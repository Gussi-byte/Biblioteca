/** Dados institucionais entram apenas como texto, sem interpolação de HTML. */
export function desenharBibliotecas(lista, itens) {
  const doc = lista.ownerDocument;
  const fragmento = doc.createDocumentFragment();
  const texto = (tag, conteudo, classe) => {
    const elemento = doc.createElement(tag);
    elemento.textContent = conteudo;
    if (classe) elemento.className = classe;
    return elemento;
  };
  for (const item of itens) {
    const card = texto('article', '', 'admin-libraries__card');
    const topo = texto('div', '', 'admin-libraries__card-heading');
    const icone = texto('i', '', 'fa-solid fa-building-columns');
    icone.setAttribute('aria-hidden', 'true');
    topo.append(icone, texto('h4', item.nome));
    const tags = texto('div', '', 'admin-libraries__tags');
    tags.setAttribute('aria-label', 'Visibilidade e situação');
    tags.append(texto('span', item.visibilidade === 'PUBLICA' ? 'Pública' : 'Privada'),
      texto('span', item.ativa ? 'Ativa' : 'Inativa'));
    card.append(tags, topo, texto('p', [item.cidade, item.pais].filter(Boolean).join(' · ') || 'Localização não informada'));
    fragmento.append(card);
  }
  lista.replaceChildren(fragmento);
}
