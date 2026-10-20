const TAMANHO_MAXIMO_CAPA = 5 * 1024 * 1024;

function extrairNomes(lista, propriedadeAlternativa) {
  if (Array.isArray(lista)) {
    return lista
      .map((item) => (typeof item === "string" ? item : item?.nome))
      .filter(Boolean);
  }

  if (Array.isArray(propriedadeAlternativa)) {
    return propriedadeAlternativa.filter(Boolean);
  }

  if (typeof propriedadeAlternativa === "string") {
    return propriedadeAlternativa
      .split(",")
      .map((nome) => nome.trim())
      .filter(Boolean);
  }

  return [];
}

function normalizarCategorias(categorias = []) {
  return [
    ...new Set(
      categorias
        .map((categoria) => String(categoria).trim())
        .filter(Boolean),
    ),
  ];
}

function abrirSecaoExclusiva(secoes, secaoAtiva) {
  secoes.forEach((secao) => {
    secao.open = secao === secaoAtiva;
  });
}

function calcularRolagemDaSecao({
  rolagemAtual,
  topoVisivel,
  baseVisivel,
  topoSecao,
  baseSecao,
}) {
  if (topoSecao < topoVisivel) {
    return Math.max(0, rolagemAtual + topoSecao - topoVisivel);
  }

  if (baseSecao > baseVisivel) {
    return Math.max(0, rolagemAtual + baseSecao - baseVisivel);
  }

  return rolagemAtual;
}

function validarArquivoCapa(arquivo) {
  if (!arquivo) {
    return { valido: false, motivo: "ausente" };
  }

  if (!arquivo.type?.startsWith("image/")) {
    return {
      valido: false,
      motivo: "tipo",
      titulo: "Arquivo inválido",
      mensagem: "Selecione um arquivo de imagem válido.",
    };
  }

  if (arquivo.size > TAMANHO_MAXIMO_CAPA) {
    return {
      valido: false,
      motivo: "tamanho",
      titulo: "Imagem muito grande",
      mensagem: "A imagem deve ter no máximo 5 MB.",
    };
  }

  return { valido: true };
}

export {
  abrirSecaoExclusiva,
  calcularRolagemDaSecao,
  extrairNomes,
  normalizarCategorias,
  validarArquivoCapa,
};
