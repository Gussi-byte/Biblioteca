import {
  contarFiltrosAtivos,
  correspondeAoPeriodo,
  listarCategoriasDisponiveis,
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

function criarPainelFiltrosAcervo({ raiz = document, aoAplicar } = {}) {
  const painel = raiz.querySelector("#filtersPanel");
  const formulario = raiz.querySelector("#filtersForm");
  const gatilho = raiz.querySelector(".filters-trigger");
  const sobreposicao = raiz.querySelector(".filters-overlay");
  const botaoFechar = raiz.querySelector(".filters-close");
  const botaoLimpar = raiz.querySelector(".clear-filters");
  const contador = raiz.querySelector("[data-filters-count]");
  const listaCategorias = raiz.querySelector("[data-filter-categories]");

  if (!painel || !formulario) {
    return {
      obterFiltros: () => copiarFiltros(),
      atualizarContagens: () => {},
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

  function atualizarContagens(obras = []) {
    formulario.querySelectorAll("[data-filter-count-type]").forEach((item) => {
      const tipo = item.dataset.filterCountType;
      item.textContent = String(obras.filter((obra) => obra.tipo === tipo).length);
    });

    formulario.querySelectorAll("[data-filter-count-period]").forEach((item) => {
      const periodo = item.dataset.filterCountPeriod;
      item.textContent = String(
        obras.filter((obra) => correspondeAoPeriodo(obra.ano, periodo)).length,
      );
    });

    if (!listaCategorias) return;

    const categoriasDisponiveis = listarCategoriasDisponiveis(obras);
    const documento = painel.ownerDocument;
    listaCategorias.replaceChildren();

    if (categoriasDisponiveis.length === 0) {
      const mensagem = documento.createElement("p");
      mensagem.className = "filter-categories__empty";
      mensagem.textContent = "Nenhuma categoria cadastrada.";
      listaCategorias.appendChild(mensagem);
      return;
    }

    categoriasDisponiveis.forEach(({ nome, quantidade }) => {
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
  };
}

export { criarPainelFiltrosAcervo };
