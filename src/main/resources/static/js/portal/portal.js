export function normalizarBusca(valor) {
  return String(valor ?? "")
    .normalize("NFD")
    .replace(/[\u0300-\u036f]/g, "")
    .toLocaleLowerCase("pt-BR")
    .trim();
}

export function correspondeABusca(nome, consulta) {
  const termo = normalizarBusca(consulta);
  return termo.length === 0 || normalizarBusca(nome).includes(termo);
}

export function rotuloDetalhes(expandido) {
  return expandido ? "Recolher" : "Expandir";
}

function configurarDetalhes(cartao) {
  const botao = cartao.querySelector("[data-library-expand]");
  const detalhes = cartao.querySelector("[data-library-details]");
  const rotulo = botao?.querySelector("[data-expand-label]");

  if (!botao || !detalhes || !rotulo) {
    return;
  }

  botao.addEventListener("click", () => {
    const expandido = botao.getAttribute("aria-expanded") !== "true";
    botao.setAttribute("aria-expanded", String(expandido));
    detalhes.hidden = !expandido;
    rotulo.textContent = rotuloDetalhes(expandido);
  });
}

function iniciarPortal() {
  const busca = document.querySelector("[data-library-search]");
  const formularioBusca = document.querySelector("[data-library-search-form]");
  const catalogo = document.querySelector("[data-library-catalog]");
  const cartoes = [...document.querySelectorAll("[data-library-card]")];
  const contador = document.querySelector("[data-visible-count]");
  const vazio = document.querySelector("[data-filter-empty]");

  if (!busca || cartoes.length === 0) {
    return;
  }

  cartoes.forEach(configurarDetalhes);

  const filtrar = () => {
    let visiveis = 0;

    for (const cartao of cartoes) {
      const corresponde = correspondeABusca(
        cartao.dataset.libraryName,
        busca.value,
      );
      cartao.hidden = !corresponde;
      if (corresponde) {
        visiveis += 1;
      }
    }

    if (contador) {
      contador.textContent = String(visiveis);
    }
    if (vazio) {
      vazio.hidden = visiveis !== 0;
    }
  };

  busca.addEventListener("input", filtrar);
  formularioBusca?.addEventListener("submit", (evento) => {
    evento.preventDefault();
    filtrar();
    catalogo?.scrollIntoView({ behavior: "smooth", block: "start" });
  });
}

if (typeof document !== "undefined") {
  iniciarPortal();
}
