import { normalizarTexto } from "../../compartilhado/utilitarios/textos.js";

const CAMPOS = ["titulo", "autores", "data", "tag"];
const ROTULOS = {
  titulo: "Título",
  autores: "Autor",
  data: "Data",
  tag: "Tag",
};

function obterTextoCard(card) {
  const titulo = card.querySelector("h4")?.textContent ?? "";
  const autor = card.querySelector("p")?.textContent ?? "";
  const tags = Array.from(card.querySelectorAll(".book-tag"))
    .map((tag) => tag.textContent)
    .join(" ");

  return {
    titulo: normalizarTexto(titulo),
    autores: normalizarTexto(autor),
    tag: normalizarTexto(tags),
    data: normalizarTexto(card.dataset.ano ?? ""),
    completo: normalizarTexto(card.textContent),
  };
}

function atualizarContagem(elemento, visiveis, total) {
  if (!elemento) return;

  const inicio = visiveis > 0 ? 1 : 0;
  const intervalo = document.createElement("strong");
  const quantidade = document.createElement("strong");

  intervalo.textContent = `${inicio}–${visiveis}`;
  quantidade.textContent = String(total);
  elemento.replaceChildren(
    "Exibindo ",
    intervalo,
    " de ",
    quantidade,
    " obras",
  );
}

function iniciarPainelObras(raiz = document) {
  const campoBusca = raiz.getElementById("campoBusca");
  const botaoCampo = raiz.getElementById("botaoCampoFiltro");
  const textoCampo = raiz.getElementById("campoFiltroTexto");
  const contadorObras = raiz.getElementById("contadorObras");
  const contadorExibicao = raiz.getElementById("contadorExibicao");
  let campoAtual = "titulo";

  function filtrar() {
    const termo = normalizarTexto(campoBusca?.value);
    const cards = Array.from(
      raiz.querySelectorAll(".book-card:not(.add-card)"),
    );
    let visiveis = 0;

    cards.forEach((card) => {
      const textos = obterTextoCard(card);
      const texto = textos[campoAtual] || textos.completo;
      const visivel = !termo || texto.includes(termo);

      card.hidden = !visivel;
      if (visivel) visiveis++;
    });

    if (contadorObras) {
      contadorObras.textContent = `${cards.length} livros armazenados`;
    }
    atualizarContagem(contadorExibicao, visiveis, cards.length);
  }

  function alternarCampo() {
    const proximo = (CAMPOS.indexOf(campoAtual) + 1) % CAMPOS.length;
    campoAtual = CAMPOS[proximo];

    if (textoCampo) textoCampo.textContent = ROTULOS[campoAtual];
    filtrar();
  }

  campoBusca?.addEventListener("input", filtrar);
  botaoCampo?.addEventListener("click", alternarCampo);
  filtrar();
}

export { iniciarPainelObras };
