import { normalizarTexto } from "../../compartilhado/utilitarios/textos.js";

function filtrarBibliotecas(bibliotecas, { termo = "", cidade = "", bairro = "", ordem = "nome" } = {}) {
  const busca = normalizarTexto(termo).split(/\s+/).filter(Boolean);
  const cidadeNormalizada = normalizarTexto(cidade);
  const endereco = normalizarTexto(bairro);
  return bibliotecas.filter((biblioteca) => {
    const texto = normalizarTexto([
      biblioteca.nome, biblioteca.cidade, biblioteca.descricao, biblioteca.localizacao,
    ].filter(Boolean).join(" "));
    return busca.every((palavra) => texto.includes(palavra))
      && (!cidadeNormalizada || normalizarTexto(biblioteca.cidade) === cidadeNormalizada)
      && (!endereco || normalizarTexto(biblioteca.localizacao).includes(endereco));
  }).sort((a, b) => {
    const comparacao = String(a.nome || "").localeCompare(String(b.nome || ""), "pt-BR", { sensitivity: "base" });
    return ordem === "nome-desc" ? -comparacao : comparacao;
  });
}

const BIBLIOTECAS_POR_PAGINA = 12;

function paginarBibliotecas(bibliotecas, pagina = 1, limite = BIBLIOTECAS_POR_PAGINA) {
  const tamanho = Number.isInteger(limite) && limite > 0 ? limite : BIBLIOTECAS_POR_PAGINA;
  const totalPaginas = Math.max(1, Math.ceil(bibliotecas.length / tamanho));
  const atual = Math.min(totalPaginas, Math.max(1, Number.isFinite(pagina) ? Math.trunc(pagina) : 1));
  const inicio = (atual - 1) * tamanho;
  return { itens: bibliotecas.slice(inicio, inicio + tamanho), pagina: atual, totalPaginas };
}

export { filtrarBibliotecas, paginarBibliotecas };
