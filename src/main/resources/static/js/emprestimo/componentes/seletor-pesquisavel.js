function normalizarOpcao(valor) {
  return String(valor ?? "")
    .normalize("NFD")
    .replace(/[\u0300-\u036f]/g, "")
    .toLowerCase()
    .trim();
}

function filtrarOpcoesPesquisaveis(opcoes = [], termo = "") {
  const busca = normalizarOpcao(termo);
  return opcoes.filter((opcao) => normalizarOpcao([
    opcao.texto,
    opcao.detalhe,
    opcao.busca,
  ].filter(Boolean).join(" ")).includes(busca));
}

function criarSeletorPesquisavel({ raiz, limite = 8 } = {}) {
  if (!raiz) {
    return {
      atualizar: () => {},
      definirDesabilitado: () => {},
      focar: () => {},
      limpar: () => {},
      obterValor: () => "",
    };
  }

  const campo = raiz.querySelector("[data-search-native]");
  const entrada = raiz.querySelector("[data-search-input]");
  const lista = raiz.querySelector("[data-search-options]");
  const limparBotao = raiz.querySelector("[data-search-clear]");
  let opcoes = [];
  let indiceAtivo = -1;

  function fechar() {
    lista.hidden = true;
    entrada.setAttribute("aria-expanded", "false");
    entrada.removeAttribute("aria-activedescendant");
    indiceAtivo = -1;
  }

  function atualizarLimpeza() {
    limparBotao.hidden = !campo.value;
    raiz.classList.toggle("has-selection", Boolean(campo.value));
  }

  function selecionar(opcao, { focar = true } = {}) {
    campo.value = opcao?.valor ?? "";
    entrada.value = opcao?.texto ?? "";
    entrada.setCustomValidity("");
    atualizarLimpeza();
    fechar();
    campo.dispatchEvent(new Event("change", { bubbles: true }));
    if (focar) entrada.focus();
  }

  function criarResultado(opcao, indice) {
    const botao = lista.ownerDocument.createElement("button");
    const selecionada = String(campo.value) === String(opcao.valor);
    botao.type = "button";
    botao.id = `${lista.id}-opcao-${indice}`;
    botao.className = "loan-search-option";
    botao.dataset.optionIndex = String(indice);
    botao.setAttribute("role", "option");
    botao.setAttribute("aria-selected", String(selecionada));

    const texto = lista.ownerDocument.createElement("span");
    texto.className = "loan-search-option__text";
    const titulo = lista.ownerDocument.createElement("strong");
    titulo.textContent = opcao.texto;
    texto.appendChild(titulo);
    if (opcao.detalhe) {
      const detalhe = lista.ownerDocument.createElement("small");
      detalhe.textContent = opcao.detalhe;
      texto.appendChild(detalhe);
    }

    const indicador = lista.ownerDocument.createElement("i");
    indicador.className = selecionada
      ? "fa-solid fa-circle-check"
      : "fa-regular fa-circle";
    indicador.setAttribute("aria-hidden", "true");
    botao.append(texto, indicador);
    botao.addEventListener("mousedown", (evento) => evento.preventDefault());
    botao.addEventListener("click", () => selecionar(opcao));
    return botao;
  }

  function renderizar() {
    const encontradas = filtrarOpcoesPesquisaveis(opcoes, entrada.value)
      .slice(0, limite);
    lista.replaceChildren();

    if (encontradas.length === 0) {
      const vazio = lista.ownerDocument.createElement("p");
      vazio.className = "loan-search-select__empty";
      vazio.textContent = opcoes.length
        ? "Nenhum resultado encontrado."
        : "Nenhuma opção disponível.";
      lista.appendChild(vazio);
    } else {
      encontradas.forEach((opcao, indice) =>
        lista.appendChild(criarResultado(opcao, indice)));
    }

    lista.hidden = false;
    entrada.setAttribute("aria-expanded", "true");
    indiceAtivo = -1;
  }

  function atualizar() {
    opcoes = [...campo.options]
      .filter((opcao) => opcao.value)
      .map((opcao) => ({
        valor: opcao.value,
        texto: opcao.dataset.primary || opcao.textContent.trim(),
        detalhe: opcao.dataset.secondary || "",
        busca: opcao.dataset.search || opcao.textContent,
      }));

    const selecionada = opcoes.find((opcao) =>
      String(opcao.valor) === String(campo.value));
    entrada.value = selecionada?.texto ?? "";
    atualizarLimpeza();
    fechar();
  }

  function moverAtivo(direcao) {
    const resultados = [...lista.querySelectorAll("[data-option-index]")];
    if (!resultados.length) return;
    indiceAtivo = (indiceAtivo + direcao + resultados.length)
      % resultados.length;
    resultados.forEach((resultado, indice) =>
      resultado.classList.toggle("active", indice === indiceAtivo));
    const ativo = resultados[indiceAtivo];
    entrada.setAttribute("aria-activedescendant", ativo.id);
    ativo.scrollIntoView({ block: "nearest" });
  }

  entrada.addEventListener("focus", () => {
    if (campo.value && entrada.value) entrada.select();
    renderizar();
  });
  entrada.addEventListener("input", () => {
    if (campo.value) campo.value = "";
    atualizarLimpeza();
    renderizar();
  });
  entrada.addEventListener("keydown", (evento) => {
    if (evento.key === "ArrowDown" || evento.key === "ArrowUp") {
      evento.preventDefault();
      if (lista.hidden) renderizar();
      moverAtivo(evento.key === "ArrowDown" ? 1 : -1);
      return;
    }
    if (evento.key === "Enter" && indiceAtivo >= 0) {
      evento.preventDefault();
      lista.querySelectorAll("[data-option-index]")[indiceAtivo]?.click();
      return;
    }
    if (evento.key === "Escape") fechar();
  });
  entrada.addEventListener("blur", () => {
    setTimeout(() => {
      const selecionada = opcoes.find((opcao) =>
        String(opcao.valor) === String(campo.value));
      if (selecionada) entrada.value = selecionada.texto;
      fechar();
    });
  });
  limparBotao.addEventListener("click", () => {
    selecionar(null);
    entrada.value = "";
    renderizar();
  });

  atualizar();

  return {
    atualizar,
    definirDesabilitado(desabilitado) {
      campo.disabled = desabilitado;
      entrada.disabled = desabilitado;
      limparBotao.disabled = desabilitado;
      if (desabilitado) fechar();
    },
    focar: () => entrada.focus(),
    limpar: () => selecionar(null, { focar: false }),
    obterValor: () => campo.value,
  };
}

export {
  criarSeletorPesquisavel,
  filtrarOpcoesPesquisaveis,
  normalizarOpcao,
};
