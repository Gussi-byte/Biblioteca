function criarSeletorCatalogo({
  pesquisarObras,
  listarEdicoes,
  aoSelecionarObra,
  aoSelecionarEdicao,
  aoLimparEdicao,
  aoLimpar,
}) {
  const busca = document.getElementById("catalogoBusca");
  const resultados = document.getElementById("catalogoResultados");
  const selecao = document.getElementById("catalogoSelecaoAtual");
  const nomeSelecionado = document.getElementById("catalogoObraSelecionada");
  const edicoes = document.getElementById("catalogoEdicoes");
  const obraId = document.getElementById("obra-bibliografica-id");
  const edicaoId = document.getElementById("edicao-catalogo-id");
  const limpar = document.getElementById("limparSelecaoCatalogo");
  let temporizador;
  let consultaAtual = 0;

  const definirMensagem = (mensagem) => {
    if (!resultados) return;
    resultados.replaceChildren();
    const texto = document.createElement("p");
    texto.className = "catalogo-mensagem";
    texto.textContent = mensagem;
    resultados.appendChild(texto);
  };

  const resumoObra = (obra) => {
    const detalhes = [obra.autores?.join(", "), obra.tipo]
      .filter(Boolean)
      .join(" · ");
    return detalhes || "Sem autoria informada";
  };

  const resumoEdicao = (edicao) => [
    edicao.numeroEdicao,
    edicao.volume,
    edicao.editora,
    edicao.anoPublicacao,
    edicao.isbn ? `ISBN ${edicao.isbn}` : null,
  ].filter(Boolean).join(" · ") || "Edição sem detalhes adicionais";

  const criarOpcao = (titulo, detalhe, classe, aoClicar) => {
    const botao = document.createElement("button");
    botao.type = "button";
    botao.className = classe;
    const rotulo = document.createElement("strong");
    rotulo.textContent = titulo;
    const descricao = document.createElement("span");
    descricao.textContent = detalhe;
    botao.append(rotulo, descricao);
    botao.addEventListener("click", aoClicar);
    return botao;
  };

  const selecionarEdicao = (edicao, botao) => {
    if (edicaoId) edicaoId.value = edicao.id;
    edicoes?.querySelectorAll(".catalogo-edicao-item")
      .forEach((item) => item.classList.toggle("is-selected", item === botao));
    aoSelecionarEdicao(edicao);
  };

  const exibirEdicoes = (itens) => {
    if (!edicoes) return;
    edicoes.replaceChildren();
    edicoes.hidden = false;
    if (!itens.length) {
      const mensagem = document.createElement("p");
      mensagem.className = "catalogo-mensagem";
      mensagem.textContent = "Nenhuma edição cadastrada. Preencha uma nova abaixo.";
      edicoes.appendChild(mensagem);
      return;
    }

    const novaEdicao = criarOpcao(
      "Cadastrar uma nova edição",
      "Preencher os dados bibliográficos abaixo",
      "catalogo-edicao-item",
      () => {
        if (edicaoId) edicaoId.value = "";
        edicoes.querySelectorAll(".catalogo-edicao-item")
          .forEach((item) => item.classList.toggle("is-selected", item === novaEdicao));
        aoLimparEdicao();
      },
    );
    novaEdicao.classList.add("is-selected");
    edicoes.appendChild(novaEdicao);

    itens.forEach((edicao) => {
      const botao = criarOpcao(
        edicao.numeroEdicao || `Edição #${edicao.id}`,
        resumoEdicao(edicao),
        "catalogo-edicao-item",
        () => selecionarEdicao(edicao, botao),
      );
      edicoes.appendChild(botao);
    });
  };

  const selecionarObra = async (obra) => {
    if (obraId) obraId.value = obra.id;
    if (edicaoId) edicaoId.value = "";
    if (nomeSelecionado) nomeSelecionado.textContent = obra.titulo;
    if (selecao) selecao.hidden = false;
    if (resultados) resultados.replaceChildren();
    aoSelecionarObra(obra);

    if (edicoes) {
      edicoes.hidden = false;
      edicoes.replaceChildren();
      definirMensagemEdicoes("Carregando edições...");
    }
    try {
      exibirEdicoes(await listarEdicoes(obra.id));
    } catch (erro) {
      definirMensagemEdicoes(erro instanceof Error
        ? erro.message
        : "Não foi possível carregar as edições.");
    }
  };

  const definirMensagemEdicoes = (mensagem) => {
    if (!edicoes) return;
    edicoes.replaceChildren();
    edicoes.hidden = false;
    const texto = document.createElement("p");
    texto.className = "catalogo-mensagem";
    texto.textContent = mensagem;
    edicoes.appendChild(texto);
  };

  const exibirResultados = (itens) => {
    if (!resultados) return;
    resultados.replaceChildren();
    if (!itens.length) {
      definirMensagem("Nenhuma obra encontrada. Continue com um cadastro novo.");
      return;
    }
    itens.forEach((obra) => resultados.appendChild(criarOpcao(
      obra.titulo,
      resumoObra(obra),
      "catalogo-resultado",
      () => void selecionarObra(obra),
    )));
  };

  const consultar = async () => {
    const termo = busca?.value.trim() || "";
    if (termo.length < 2) {
      resultados?.replaceChildren();
      return;
    }
    const consulta = ++consultaAtual;
    definirMensagem("Buscando no catálogo...");
    try {
      const pagina = await pesquisarObras(termo);
      if (consulta === consultaAtual) exibirResultados(pagina.itens || []);
    } catch (erro) {
      if (consulta === consultaAtual) {
        definirMensagem(erro instanceof Error
          ? erro.message
          : "Não foi possível consultar o catálogo.");
      }
    }
  };

  const resetar = () => {
    clearTimeout(temporizador);
    consultaAtual += 1;
    if (busca) busca.value = "";
    if (obraId) obraId.value = "";
    if (edicaoId) edicaoId.value = "";
    if (selecao) selecao.hidden = true;
    if (resultados) resultados.replaceChildren();
    if (edicoes) {
      edicoes.replaceChildren();
      edicoes.hidden = true;
    }
    aoLimpar();
  };

  busca?.addEventListener("input", () => {
    clearTimeout(temporizador);
    temporizador = window.setTimeout(() => void consultar(), 300);
  });
  limpar?.addEventListener("click", resetar);

  return { resetar };
}

export { criarSeletorCatalogo };
