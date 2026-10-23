import { toast } from "../compartilhado/componentes/toast.js";
import { requisicaoComCsrf } from "../compartilhado/api/csrf.js";
import { lerRespostaHttp } from "../compartilhado/api/http.js";
import { compartilharOuCopiar } from "../compartilhado/utilitarios/compartilhamento.js";
import { listarMinhasReservas } from "../reserva/api/api-minhas-reservas.js";
import { obterIdsDeObrasReservadas } from "../reserva/regras/regras-reservas.js";
import {
  listarDadosPrincipais,
  listarDetalhesEdicao,
  normalizarTexto,
  resumirDisponibilidadeFisica,
} from "./regras/regras-exibicao-acervo.js";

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
  let obraAtual = null;

  const elementos = {
    capa: document.getElementById("obraCapa"),
    titulo: document.getElementById("obraTitulo"),
    subtitulo: document.getElementById("obraSubtitulo"),
    autor: document.getElementById("obraAutor"),
    tipo: document.getElementById("obraTipo"),
    edicao: document.getElementById("obraEdicao"),
    ano: document.getElementById("obraAno"),
    isbn: document.getElementById("obraIsbn"),
    idioma: document.getElementById("obraIdioma"),
    paginas: document.getElementById("obraPaginas"),
    cdu: document.getElementById("obraCdu"),
    volume: document.getElementById("obraVolume"),
    editora: document.getElementById("obraEditora"),
    detalhesEdicao: document.getElementById("obraDetalhesEdicao"),
    disponibilidadeFisica: document.getElementById(
      "obraDisponibilidadeFisica",
    ),
    quantidadeExemplares: document.getElementById(
      "obraQuantidadeExemplares",
    ),
    localizacoes: document.getElementById("obraLocalizacoes"),
    categorias: document.getElementById("obraCategorias"),
    descricao: document.getElementById("obraDescricao"),
    disponibilidade: document.querySelector(".book-actions .primary-btn"),
    disponibilidadeTexto: document.querySelector(
      ".availability-btn .action-copy strong",
    ),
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

  function texto(valor, fallback = "") {
    return normalizarTexto(valor) || fallback;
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

  function aplicarStatus(status, disponibilidade) {
    const botao = elementos.disponibilidade;
    if (!botao) return;

    const statusFormatado = formatarStatus(status);
    const resumo = resumirDisponibilidadeFisica(disponibilidade);
    const podeReservar = resumo.podeReservar;
    const reservaDaSessao =
      status === "RESERVADO" && obraAtual?.reservadaPeloUsuario;
    const textoAcao = podeReservar
      ? "Reservar retirada"
      : reservaDaSessao
        ? "Obra reservada"
        : "Obra indisponível";

    if (elementos.disponibilidadeTexto) {
      elementos.disponibilidadeTexto.textContent = textoAcao;
    }
    botao.dataset.status =
      !podeReservar && status === "DISPONIVEL"
        ? "DESCONHECIDO"
        : status || "DESCONHECIDO";
    botao.type = "button";
    botao.disabled = !podeReservar;
    botao.removeAttribute("aria-busy");
    botao.setAttribute(
      "aria-label",
      podeReservar
        ? "Reservar esta obra para retirada presencial"
        : `${textoAcao}. Situação atual: ${statusFormatado}`,
    );
  }

  function renderizarDisponibilidade(disponibilidade) {
    if (!disponibilidade || !elementos.disponibilidadeFisica) return;

    const resumo = resumirDisponibilidadeFisica(disponibilidade);

    if (elementos.quantidadeExemplares) {
      elementos.quantidadeExemplares.textContent = resumo.textoExemplares;
    }

    if (elementos.localizacoes) {
      elementos.localizacoes.textContent = resumo.localizacoes.length
        ? resumo.localizacoes.join(" · ")
        : "Não registrado";
    }

    elementos.disponibilidadeFisica.hidden = false;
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

  function atualizarCampo(seletor, elemento, valor) {
    const linha = document.querySelector(seletor);
    const textoCampo = texto(valor);

    if (elemento) elemento.textContent = textoCampo;
    if (linha) linha.hidden = !textoCampo;
  }

  function renderizarDetalhesEdicao(obra) {
    const detalhes = listarDetalhesEdicao(obra);
    const valores = new Map(
      detalhes.map((detalhe) => [detalhe.campo, detalhe.valor]),
    );

    atualizarCampo(
      '[data-edition-field="edicao"]',
      elementos.edicao,
      valores.get("edicao"),
    );
    atualizarCampo(
      '[data-edition-field="volume"]',
      elementos.volume,
      valores.get("volume"),
    );
    atualizarCampo(
      '[data-edition-field="editora"]',
      elementos.editora,
      valores.get("editora"),
    );
    atualizarCampo(
      '[data-edition-field="idioma"]',
      elementos.idioma,
      valores.get("idioma"),
    );

    if (elementos.detalhesEdicao) {
      elementos.detalhesEdicao.hidden = detalhes.length === 0;
    }
  }

  function renderizarDadosPrincipais(obra) {
    const valores = new Map(
      listarDadosPrincipais(obra).map((dado) => [dado.campo, dado.valor]),
    );

    atualizarCampo(
      '[data-book-field="tipo"]',
      elementos.tipo,
      valores.get("tipo"),
    );
    atualizarCampo(
      '[data-book-field="ano"]',
      elementos.ano,
      valores.get("ano"),
    );
    atualizarCampo(
      '[data-book-field="isbn"]',
      elementos.isbn,
      valores.get("isbn"),
    );
    atualizarCampo(
      '[data-book-field="paginas"]',
      elementos.paginas,
      valores.get("paginas"),
    );
    atualizarCampo(
      '[data-book-field="cdu"]',
      elementos.cdu,
      valores.get("cdu"),
    );
  }

  function renderizarObra(obra) {
    obraAtual = obra;
    const autores = listaDeNomes(obra.autores);
    const titulo = texto(obra.titulo, "Obra sem título");

    if (elementos.titulo) elementos.titulo.textContent = titulo;
    atualizarCampo("#obraSubtitulo", elementos.subtitulo, obra.subtitulo);
    if (elementos.autor) {
      elementos.autor.textContent = autores.length
        ? autores.join(", ")
        : "Autor não informado";
    }

    renderizarDadosPrincipais(obra);
    renderizarDetalhesEdicao(obra);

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
    renderizarDisponibilidade(obra.disponibilidade);
    aplicarStatus(obra.status, obra.disponibilidade);

    document.title = `${titulo} | Biblioteca Municipal`;
  }

  async function reservarObra() {
    const botao = elementos.disponibilidade;
    const obraId = Number(obraAtual?.id);

    if (!botao || botao.disabled || !Number.isInteger(obraId)) return;

    botao.disabled = true;
    botao.setAttribute("aria-busy", "true");
    if (elementos.disponibilidadeTexto) {
      elementos.disponibilidadeTexto.textContent = "Reservando...";
    }

    try {
      const resposta = await requisicaoComCsrf("/api/reservas", {
        method: "POST",
        headers: {
          "Content-Type": "application/json",
          Accept: "application/json",
        },
        body: JSON.stringify({ obraId }),
      });

      await lerRespostaHttp(resposta, {
        mensagemPadrao: "Não foi possível realizar a reserva.",
        redirecionarParaLogin: true,
      });

      obraAtual.status = "RESERVADO";
      obraAtual.reservadaPeloUsuario = true;
      if (obraAtual.disponibilidade) {
        obraAtual.disponibilidade.exemplaresDisponiveis = Math.max(
          0,
          Number(obraAtual.disponibilidade.exemplaresDisponiveis) - 1,
        );
        obraAtual.disponibilidade.podeReservar = false;
        renderizarDisponibilidade(obraAtual.disponibilidade);
      }
      aplicarStatus(obraAtual.status, obraAtual.disponibilidade);
      toast.success(
        "Reserva solicitada. Acompanhe a confirmação antes da retirada.",
      );
    } catch (erro) {
      console.error("Não foi possível reservar a obra:", erro);
      aplicarStatus(obraAtual?.status, obraAtual?.disponibilidade);
      toast.error(erro?.message || "Não foi possível realizar a reserva.");
    }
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
      if (elementos.disponibilidadeTexto) {
        elementos.disponibilidadeTexto.textContent = "Obra indisponível";
      }
      elementos.disponibilidade.dataset.status = "DESCONHECIDO";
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
      obra.reservadaPeloUsuario = await verificarReservaDaSessao(obra.id);
      renderizarObra(obra);
    } catch (erro) {
      renderizarErro(erro instanceof Error ? erro.message : String(erro));
    }
  }

  async function verificarReservaDaSessao(obraId) {
    if (document.body.dataset.usuarioAutenticado !== "true") return false;

    try {
      const reservas = await listarMinhasReservas();
      return obterIdsDeObrasReservadas(reservas).has(Number(obraId));
    } catch (erro) {
      console.warn("Não foi possível identificar a reserva da sessão:", erro);
      return false;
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
      const resultado = await compartilharOuCopiar(dados, {
        compartilhar:
          typeof navigator.share === "function"
            ? navigator.share.bind(navigator)
            : null,
        copiar:
          typeof navigator.clipboard?.writeText === "function"
            ? navigator.clipboard.writeText.bind(navigator.clipboard)
            : null,
      });

      if (resultado === "copiado") toast.success("Link da obra copiado.");
    } catch (erro) {
      // AbortError ocorre quando o próprio usuário fecha o compartilhamento.
      if (erro?.name !== "AbortError") {
        console.error("Não foi possível compartilhar a obra:", erro);
        toast.error(
          erro?.message || "Não foi possível compartilhar o link da obra.",
        );
      }
    }
  }

  function iniciarEstante() {
    elementos.compartilhar?.addEventListener("click", compartilharObra);
    elementos.disponibilidade?.addEventListener("click", reservarObra);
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
