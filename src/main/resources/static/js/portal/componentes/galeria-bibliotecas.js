import { filtrarBibliotecas, paginarBibliotecas } from "../regras/filtros-galeria.js";
import { iniciarFiltrosResponsivos } from "./filtros-responsivos-galeria.js";
import { iniciarExibicaoGaleria } from "./exibicao-galeria.js";

function iniciarGaleria(raiz) {
  if (!raiz) return;
  iniciarFiltrosResponsivos(raiz);
  iniciarExibicaoGaleria(raiz);
  const obter = (seletor) => raiz.querySelector(seletor);
  const grade = obter("[data-gallery-grid]");
  const busca = obter("[data-gallery-term]");
  const cidade = obter("[data-gallery-city]");
  const ordem = obter("[data-gallery-sort]");
  const contador = obter("[data-gallery-count]");
  const totalEncontradas = obter("[data-gallery-total]");
  const vazio = obter("[data-gallery-empty]");
  const paginacao = obter("[data-gallery-pagination]");
  const anterior = obter("[data-gallery-previous]");
  const proxima = obter("[data-gallery-next]");
  const paginaLabel = obter("[data-gallery-page]");
  const bibliotecas = [...raiz.querySelectorAll("[data-gallery-card]")].map((elemento) => ({
    nome: elemento.dataset.name || "",
    cidade: elemento.dataset.city || "",
    descricao: elemento.dataset.description || "",
    localizacao: elemento.dataset.location || "",
    elemento,
  }));
  let pagina = 1;

  [...new Set(bibliotecas.map((item) => item.cidade).filter(Boolean))]
    .sort((a, b) => a.localeCompare(b, "pt-BR"))
    .forEach((nome) => {
      const opcao = document.createElement("option");
      opcao.value = nome;
      opcao.textContent = nome;
      cidade.append(opcao);
    });

  function atualizarTotal(quantidade) {
    const numero = document.createElement("strong");
    numero.textContent = String(quantidade);
    totalEncontradas.replaceChildren(numero, quantidade === 1 ? " biblioteca encontrada" : " bibliotecas encontradas");
  }

  function renderizar() {
    const filtradas = filtrarBibliotecas(bibliotecas, {
      termo: busca.value, cidade: cidade.value, ordem: ordem.value,
    });
    const resultado = paginarBibliotecas(filtradas, pagina);
    atualizarTotal(filtradas.length);
    pagina = resultado.pagina;
    bibliotecas.forEach(({ elemento }) => {
      elemento.hidden = true;
    });
    resultado.itens.forEach(({ elemento }) => {
      grade.append(elemento);
      elemento.hidden = false;
    });
    const quantidade = resultado.itens.length;
    contador.textContent = `Exibindo ${quantidade} de ${filtradas.length} ${filtradas.length === 1 ? "biblioteca" : "bibliotecas"}`;
    vazio.hidden = filtradas.length > 0;
    paginacao.hidden = filtradas.length === 0;
    paginaLabel.textContent = `${pagina} de ${resultado.totalPaginas}`;
    paginaLabel.setAttribute("aria-label", `Página ${pagina} de ${resultado.totalPaginas}`);
    anterior.disabled = pagina === 1;
    proxima.disabled = pagina === resultado.totalPaginas;
  }

  function buscar() { pagina = 1; renderizar(); }
  function limpar() {
    busca.value = "";
    cidade.value = "";
    ordem.value = "nome";
    buscar();
  }
  obter("[data-gallery-search]").addEventListener("submit", (evento) => {
    evento.preventDefault();
    buscar();
  });
  // A busca acompanha a digitação sem consultar novamente o servidor.
  busca.addEventListener("input", buscar);
  [cidade, ordem].forEach((controle) => controle.addEventListener("change", buscar));
  raiz.querySelectorAll("[data-gallery-clear], [data-gallery-reset]")
    .forEach((botao) => botao.addEventListener("click", limpar));
  anterior.addEventListener("click", () => { pagina--; renderizar(); });
  proxima.addEventListener("click", () => { pagina++; renderizar(); });

  raiz.querySelectorAll("[data-gallery-view]").forEach((botao) => {
    botao.addEventListener("click", () => {
      const publica = botao.dataset.galleryView === "publicas";
      obter("[data-gallery-public]").hidden = !publica;
      obter("[data-gallery-private]").hidden = publica;
      if (publica) renderizar();
      else atualizarTotal(Number(obter("[data-gallery-private]").dataset.privateCount) || 0);
      raiz.querySelectorAll("[data-gallery-view]").forEach((item) => {
        item.setAttribute("aria-pressed", String(item === botao));
        item.classList.toggle("is-active", item === botao);
      });
    });
  });

  raiz.querySelectorAll("[data-gallery-details]").forEach((botao) => {
    const dialogo = document.getElementById(botao.getAttribute("aria-controls"));
    if (!dialogo) return;
    botao.addEventListener("click", () => dialogo.showModal());
    dialogo.addEventListener("click", (evento) => {
      if (evento.target !== dialogo) return;
      const limites = dialogo.getBoundingClientRect();
      if (evento.clientX < limites.left || evento.clientX > limites.right
          || evento.clientY < limites.top || evento.clientY > limites.bottom) dialogo.close();
    });
    dialogo.addEventListener("close", () => botao.focus());
  });
  renderizar();
  if (globalThis.location?.hash === "#private-libraries") obter('[data-gallery-view="privadas"]')?.click();
}

export { iniciarGaleria };
