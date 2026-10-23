import { notificar } from "../../compartilhado/componentes/toast.js";

const tituloEdicao = (edicao) => [
  edicao.numeroEdicao,
  edicao.editora,
  edicao.anoPublicacao,
].filter(Boolean).join(" · ") || "Edição sem identificação bibliográfica";

const resumoEdicao = (edicao) => [
  edicao.idioma,
  edicao.formato,
  edicao.quantidadePaginas
    ? `${edicao.quantidadePaginas} páginas`
    : null,
].filter(Boolean).join(" · ") || "Dados complementares não informados";

const identificadorEdicao = (edicao) => edicao.isbn
  ? `ISBN ${edicao.isbn}`
  : `Open Library ${edicao.idExterno}`;

const descricaoPrecisaExpansao = (texto) => Boolean(texto?.length > 280);

const compararTexto = (primeiro, segundo) => (primeiro || "").localeCompare(
  segundo || "",
  "pt-BR",
  { sensitivity: "base" },
);

const compararTextoOpcional = (primeiro, segundo) => {
  if (!primeiro) return segundo ? 1 : 0;
  if (!segundo) return -1;
  return compararTexto(primeiro, segundo);
};

const compararAno = (primeiro, segundo, crescente) => {
  const primeiroAno = Number.isInteger(primeiro.anoPublicacao)
    ? primeiro.anoPublicacao
    : null;
  const segundoAno = Number.isInteger(segundo.anoPublicacao)
    ? segundo.anoPublicacao
    : null;
  if (primeiroAno === null) return segundoAno === null ? 0 : 1;
  if (segundoAno === null) return -1;
  return crescente ? primeiroAno - segundoAno : segundoAno - primeiroAno;
};

const ordenarEdicoes = (itens, criterio = "recentes") => [...itens].sort(
  (primeira, segunda) => {
    const porEditora = compararTextoOpcional(
      primeira.editora,
      segunda.editora,
    );
    const porIdentificador = compararTexto(
      primeira.idExterno,
      segunda.idExterno,
    );
    if (criterio === "editora") {
      return porEditora
        || compararAno(primeira, segunda, false)
        || porIdentificador;
    }
    return compararAno(primeira, segunda, criterio === "antigas")
      || porEditora
      || porIdentificador;
  },
);

