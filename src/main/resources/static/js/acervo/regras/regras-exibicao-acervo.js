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

function normalizarParaBusca(valor) {
  return String(valor ?? "")
    .normalize("NFD")
    .replace(/[\u0300-\u036f]/g, "")
    .toLowerCase()
    .trim();
}

function correspondeAoPeriodo(anoInformado, periodo) {
  const ano = Number.parseInt(anoInformado, 10);

  if (!Number.isInteger(ano)) return false;

  if (periodo === "2020+") return ano >= 2020;
  if (periodo === "2010-2019") return ano >= 2010 && ano <= 2019;
  if (periodo === "2000-2009") return ano >= 2000 && ano <= 2009;
  if (periodo === "antes-2000") return ano < 2000;

  return false;
}

function listarCategoriasDisponiveis(obras = []) {
  const categoriasPorChave = new Map();

  (Array.isArray(obras) ? obras : []).forEach((obra) => {
    const categoriasDaObra = new Map();

    (Array.isArray(obra.categorias) ? obra.categorias : []).forEach((categoria) => {
      const nome = normalizarTexto(categoria);
      const chave = normalizarParaBusca(nome);
      if (nome && chave && !categoriasDaObra.has(chave)) {
        categoriasDaObra.set(chave, nome);
      }
    });

    categoriasDaObra.forEach((nome, chave) => {
      const atual = categoriasPorChave.get(chave);
      categoriasPorChave.set(chave, {
        nome: atual?.nome ?? nome,
        quantidade: (atual?.quantidade ?? 0) + 1,
      });
    });
  });

  return [...categoriasPorChave.values()].sort((primeira, segunda) =>
    compararTexto(primeira.nome, segunda.nome));
}

function filtrarObras(obras = [], filtros = {}) {
  const termo = normalizarParaBusca(filtros.termo);
  const tipoBusca = normalizarTexto(filtros.tipoBusca).toLowerCase() || "livre";
  const tipos = new Set(
    (Array.isArray(filtros.tipos) ? filtros.tipos : [])
      .map(normalizarParaBusca)
      .filter(Boolean),
  );
  const periodos = (Array.isArray(filtros.periodos) ? filtros.periodos : [])
    .map(normalizarTexto)
    .filter(Boolean);
  const categoriasSelecionadas = new Set(
    (Array.isArray(filtros.categorias) ? filtros.categorias : [])
      .map(normalizarParaBusca)
      .filter(Boolean),
  );

  return (Array.isArray(obras) ? obras : []).filter((obra) => {
    const titulo = normalizarParaBusca(obra.titulo);
    const autor = normalizarParaBusca(obra.autor);
    const tipo = normalizarParaBusca(obra.tipo);
    const categorias = (Array.isArray(obra.categorias) ? obra.categorias : [])
      .map(normalizarParaBusca);
    const isbn = normalizarParaBusca(obra.isbn);
    const ano = normalizarParaBusca(obra.ano);

    let correspondeBusca = true;

    if (termo) {
      if (tipoBusca === "titulo") correspondeBusca = titulo.includes(termo);
      else if (tipoBusca === "autor") correspondeBusca = autor.includes(termo);
      else if (tipoBusca === "assunto") {
        correspondeBusca = categorias.some((categoria) =>
          categoria.includes(termo),
        );
      } else {
        correspondeBusca = [titulo, autor, ano, isbn].some((valor) =>
          valor.includes(termo),
        ) || categorias.some((categoria) => categoria.includes(termo));
      }
    }

    const correspondeTipo = tipos.size === 0 || tipos.has(tipo);
    const correspondePeriodo = periodos.length === 0 || periodos.some(
      (periodo) => correspondeAoPeriodo(obra.ano, periodo),
    );
    const correspondeCategoria = categoriasSelecionadas.size === 0
      || categorias.some((categoria) => categoriasSelecionadas.has(categoria));
    return correspondeBusca
      && correspondeTipo
      && correspondePeriodo
      && correspondeCategoria;
  });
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

function compararTexto(primeiro, segundo) {
  return normalizarTexto(primeiro).localeCompare(
    normalizarTexto(segundo),
    "pt-BR",
    { numeric: true, sensitivity: "base" },
  );
}

function compararAno(primeiraObra, segundaObra, recentesPrimeiro) {
  const primeiroAno = Number.parseInt(primeiraObra.ano, 10);
  const segundoAno = Number.parseInt(segundaObra.ano, 10);
  const primeiroValido = Number.isInteger(primeiroAno);
  const segundoValido = Number.isInteger(segundoAno);

  if (!primeiroValido && !segundoValido) {
    return compararTexto(primeiraObra.titulo, segundaObra.titulo);
  }
  if (!primeiroValido) return 1;
  if (!segundoValido) return -1;

  const diferenca = recentesPrimeiro
    ? segundoAno - primeiroAno
    : primeiroAno - segundoAno;

  return diferenca || compararTexto(primeiraObra.titulo, segundaObra.titulo);
}

function ordenarObras(obras = [], criterio = "titulo") {
  const ordenadas = [...(Array.isArray(obras) ? obras : [])];

  if (criterio === "autor") {
    return ordenadas.sort(
      (primeira, segunda) =>
        compararTexto(primeira.autor, segunda.autor)
        || compararTexto(primeira.titulo, segunda.titulo),
    );
  }
  if (criterio === "recentes") {
    return ordenadas.sort((primeira, segunda) =>
      compararAno(primeira, segunda, true));
  }
  if (criterio === "antigos") {
    return ordenadas.sort((primeira, segunda) =>
      compararAno(primeira, segunda, false));
  }

  return ordenadas.sort((primeira, segunda) =>
    compararTexto(primeira.titulo, segunda.titulo));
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

function calcularPaginacao(totalItens, itensPorPagina, paginaSolicitada = 1) {
  const total = Math.max(0, Math.trunc(Number(totalItens) || 0));
  const limiteInformado = Math.trunc(Number(itensPorPagina));
  const limite = limiteInformado > 0 ? limiteInformado : Math.max(total, 1);
  const totalPaginas = Math.max(1, Math.ceil(total / limite));
  const paginaInformada = Math.trunc(Number(paginaSolicitada) || 1);
  const paginaAtual = Math.min(totalPaginas, Math.max(1, paginaInformada));
  const inicio = (paginaAtual - 1) * limite;

  return {
    paginaAtual,
    totalPaginas,
    inicio,
    fim: Math.min(inicio + limite, total),
  };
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
  calcularPaginacao,
  contarFiltrosAtivos,
  correspondeAoPeriodo,
  filtrarObras,
  formatarTipoObra,
  listarPaginasVisiveis,
  listarDadosPrincipais,
  listarDetalhesEdicao,
  listarCategoriasDisponiveis,
  montarIdentificadorEdicao,
  normalizarModoVisualizacao,
  normalizarNumeroEdicao,
  normalizarNumeroVolume,
  normalizarTexto,
  ordenarObras,
  resumirDisponibilidadeFisica,
};
