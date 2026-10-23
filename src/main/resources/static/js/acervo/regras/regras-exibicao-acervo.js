const ROTULOS_TIPO = Object.freeze({
  LIVRO: "Livro",
  JORNAL: "Jornal",
  REVISTA: "Revista",
  ARTIGO: "Artigo",
});

function normalizarTexto(valor) {
  if (valor === null || valor === undefined) return "";
  return String(valor).trim();
}

function formatarTipoObra(tipo) {
  const valor = normalizarTexto(tipo);
  return ROTULOS_TIPO[valor.toUpperCase()] || valor || "Material";
}

function normalizarNumeroEdicao(edicao) {
  return normalizarTexto(edicao)
    .replace(/^edi(?:ç|c)(?:ão|ao)\s*:?\s*/iu, "")
    .replace(/\s*edi(?:ç|c)(?:ão|ao)$/iu, "")
    .trim();
}

function normalizarNumeroVolume(volume) {
  return normalizarTexto(volume)
    .replace(/^vol(?:ume)?\.?\s*:?\s*/iu, "")
    .trim();
}

function montarIdentificadorEdicao({ edicao, volume } = {}) {
  const partes = [];
  const numeroEdicao = normalizarNumeroEdicao(edicao);
  const numeroVolume = normalizarNumeroVolume(volume);

  if (numeroEdicao) partes.push(`Edição: ${numeroEdicao}`);
  if (numeroVolume) partes.push(`Vol. ${numeroVolume}`);

  return partes.join(" · ");
}

function listarDadosPrincipais(obra = {}) {
  return [
    { campo: "tipo", valor: formatarTipoObra(obra.tipo) },
    { campo: "ano", valor: normalizarTexto(obra.anoPublicacao) },
    { campo: "isbn", valor: normalizarTexto(obra.isbn) },
    {
      campo: "paginas",
      valor: normalizarTexto(obra.quantidadePaginas),
    },
    { campo: "cdu", valor: normalizarTexto(obra.codigoCdu) },
  ].filter((dado) => dado.valor);
}

function listarDetalhesEdicao(obra = {}) {
  return [
    { campo: "edicao", valor: normalizarNumeroEdicao(obra.edicao) },
    { campo: "volume", valor: normalizarNumeroVolume(obra.volume) },
    { campo: "editora", valor: normalizarTexto(obra.editora) },
    { campo: "idioma", valor: normalizarTexto(obra.idioma) },
  ].filter((detalhe) => detalhe.valor);
}

export {
  formatarTipoObra,
  listarDadosPrincipais,
  listarDetalhesEdicao,
  montarIdentificadorEdicao,
  normalizarNumeroEdicao,
  normalizarNumeroVolume,
  normalizarTexto,
};
