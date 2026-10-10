const NOMES_DESTINOS = Object.freeze({
  publicHeader: "Cabeçalho",
  adminSidebar: "Menu administrativo",
  authPages: "Acesso",
  footer: "Rodapé",
});

const PALETAS = Object.freeze({
  verde: Object.freeze({
    primary: "#2e7d32",
    accent: "#78b83c",
    background: "#f7faf7",
    text: "#263238",
    sidebar: "#fafcfb",
  }),
  azul: Object.freeze({
    primary: "#2467a7",
    accent: "#238db5",
    background: "#f4f8fc",
    text: "#18324b",
    sidebar: "#f7fafd",
  }),
  monocromatico: Object.freeze({
    primary: "#2b2d2f",
    accent: "#555a5e",
    background: "#f5f5f5",
    text: "#17191b",
    sidebar: "#ffffff",
  }),
  amarelo: Object.freeze({
    primary: "#34383a",
    accent: "#d2aa00",
    background: "#f1f1ee",
    text: "#202426",
    sidebar: "#2d3133",
  }),
});

function normalizarTema(tema) {
  return Object.hasOwn(PALETAS, tema) ? tema : "verde";
}

function criarAtribuicoesVazias() {
  return Object.fromEntries(
    Object.keys(NOMES_DESTINOS).map((destino) => [
      destino,
      { enabled: false, size: "standard" },
    ]),
  );
}

function clonarImagem(imagem) {
  return {
    ...imagem,
    originalObjectUrl: null,
    croppedObjectUrl: null,
    assignments: Object.fromEntries(
      Object.entries(imagem.assignments).map(([destino, atribuicao]) => [
        destino,
        { ...atribuicao },
      ]),
    ),
  };
}

function formatarDestinos(imagem) {
  const destinosAtivos = Object.entries(imagem.assignments)
    .filter(([, atribuicao]) => atribuicao.enabled)
    .map(([destino]) => NOMES_DESTINOS[destino])
    .filter(Boolean);

  return destinosAtivos.length
    ? destinosAtivos.join(" · ")
    : "Sem área definida";
}

function tamanhoAtribuido(imagem, destino) {
  const atribuicao = imagem.assignments[destino];
  return atribuicao?.enabled ? atribuicao.size || "standard" : null;
}

function criarConfiguracaoIdentidade(tema, imagens) {
  return {
    tema: normalizarTema(tema),
    imagens: imagens.map((imagem) => ({
      id: imagem.id,
      nome: imagem.name,
      textoAlternativo: imagem.alt || null,
      efeito: imagem.effect,
      formatoRecorte: imagem.cropShape || "free",
      metadados: imagem.metadata || null,
      recursoPadrao: imagem.defaultResource,
      cabecalhoPublicoTamanho: tamanhoAtribuido(imagem, "publicHeader"),
      menuAdministrativoTamanho: tamanhoAtribuido(imagem, "adminSidebar"),
      paginasAcessoTamanho: tamanhoAtribuido(imagem, "authPages"),
      rodapePublicoTamanho: tamanhoAtribuido(imagem, "footer"),
    })),
  };
}

export {
  PALETAS,
  clonarImagem,
  criarAtribuicoesVazias,
  criarConfiguracaoIdentidade,
  formatarDestinos,
  normalizarTema,
};
