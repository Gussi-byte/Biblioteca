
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

function normalizarModoVisualizacao(modo) {
  const modoNormalizado = normalizarTexto(modo).toLowerCase();
  return ["lista", "compacta", "grade"].includes(modoNormalizado)
    ? modoNormalizado
    : "lista";
}


function contarFiltrosAtivos(filtros = {}) {
  const tipos = Array.isArray(filtros.tipos) ? filtros.tipos.length : 0;
  const periodos = Array.isArray(filtros.periodos)
    ? filtros.periodos.length
    : 0;
  const categorias = Array.isArray(filtros.categorias)
    ? filtros.categorias.length
    : 0;

  return tipos + periodos + categorias;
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

function listarPaginasVisiveis(paginaAtual, totalPaginas, limite = 5) {
  const total = Math.max(1, Math.trunc(Number(totalPaginas) || 1));
  const atual = Math.min(total, Math.max(1, Math.trunc(Number(paginaAtual) || 1)));
  const quantidade = Math.max(3, Math.trunc(Number(limite) || 5));

  if (total <= quantidade) {
    return Array.from({ length: total }, (_, indice) => indice + 1);
  }

  const paginas = new Set([1, total, atual]);
  let distancia = 1;

  while (paginas.size < quantidade && distancia < total) {
    const anterior = atual - distancia;
    const proxima = atual + distancia;

    if (anterior > 1) paginas.add(anterior);
    if (paginas.size < quantidade && proxima < total) paginas.add(proxima);

    distancia += 1;
  }

  return [...paginas]
    .filter((pagina) => pagina >= 1 && pagina <= total)
    .sort((primeira, segunda) => primeira - segunda);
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

function resumirDisponibilidadeFisica(disponibilidade = {}) {
  const totalInformado = Number(disponibilidade.totalExemplares);
  const disponiveisInformados = Number(disponibilidade.exemplaresDisponiveis);
  const total = Number.isFinite(totalInformado)
    ? Math.max(0, Math.trunc(totalInformado))
    : 0;
  const disponiveis = Number.isFinite(disponiveisInformados)
    ? Math.min(total, Math.max(0, Math.trunc(disponiveisInformados)))
    : 0;
  const rotuloDisponiveis = disponiveis === 1 ? "disponível" : "disponíveis";
  const localizacoes = Array.isArray(disponibilidade.localizacoes)
    ? [...new Set(disponibilidade.localizacoes.map(normalizarTexto).filter(Boolean))]
    : [];

  return {
    total,
    disponiveis,
    podeReservar: Boolean(disponibilidade.podeReservar) && disponiveis > 0,
    textoExemplares: `${disponiveis} ${rotuloDisponiveis}`,
    localizacoes,
  };
}

export {
  contarFiltrosAtivos,
  formatarTipoObra,
  listarPaginasVisiveis,
  listarDadosPrincipais,
  listarDetalhesEdicao,
  montarIdentificadorEdicao,
  normalizarModoVisualizacao,
  normalizarNumeroEdicao,
  normalizarNumeroVolume,
  normalizarTexto,
  resumirDisponibilidadeFisica,
};
