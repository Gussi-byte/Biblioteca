function deveExibirLoaderParaLink(hrefDeclarado, paginaAtual) {
  const href = String(hrefDeclarado ?? "").trim();
  if (!href || href === "#" || href.startsWith("#")) return false;
  if (href.toLocaleLowerCase().startsWith("javascript:")) return false;

  const atual = new URL(paginaAtual);
  const destino = new URL(href, atual);
  if (destino.origin !== atual.origin) return false;
  if (
    destino.pathname === atual.pathname
    && destino.search === atual.search
    && destino.hash
  ) return false;
  return true;
}

export { deveExibirLoaderParaLink };