function criarImportadorOpenLibrary({
  pesquisar,
  detalharObra,
  listarEdicoes,
  detalharEdicao,
  aoSelecionar,
}) {
  const modal = document.getElementById("modalObra");
  const dialogo = modal?.querySelector(".modal-box");
  const painel = document.getElementById("importadorOpenLibrary");
  const abrir = document.getElementById("abrirImportacaoOpenLibrary");
  const voltar = document.getElementById("voltarImportacaoOpenLibrary");
  const cancelar = document.getElementById("cancelarImportacaoOpenLibrary");
  const confirmar = document.getElementById("confirmarImportacaoOpenLibrary");
  const busca = document.getElementById("openLibraryBusca");
  const resultados = document.getElementById("openLibraryResultados");
  const selecaoVazia = document.getElementById("openLibrarySelecaoVazia");
  const detalhes = document.getElementById("openLibraryDetalhes");
  const titulo = document.getElementById("openLibraryTitulo");
  const autores = document.getElementById("openLibraryAutores");
  const descricao = document.getElementById("openLibraryDescricao");
  const alternarDescricao = document.getElementById(
    "alternarDescricaoOpenLibrary",
  );
  const instrucaoEdicoes = document.getElementById(
    "openLibraryInstrucaoEdicoes",
  );
  const ordenacaoEdicoes = document.getElementById(
    "openLibraryOrdenacaoEdicoes",
  );
  const capa = document.getElementById("openLibraryCapa");
  const edicoes = document.getElementById("openLibraryEdicoes");
  const TAMANHO_PAGINA_EDICOES = 20;
  let temporizador;
  let consultaAtual = 0;
  let selecaoAtual = 0;
  let obraSelecionada;
  let edicaoSelecionada;
  let paginaEdicoesAtual = 0;
  let totalPaginasEdicoes = 0;
  let totalItensEdicoes = 0;
  let edicoesCarregadas = [];

  const mensagem = (destino, texto) => {
    if (!destino) return;
    destino.replaceChildren();
    const paragrafo = document.createElement("p");
    paragrafo.className = "importador-externo__mensagem";
    paragrafo.textContent = texto;
    destino.appendChild(paragrafo);
  };

  const criarCapa = (url, tituloObra) => {
    if (!url) return null;
    const imagem = document.createElement("img");
    imagem.src = url;
    imagem.alt = `Capa de ${tituloObra}`;
    imagem.loading = "lazy";
    imagem.referrerPolicy = "no-referrer";
    imagem.addEventListener("error", () => imagem.remove());
    return imagem;
  };

  const resumoObra = (obra) => [
    obra.autores?.join(", "),
    obra.primeiraPublicacao,
    obra.quantidadeEdicoes
      ? `${obra.quantidadeEdicoes} edições`
      : null,
  ].filter(Boolean).join(" · ") || "Sem detalhes adicionais";

  const atualizarDescricao = (texto) => {
    if (!descricao || !alternarDescricao) return;
    const conteudo = texto || "Sem descrição disponível.";
    descricao.textContent = conteudo;
    descricao.classList.remove("is-expanded");
    descricao.classList.toggle(
      "is-collapsible",
      descricaoPrecisaExpansao(conteudo),
    );
    alternarDescricao.setAttribute("aria-expanded", "false");
    alternarDescricao.textContent = "Mostrar mais";
    alternarDescricao.hidden = !descricaoPrecisaExpansao(conteudo);
  };

  const exibirSelecaoVazia = (
    tituloVazio = "Nenhuma obra selecionada",
    detalheVazio = "Os detalhes e as edições aparecerão aqui.",
  ) => {
    if (!selecaoVazia) return;
    selecaoVazia.replaceChildren();
    const icone = document.createElement("i");
    icone.className = "fa-solid fa-book-open";
    icone.setAttribute("aria-hidden", "true");
    const tituloMensagem = document.createElement("strong");
    tituloMensagem.textContent = tituloVazio;
    const detalheMensagem = document.createElement("span");
    detalheMensagem.textContent = detalheVazio;
    selecaoVazia.append(icone, tituloMensagem, detalheMensagem);
  };

  const limparSelecao = () => {
    obraSelecionada = undefined;
    edicaoSelecionada = undefined;
    if (confirmar) confirmar.disabled = true;
    if (selecaoVazia) selecaoVazia.hidden = false;
    exibirSelecaoVazia();
    if (detalhes) detalhes.hidden = true;
    edicoes?.replaceChildren();
    paginaEdicoesAtual = 0;
    totalPaginasEdicoes = 0;
    totalItensEdicoes = 0;
    edicoesCarregadas = [];
    atualizarDescricao("");
  };

  const selecionarEdicao = (edicao, botao) => {
    edicaoSelecionada = edicao;
    edicoes?.querySelectorAll(".open-library-edicao").forEach((item) => {
      const selecionado = item === botao;
      item.classList.toggle("is-selected", selecionado);
      item.setAttribute("aria-pressed", String(selecionado));
    });
    if (confirmar) confirmar.disabled = false;
  };

  const adicionarBotaoCarregarMais = () => {
    if (!edicoes || paginaEdicoesAtual + 1 >= totalPaginasEdicoes) return;
    const botao = document.createElement("button");
    botao.type = "button";
    botao.className = "open-library-carregar-mais";
    botao.textContent = `Carregar mais edições (${edicoesCarregadas.length} de ${totalItensEdicoes})`;
    botao.addEventListener("click", async () => {
      if (!obraSelecionada) return;
      const obraId = obraSelecionada.idExterno;
      const identificadorSelecao = selecaoAtual;
      botao.disabled = true;
      botao.textContent = "Carregando edições...";
      try {
        const proximaPagina = await listarEdicoes(
          obraId,
          paginaEdicoesAtual + 1,
          TAMANHO_PAGINA_EDICOES,
        );
        if (identificadorSelecao !== selecaoAtual
            || obraSelecionada?.idExterno !== obraId) return;
        paginaEdicoesAtual = proximaPagina.pagina;
        totalPaginasEdicoes = proximaPagina.totalPaginas;
        totalItensEdicoes = proximaPagina.totalItens;
        exibirEdicoes(proximaPagina.itens || [], { acrescentar: true });
      } catch (erro) {
        botao.disabled = false;
        botao.textContent = "Tentar carregar mais edições";
        notificar(
          "error",
          erro instanceof Error
            ? erro.message
            : "Não foi possível carregar outras edições.",
          { title: "Falha na consulta", duration: 5000 },
        );
      }
    });
    edicoes.appendChild(botao);
  };

  const renderizarEdicoes = () => {
    if (!edicoes) return;
    edicoes.replaceChildren();
    if (!edicoesCarregadas.length) {
      mensagem(
        edicoes,
        "Nenhuma edição foi encontrada. Volte ao cadastro para inserir os dados manualmente.",
      );
      return;
    }

    ordenarEdicoes(edicoesCarregadas, ordenacaoEdicoes?.value).forEach((edicao) => {
      const botao = document.createElement("button");
      botao.type = "button";
      botao.className = "open-library-edicao";
      const selecionada = edicaoSelecionada?.idExterno === edicao.idExterno;
      botao.classList.toggle("is-selected", selecionada);
      botao.setAttribute("aria-pressed", String(selecionada));
      botao.title = `Identificador Open Library: ${edicao.idExterno}`;
      const rotulo = document.createElement("strong");
      rotulo.textContent = tituloEdicao(edicao);
      const complemento = document.createElement("span");
      complemento.textContent = resumoEdicao(edicao);
      const identificador = document.createElement("small");
      identificador.textContent = identificadorEdicao(edicao);
      botao.append(rotulo, complemento, identificador);
      botao.addEventListener("click", () => selecionarEdicao(edicao, botao));
      edicoes.appendChild(botao);
    });
    adicionarBotaoCarregarMais();
  };

  const exibirEdicoes = (itens, { acrescentar = false } = {}) => {
    if (!acrescentar) {
      edicoesCarregadas = [];
    }
    const porIdentificador = new Map(
      edicoesCarregadas.map((edicao) => [edicao.idExterno, edicao]),
    );
    itens.forEach((edicao) => porIdentificador.set(edicao.idExterno, edicao));
    edicoesCarregadas = [...porIdentificador.values()];
    renderizarEdicoes();
  };

  const preencherDetalhes = (resumo, obra, paginaEdicoes) => {
    obraSelecionada = { ...obra, autores: resumo.autores || [] };
    edicaoSelecionada = undefined;
    if (selecaoVazia) selecaoVazia.hidden = true;
    if (detalhes) detalhes.hidden = false;
    if (titulo) titulo.textContent = obra.titulo;
    if (autores) {
      autores.textContent = resumo.autores?.join(", ") || "Autoria não informada";
    }
    atualizarDescricao(obra.descricao);
    if (capa) {
      capa.hidden = !obra.urlCapa;
      capa.src = obra.urlCapa || "";
      capa.alt = obra.urlCapa ? `Capa de ${obra.titulo}` : "";
    }
    if (confirmar) confirmar.disabled = true;
    paginaEdicoesAtual = paginaEdicoes.pagina;
    totalPaginasEdicoes = paginaEdicoes.totalPaginas;
    totalItensEdicoes = paginaEdicoes.totalItens;
    edicoesCarregadas = [];
    exibirEdicoes(paginaEdicoes.itens || []);
    if (instrucaoEdicoes) {
      instrucaoEdicoes.textContent = paginaEdicoes.itens?.length
        ? "Selecione uma edição para continuar"
        : "Nenhuma edição disponível para seleção";
    }
    if (paginaEdicoes.itens?.length) {
      window.requestAnimationFrame(() => {
        const primeiraEdicao = edicoes?.querySelector(".open-library-edicao");
        primeiraEdicao?.focus({ preventScroll: true });
        edicoes?.scrollIntoView({ behavior: "smooth", block: "nearest" });
      });
    }
  };

  const selecionarObra = async (resumo, botao) => {
    const identificadorSelecao = ++selecaoAtual;
    resultados?.querySelectorAll(".open-library-obra").forEach((item) => {
      item.classList.toggle("is-selected", item === botao);
    });
    limparSelecao();
    if (selecaoVazia) {
      selecaoVazia.hidden = false;
      exibirSelecaoVazia(
        "Carregando obra",
        "Consultando detalhes e edições na Open Library...",
      );
    }
    try {
      const [obra, paginaEdicoes] = await Promise.all([
        detalharObra(resumo.idExterno),
        listarEdicoes(resumo.idExterno, 0, TAMANHO_PAGINA_EDICOES),
      ]);
      if (identificadorSelecao === selecaoAtual) {
        preencherDetalhes(resumo, obra, paginaEdicoes);
      }
    } catch (erro) {
      if (identificadorSelecao !== selecaoAtual) return;
      limparSelecao();
      if (selecaoVazia) {
        exibirSelecaoVazia(
          "Não foi possível carregar",
          erro instanceof Error
            ? erro.message
            : "Não foi possível carregar esta obra.",
        );
      }
    }
  };

  const exibirResultados = (itens) => {
    if (!resultados) return;
    resultados.replaceChildren();
    if (!itens.length) {
      mensagem(resultados, "Nenhuma obra encontrada para esta pesquisa.");
      return;
    }

    itens.forEach((obra) => {
      const botao = document.createElement("button");
      botao.type = "button";
      botao.className = "open-library-obra";
      const imagem = criarCapa(obra.urlCapa, obra.titulo);
      const texto = document.createElement("span");
      const rotulo = document.createElement("strong");
      rotulo.textContent = obra.titulo;
      const complemento = document.createElement("small");
      complemento.textContent = resumoObra(obra);
      texto.append(rotulo, complemento);
      if (imagem) botao.appendChild(imagem);
      botao.appendChild(texto);
      botao.addEventListener("click", () => void selecionarObra(obra, botao));
      resultados.appendChild(botao);
    });
  };

  const consultar = async () => {
    const termo = busca?.value.trim() || "";
    if (!termo.length) {
      resultados?.replaceChildren();
      return;
    }
    const identificador = ++consultaAtual;
    mensagem(resultados, "Pesquisando na Open Library...");
    try {
      const pagina = await pesquisar(termo);
      if (identificador === consultaAtual) {
        exibirResultados(pagina.itens || []);
      }
    } catch (erro) {
      if (identificador === consultaAtual) {
        mensagem(
          resultados,
          erro instanceof Error
            ? erro.message
            : "Não foi possível consultar a Open Library.",
        );
      }
    }
  };

  const resetar = () => {
    clearTimeout(temporizador);
    consultaAtual += 1;
    selecaoAtual += 1;
    if (busca) busca.value = "";
    resultados?.replaceChildren();
    limparSelecao();
  };

  const abrirPainel = () => {
    resetar();
    if (painel) painel.hidden = false;
    dialogo?.classList.add("import-mode");
    window.requestAnimationFrame(() => busca?.focus());
  };

  const fecharPainel = ({ restaurarFoco = true } = {}) => {
    dialogo?.classList.remove("import-mode");
    if (painel) painel.hidden = true;
    if (restaurarFoco) abrir?.focus();
  };

  const confirmarSelecao = async () => {
    if (!obraSelecionada || !edicaoSelecionada) return;
    if (confirmar) confirmar.disabled = true;
    try {
      const edicaoConfirmada = await detalharEdicao(
        obraSelecionada.idExterno,
        edicaoSelecionada.idExterno,
      );
      aoSelecionar({ obra: obraSelecionada, edicao: edicaoConfirmada });
      fecharPainel({ restaurarFoco: false });
    } catch (erro) {
      notificar(
        "error",
        erro instanceof Error
          ? erro.message
          : "Não foi possível confirmar a edição selecionada.",
        { title: "Falha na importação", duration: 6000 },
      );
      if (confirmar) confirmar.disabled = false;
    }
  };

  busca?.addEventListener("input", () => {
    clearTimeout(temporizador);
    temporizador = window.setTimeout(() => void consultar(), 350);
  });
  abrir?.addEventListener("click", abrirPainel);
  voltar?.addEventListener("click", () => fecharPainel());
  cancelar?.addEventListener("click", () => fecharPainel());
  confirmar?.addEventListener("click", () => void confirmarSelecao());
  ordenacaoEdicoes?.addEventListener("change", renderizarEdicoes);
  alternarDescricao?.addEventListener("click", () => {
    const expandida = descricao?.classList.toggle("is-expanded") || false;
    alternarDescricao.setAttribute("aria-expanded", String(expandida));
    alternarDescricao.textContent = expandida ? "Mostrar menos" : "Mostrar mais";
  });

  return {
    estaAberto: () => Boolean(dialogo?.classList.contains("import-mode")),
    fechar: fecharPainel,
    resetar,
  };
}

export {
  criarImportadorOpenLibrary,
  descricaoPrecisaExpansao,
  identificadorEdicao,
  ordenarEdicoes,
  resumoEdicao,
  tituloEdicao,
};
