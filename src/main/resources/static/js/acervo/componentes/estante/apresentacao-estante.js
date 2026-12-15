import { obterAcaoReservaEstante } from "../../regras/regras-reserva-acervo.js";
import { obterUrlCapa } from "../../../compartilhado/utilitarios/recursos.js";
import {
  listarDadosPrincipais,
  listarDetalhesEdicao,
  normalizarTexto,
  resumirDisponibilidadeFisica,
} from "../../regras/regras-exibicao-acervo.js";

const FALLBACK_CAPA = "/img/vazio.gif";

function criarApresentacaoEstante(documento = document) {
  const elementos = {
    capa: documento.getElementById("obraCapa"),
    titulo: documento.getElementById("obraTitulo"),
    subtitulo: documento.getElementById("obraSubtitulo"),
    autor: documento.getElementById("obraAutor"),
    tipo: documento.getElementById("obraTipo"),
    edicao: documento.getElementById("obraEdicao"),
    ano: documento.getElementById("obraAno"),
    isbn: documento.getElementById("obraIsbn"),
    idioma: documento.getElementById("obraIdioma"),
    paginas: documento.getElementById("obraPaginas"),
    cdu: documento.getElementById("obraCdu"),
    volume: documento.getElementById("obraVolume"),
    editora: documento.getElementById("obraEditora"),
    detalhesEdicao: documento.getElementById("obraDetalhesEdicao"),
    disponibilidadeFisica: documento.getElementById(
      "obraDisponibilidadeFisica",
    ),
    quantidadeExemplares: documento.getElementById("obraQuantidadeExemplares"),
    localizacoes: documento.getElementById("obraLocalizacoes"),
    categorias: documento.getElementById("obraCategorias"),
    descricao: documento.getElementById("obraDescricao"),
    disponibilidade: documento.querySelector(".book-actions .primary-btn"),
    disponibilidadeTexto: documento.querySelector(
      ".availability-btn .action-copy strong",
    ),
    compartilhar: documento.querySelector(".book-actions .share-btn"),
  };

  function texto(valor, fallback = "") {
    return normalizarTexto(valor) || fallback;
  }

  function listaDeNomes(lista) {
    if (!Array.isArray(lista)) return [];

    return lista
      .map((item) => {
        if (typeof item === "string") return item.trim();
        if (item && typeof item === "object") {
          return String(item.nome || "").trim();
        }
        return "";
      })
      .filter(Boolean);
  }

  function atualizarCampo(seletor, elemento, valor) {
    const linha = documento.querySelector(seletor);
    const textoCampo = texto(valor);

    if (elemento) elemento.textContent = textoCampo;
    if (linha) linha.hidden = !textoCampo;
  }

  function renderizarCategorias(categorias) {
    if (!elementos.categorias) return;

    elementos.categorias.replaceChildren();
    const nomes = listaDeNomes(categorias);

    if (nomes.length === 0) {
      const vazio = documento.createElement("span");
      vazio.className = "tag";
      vazio.textContent = "Sem assuntos cadastrados";
      elementos.categorias.appendChild(vazio);
      return;
    }

    nomes.forEach((nome) => {
      const tag = documento.createElement("span");
      tag.className = "tag";
      tag.textContent = nome;
      elementos.categorias.appendChild(tag);
    });
  }

  function renderizarDadosPrincipais(obra) {
    const valores = new Map(
      listarDadosPrincipais(obra).map((dado) => [dado.campo, dado.valor]),
    );

    atualizarCampo('[data-book-field="tipo"]', elementos.tipo, valores.get("tipo"));
    atualizarCampo('[data-book-field="ano"]', elementos.ano, valores.get("ano"));
    atualizarCampo('[data-book-field="isbn"]', elementos.isbn, valores.get("isbn"));
    atualizarCampo(
      '[data-book-field="paginas"]',
      elementos.paginas,
      valores.get("paginas"),
    );
    atualizarCampo('[data-book-field="cdu"]', elementos.cdu, valores.get("cdu"));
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

  function aplicarStatus(obra, { ocupado = false, reservando = false } = {}) {
    const botao = elementos.disponibilidade;
    if (!botao) return;

    const acao = obterAcaoReservaEstante(obra);
    const verificar = acao === "verificar";
    const podeReservar = acao === "reservar";
    const reservaDaSessao = acao === "cancelar" || acao === "reservada";
    const textoAcao = ocupado ? (reservando ? "Reservando..." : "Verificando...")
      : verificar ? "Verificar reserva"
        : reservaDaSessao ? "Obra reservada"
          : podeReservar ? "Reservar retirada" : "Obra indisponível";

    if (elementos.disponibilidadeTexto) {
      elementos.disponibilidadeTexto.textContent = textoAcao;
    }
    botao.dataset.acao = verificar ? "verificar" : podeReservar ? "reservar" : "nenhuma";
    botao.dataset.status = verificar ? "DESCONHECIDO" : reservaDaSessao ? "RESERVADO"
      : !podeReservar && obra?.status === "DISPONIVEL" ? "DESCONHECIDO"
        : obra?.status || "DESCONHECIDO";
    botao.type = "button";
    botao.disabled = ocupado || (!podeReservar && !verificar);
    if (ocupado) botao.setAttribute("aria-busy", "true");
    else botao.removeAttribute("aria-busy");
    botao.setAttribute("aria-label", ocupado ? textoAcao
      : verificar ? "Verificar suas reservas antes de solicitar esta obra"
        : podeReservar ? "Reservar esta obra para retirada presencial"
          : reservaDaSessao ? "Esta obra já está reservada por você."
            : textoAcao + ". Situação atual: " + formatarStatus(obra?.status));
  }

  function renderizarObra(obra) {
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
      elementos.capa.src = obterUrlCapa(obra.nomeArquivoCapa, FALLBACK_CAPA);
      elementos.capa.alt = `Capa da obra ${titulo}`;
      elementos.capa.onerror = () => {
        elementos.capa.onerror = null;
        elementos.capa.src = FALLBACK_CAPA;
      };
    }

    renderizarCategorias(obra.categorias);
    renderizarDisponibilidade(obra.disponibilidade);
    aplicarStatus(obra);
    documento.title = `${titulo} | Biblioteca Municipal`;
  }

  function renderizarErro() {
    if (elementos.titulo) elementos.titulo.textContent = "Obra não encontrada";
    if (elementos.autor) {
      elementos.autor.textContent = "Não foi possível carregar os dados";
    }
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
      elementos.disponibilidade.dataset.acao = "nenhuma";
      elementos.disponibilidade.removeAttribute("aria-busy");
    }
  }

  return {
    aplicarStatus,
    elementos,
    renderizarDisponibilidade,
    renderizarErro,
    renderizarObra,
  };
}

export { criarApresentacaoEstante };
