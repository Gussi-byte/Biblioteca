import { toast } from "../compartilhado/componentes/toast.js";

(() => {
  "use strict";

  /* =====================================================
     ESTANTE — DETALHES DA OBRA

     Responsabilidades deste arquivo:
     - identificar a obra pela rota /estante/{id};
     - consultar /api/acervo/{id};
     - preencher os dados da página;
     - tratar capa, autores, categorias e campos ausentes;
     - apresentar a disponibilidade atual;
     - permitir compartilhamento da obra.

     IMPORTANTE:
     O menu responsivo NÃO é duplicado aqui. Ele continua sendo
     controlado por /js/compartilhado/componentes/header.js, já carregado pelo
     estante.html. Assim evitamos dois listeners disputando o mesmo
     menu no mobile/laptop.
  ===================================================== */

  const FALLBACK_CAPA = "/img/vazio.gif";

  const elementos = {
    capa: document.getElementById("obraCapa"),
    titulo: document.getElementById("obraTitulo"),
    autor: document.getElementById("obraAutor"),
    edicao: document.getElementById("obraEdicao"),
    ano: document.getElementById("obraAno"),
    isbn: document.getElementById("obraIsbn"),
    idioma: document.getElementById("obraIdioma"),
    paginas: document.getElementById("obraPaginas"),
    volume: document.getElementById("obraVolume"),
    categorias: document.getElementById("obraCategorias"),
    descricao: document.getElementById("obraDescricao"),
    disponibilidade: document.querySelector(".book-actions .primary-btn"),
    compartilhar: document.querySelector(".book-actions .share-btn"),
  };

  function obterIdDaObra() {
    // Formato principal usado pelo acervo atual: /estante/123
    const partes = window.location.pathname.split("/").filter(Boolean);
    const indiceEstante = partes.lastIndexOf("estante");

    if (indiceEstante >= 0 && partes[indiceEstante + 1]) {
      const id = Number(partes[indiceEstante + 1]);
      if (Number.isInteger(id) && id > 0) return id;
    }

    // Compatibilidade com links antigos: /estante?id=123 ou ?obraId=123
    const params = new URLSearchParams(window.location.search);
    const idQuery = Number(params.get("id") || params.get("obraId"));

    return Number.isInteger(idQuery) && idQuery > 0 ? idQuery : null;
  }

  function texto(valor, fallback = "-") {
    if (valor === null || valor === undefined) return fallback;

    const normalizado = String(valor).trim();
    return normalizado ? normalizado : fallback;
  }

  function listaDeNomes(lista) {
    if (!Array.isArray(lista)) return [];

    return lista
      .map((item) => {
        if (typeof item === "string") return item.trim();
        if (item && typeof item === "object")
          return String(item.nome || "").trim();
        return "";
      })
      .filter(Boolean);
  }

  function caminhoDaCapa(nomeArquivo) {
    const nome = texto(nomeArquivo, "");
    return nome ? `/uploads/${encodeURIComponent(nome)}` : FALLBACK_CAPA;
  }

  function formatarStatus(status) {
    const mapa = {
      DISPONIVEL: "Disponível",
      RESERVADO: "Reservado",
      EMPRESTADO: "Emprestado",
      REVISAO: "Em revisão",
      RASCUNHO: "Indisponível",
    };

    return mapa[status] || "Consultar disponibilidade";
  }

  function aplicarStatus(status) {
    const botao = elementos.disponibilidade;
    if (!botao) return;

    botao.textContent = formatarStatus(status);
    botao.dataset.status = status || "DESCONHECIDO";

    // O botão desta tela é informativo. Reserva continua sendo feita
    // pelo fluxo próprio do Acervo, evitando duplicar regra de negócio.
    botao.type = "button";
    botao.setAttribute(
      "aria-label",
      `Situação da obra: ${formatarStatus(status)}`,
    );
  }

  function renderizarCategorias(categorias) {
    if (!elementos.categorias) return;

    elementos.categorias.replaceChildren();

    const nomes = listaDeNomes(categorias);

    if (nomes.length === 0) {
      const vazio = document.createElement("span");
      vazio.className = "tag";
      vazio.textContent = "Sem assuntos cadastrados";
      elementos.categorias.appendChild(vazio);
      return;
    }

    nomes.forEach((nome) => {
      const tag = document.createElement("span");
      tag.className = "tag";
      tag.textContent = nome;
      elementos.categorias.appendChild(tag);
    });
  }

  function renderizarObra(obra) {
    const autores = listaDeNomes(obra.autores);
    const titulo = texto(obra.titulo, "Obra sem título");

    if (elementos.titulo) elementos.titulo.textContent = titulo;
    if (elementos.autor) {
      elementos.autor.textContent = autores.length
        ? autores.join(", ")
        : "Autor não informado";
    }

    if (elementos.edicao) elementos.edicao.textContent = texto(obra.edicao);
    if (elementos.ano) elementos.ano.textContent = texto(obra.anoPublicacao);
    if (elementos.isbn) elementos.isbn.textContent = texto(obra.isbn);
    if (elementos.idioma) elementos.idioma.textContent = texto(obra.idioma);
    if (elementos.paginas) {
      elementos.paginas.textContent = texto(obra.quantidadePaginas);
    }
    if (elementos.volume) elementos.volume.textContent = texto(obra.volume);

    if (elementos.descricao) {
      elementos.descricao.textContent = texto(
        obra.descricao,
        "Descrição não informada.",
      );
    }

    if (elementos.capa) {
      elementos.capa.src = caminhoDaCapa(obra.nomeArquivoCapa);
      elementos.capa.alt = `Capa da obra ${titulo}`;
      elementos.capa.onerror = () => {
        elementos.capa.onerror = null;
        elementos.capa.src = FALLBACK_CAPA;
      };
    }

    renderizarCategorias(obra.categorias);
    aplicarStatus(obra.status);

    document.title = `${titulo} | Biblioteca Municipal`;
  }

  function renderizarErro(mensagem) {
    console.error(mensagem);

    if (elementos.titulo) elementos.titulo.textContent = "Obra não encontrada";
    if (elementos.autor)
      elementos.autor.textContent = "Não foi possível carregar os dados";
    if (elementos.descricao) {
      elementos.descricao.textContent =
        "Não foi possível carregar os detalhes desta obra. Volte ao acervo e tente novamente.";
    }
    if (elementos.capa) elementos.capa.src = FALLBACK_CAPA;
    if (elementos.categorias) elementos.categorias.replaceChildren();
    if (elementos.disponibilidade) {
      elementos.disponibilidade.textContent = "Indisponível";
      elementos.disponibilidade.disabled = true;
    }
  }

  async function carregarObra() {
    const obraId = obterIdDaObra();

    if (!obraId) {
      renderizarErro("ID da obra ausente ou inválido na URL.");
      return;
    }

    try {
      const resposta = await fetch(`/api/acervo/${obraId}`, {
        method: "GET",
        headers: {
          Accept: "application/json",
        },
      });

      if (resposta.status === 404) {
        throw new Error(`Obra ${obraId} não encontrada.`);
      }

      if (!resposta.ok) {
        throw new Error(`Falha ao carregar a obra. HTTP ${resposta.status}.`);
      }

      const obra = await resposta.json();
      renderizarObra(obra);
    } catch (erro) {
      renderizarErro(erro instanceof Error ? erro.message : String(erro));
    }
  }

  async function compartilharObra() {
    const titulo =
      elementos.titulo?.textContent?.trim() || "Obra da biblioteca";
    const dados = {
      title: titulo,
      text: `Confira esta obra no acervo da Biblioteca Municipal: ${titulo}`,
      url: window.location.href,
    };

    try {
      if (navigator.share) {
        await navigator.share(dados);
        return;
      }

      await navigator.clipboard.writeText(window.location.href);

      toast.success("Link da obra copiado.");
    } catch (erro) {
      // AbortError ocorre quando o próprio usuário fecha o compartilhamento.
      if (erro?.name !== "AbortError") {
        console.error("Não foi possível compartilhar a obra:", erro);
      }
    }
  }

  function iniciarEstante() {
    elementos.compartilhar?.addEventListener("click", compartilharObra);
    carregarObra();
  }

  if (document.readyState === "loading") {
    document.addEventListener("DOMContentLoaded", iniciarEstante, {
      once: true,
    });
  } else {
    iniciarEstante();
  }
})();
