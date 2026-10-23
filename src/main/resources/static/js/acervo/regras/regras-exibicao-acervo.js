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

function montarIdentificadorEdicao({ edicao, volume } = {}) {
  const partes = [];
  const numeroEdicao = normalizarTexto(edicao);
  const numeroVolume = normalizarTexto(volume);

  if (numeroEdicao) partes.push(`Edição: ${numeroEdicao}`);
  if (numeroVolume) partes.push(`Volume: ${numeroVolume}`);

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
    { campo: "edicao", valor: normalizarTexto(obra.edicao) },
    { campo: "volume", valor: normalizarTexto(obra.volume) },
    { campo: "idioma", valor: normalizarTexto(obra.idioma) },
  ].filter((detalhe) => detalhe.valor);
}

export {
  formatarTipoObra,
  listarDadosPrincipais,
  listarDetalhesEdicao,
  montarIdentificadorEdicao,
  normalizarTexto,
};
