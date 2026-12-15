import {
  contarFiltrosAtivos,
} from "../../regras/regras-exibicao-acervo.js";

const FILTROS_VAZIOS = Object.freeze({
  tipos: [],
  periodos: [],
  categorias: [],
});

function copiarFiltros(filtros = FILTROS_VAZIOS) {
  return {
    tipos: [...filtros.tipos],
    periodos: [...filtros.periodos],
    categorias: [...(filtros.categorias ?? [])],
  };
}

function criarPainelFiltrosAcervo({ raiz = document, aoAplicar, aoCarregarCategorias } = {}) {
  const painel = raiz.querySelector("#filtersPanel");
  const formulario = raiz.querySelector("#filtersForm");
  const gatilho = raiz.querySelector(".filters-trigger");
  const sobreposicao = raiz.querySelector(".filters-overlay");
  const botaoFechar = raiz.querySelector(".filters-close");
  const botaoLimpar = raiz.querySelector(".clear-filters");
  const contador = raiz.querySelector("[data-filters-count]");
  const listaCategorias = raiz.querySelector("[data-filter-categories]");
  const maisCategorias = raiz.querySelector("[data-categories-more]");
  let paginaCategorias = -1;
  const categoriasExibidas = new Set();

  if (!painel || !formulario) {
    return {
      obterFiltros: () => copiarFiltros(),
      atualizarContagens: () => {},
      informarFalha: () => {},
    };
  }

  const mediaCompacta = window.matchMedia("(max-width: 900px)");
  let filtrosAplicados = copiarFiltros();
  let elementoAnterior = null;

  function capturarFormulario() {
    const dados = new FormData(formulario);

    return {
      tipos: dados.getAll("tipo").map(String),
      periodos: dados.getAll("periodo").map(String),
      categorias: dados.getAll("categoria").map(String),
    };
  }

  function preencherFormulario(filtros) {
    formulario.querySelectorAll("input[name='tipo']").forEach((input) => {
      input.checked = filtros.tipos.includes(input.value);
    });
    formulario.querySelectorAll("input[name='periodo']").forEach((input) => {
      input.checked = filtros.periodos.includes(input.value);
    });
    formulario.querySelectorAll("input[name='categoria']").forEach((input) => {
      input.checked = filtros.categorias.includes(input.value);
    });
  }

  function atualizarContador() {
    if (!contador) return;

    const quantidade = contarFiltrosAtivos(filtrosAplicados);
    contador.textContent = String(quantidade);
    contador.hidden = quantidade === 0;
  }

  function atualizarContagens(dados) {
    formulario.querySelectorAll("[data-filter-count-type]").forEach(item => {
      item.textContent = String(dados.tipos[item.dataset.filterCountType.toUpperCase()] ?? 0);
    });
    formulario.querySelectorAll("[data-filter-count-period]").forEach(item => {
      item.textContent = String(dados.periodos[item.dataset.filterCountPeriod] ?? 0);
    });
    if (!listaCategorias) return;
    if (dados.pagina === 0) { listaCategorias.replaceChildren(); categoriasExibidas.clear(); }
    paginaCategorias = dados.pagina;
    if (maisCategorias) { maisCategorias.hidden = !dados.haMais; maisCategorias.textContent = "Carregar mais categorias"; }
    const categoriasDisponiveis = dados.categorias;
    const documento = painel.ownerDocument;
    if (dados.totalCategorias === 0) {
      const mensagem = documento.createElement("p");
      mensagem.className = "filter-categories__empty";
      mensagem.textContent = "Nenhuma categoria cadastrada.";
      listaCategorias.appendChild(mensagem);
    }
    categoriasDisponiveis.forEach(({ nome, quantidade }) => {
      if (categoriasExibidas.has(nome)) return;
      categoriasExibidas.add(nome);
      const rotulo = documento.createElement("label");
      rotulo.className = "filter-option";

      const conteudo = documento.createElement("span");
      const campo = documento.createElement("input");
      campo.type = "checkbox";
      campo.name = "categoria";
      campo.value = nome;
      campo.checked = filtrosAplicados.categorias.includes(nome);
      conteudo.append(campo, documento.createTextNode(nome));

      const contadorCategoria = documento.createElement("small");
      contadorCategoria.textContent = String(quantidade);
      contadorCategoria.setAttribute(
        "aria-label",
        `${quantidade} ${quantidade === 1 ? "obra" : "obras"}`,
      );

      rotulo.append(conteudo, contadorCategoria);
      listaCategorias.appendChild(rotulo);
    });
  }

  function informarFalha() {
    formulario.querySelectorAll("[data-filter-count-type], [data-filter-count-period]").forEach(item => { item.textContent = "—"; });
    if (listaCategorias) listaCategorias.textContent = "Filtros indisponíveis. Tente novamente.";
    if (maisCategorias) { maisCategorias.hidden = false; maisCategorias.textContent = "Tentar novamente"; }
  }

  maisCategorias?.addEventListener("click", async () => {
    if (maisCategorias.disabled) return;
    maisCategorias.disabled = true;
    try { atualizarContagens(await aoCarregarCategorias(paginaCategorias + 1)); }
    catch { /* As escolhas atuais são preservadas; o inicializador informa a falha. */ }
    finally { maisCategorias.disabled = false; }
  });

  function elementosFocaveis() {
    return [...painel.querySelectorAll(
      'button:not([disabled]), input:not([disabled]), select:not([disabled]), [href], [tabindex]:not([tabindex="-1"])',
    )].filter((elemento) => elemento.offsetParent !== null);
  }

  function configurarSemantica() {
    if (mediaCompacta.matches) {
      const aberto = painel.classList.contains("is-open");
      painel.setAttribute("role", "dialog");
      painel.setAttribute("aria-hidden", String(!aberto));
      if (aberto) painel.setAttribute("aria-modal", "true");
      else painel.removeAttribute("aria-modal");
      return;
    }

    painel.removeAttribute("role");
    painel.removeAttribute("aria-modal");
    painel.removeAttribute("aria-hidden");
  }

  function abrir() {
    if (!mediaCompacta.matches || painel.classList.contains("is-open")) return;

    preencherFormulario(filtrosAplicados);
    elementoAnterior = raiz.activeElement;
    painel.classList.add("is-open");
    sobreposicao?.classList.add("is-open");
    gatilho?.setAttribute("aria-expanded", "true");
    raiz.body.classList.add("filters-open");
    configurarSemantica();
    botaoFechar?.focus();
  }

  function fechar({ restaurar = true } = {}) {
    if (!painel.classList.contains("is-open")) return;

    if (restaurar) preencherFormulario(filtrosAplicados);

    painel.classList.remove("is-open");
    sobreposicao?.classList.remove("is-open");
    gatilho?.setAttribute("aria-expanded", "false");
    raiz.body.classList.remove("filters-open");
    configurarSemantica();

    if (elementoAnterior instanceof HTMLElement) elementoAnterior.focus();
    elementoAnterior = null;
  }

  function aplicar() {
    filtrosAplicados = capturarFormulario();
    atualizarContador();
    aoAplicar?.(copiarFiltros(filtrosAplicados));
  }

  formulario.addEventListener("change", () => {
    if (!mediaCompacta.matches) aplicar();
  });

  formulario.addEventListener("submit", (event) => {
    event.preventDefault();
    aplicar();
    fechar({ restaurar: false });
  });

  botaoLimpar?.addEventListener("click", () => {
    formulario.reset();
    if (!mediaCompacta.matches) aplicar();
  });

  gatilho?.addEventListener("click", abrir);
  botaoFechar?.addEventListener("click", () => fechar());
  sobreposicao?.addEventListener("click", () => fechar());

  raiz.addEventListener("keydown", (event) => {
    if (!painel.classList.contains("is-open")) return;

    if (event.key === "Escape") {
      event.preventDefault();
      fechar();
      return;
    }

    if (event.key !== "Tab") return;

    const focaveis = elementosFocaveis();
    if (!focaveis.length) return;

    const primeiro = focaveis[0];
    const ultimo = focaveis[focaveis.length - 1];

    if (event.shiftKey && raiz.activeElement === primeiro) {
      event.preventDefault();
      ultimo.focus();
    } else if (!event.shiftKey && raiz.activeElement === ultimo) {
      event.preventDefault();
      primeiro.focus();
    }
  });

  mediaCompacta.addEventListener("change", () => {
    fechar();
    configurarSemantica();
  });

  configurarSemantica();
  atualizarContador();

  return {
    obterFiltros: () => copiarFiltros(filtrosAplicados),
    atualizarContagens,
    informarFalha,
  };
}

export { criarPainelFiltrosAcervo };
