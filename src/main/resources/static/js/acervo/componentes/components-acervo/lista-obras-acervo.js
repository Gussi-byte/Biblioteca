import { escaparHtml } from "../../../compartilhado/utilitarios/textos.js";
import {
  calcularPaginacao,
  listarPaginasVisiveis,
  montarIdentificadorEdicao,
} from "../../regras/regras-exibicao-acervo.js";

function criarListaObrasAcervo({
  elementoLista,
  elementoContador,
  seletorItensPorPagina,
  paginacao,
  paginas,
  botaoAnterior,
  botaoProximo,
  resumoPaginacao,
  aoReservar,
}) {
  let paginaAtual = 1;
  let resultadosAtuais = [];
  const descricoesExpandidas = new Set();

  function criarDisponibilidade(obra) {
    if (obra.status === "DISPONIVEL") {
      return `
        <span class="availability available">
          <i class="fa-solid fa-circle"></i>
          Livre
        </span>
      `;
    }

    const texto =
      obra.status === "RESERVADO" && obra.reservadaPeloUsuario
        ? "Reservado"
        : obra.status === "EMPRESTADO"
          ? "Emprestado"
          : "Indisponível";

    return `
      <span class="availability unavailable">
        <i class="fa-solid fa-circle"></i>
        ${texto}
      </span>
    `;
  }

  function criarAcao(obra) {
    if (obra.status === "DISPONIVEL") {
      return `
        <button
          type="button"
          class="button-reserve"
          data-obra-id="${escaparHtml(obra.id)}"
        >
          <i class="fa-regular fa-bookmark"></i>
          <span>Reservar</span>
        </button>
      `;
    }

    const reservadaPeloUsuario =
      obra.status === "RESERVADO" && obra.reservadaPeloUsuario;

    return `
      <button
        type="button"
        class="button-queue"
        disabled
        aria-disabled="true"
      >
        <i class="${
          reservadaPeloUsuario
            ? "fa-regular fa-bookmark"
            : "fa-solid fa-ban"
        }"></i>
        ${reservadaPeloUsuario ? "Reservado" : "Indisponível"}
      </button>
    `;
  }

  function atualizarPaginacao(dados, possuiResultados) {
    if (
      !paginacao ||
      !paginas ||
      !botaoAnterior ||
      !botaoProximo ||
      !resumoPaginacao
    ) {
      return;
    }

    paginacao.hidden = !possuiResultados;
    botaoAnterior.disabled = dados.paginaAtual === 1;
    botaoProximo.disabled = dados.paginaAtual === dados.totalPaginas;
    resumoPaginacao.textContent = `Página ${dados.paginaAtual} de ${dados.totalPaginas}`;
    paginas.innerHTML = "";

    let paginaAnterior = 0;

    listarPaginasVisiveis(dados.paginaAtual, dados.totalPaginas).forEach(
      (numeroPagina) => {
        if (paginaAnterior && numeroPagina - paginaAnterior > 1) {
          paginas.insertAdjacentHTML(
            "beforeend",
            '<span class="pagination-ellipsis" aria-hidden="true">…</span>',
          );
        }

        const ativa = numeroPagina === dados.paginaAtual;

        paginas.insertAdjacentHTML(
          "beforeend",
          `
            <button
              type="button"
              class="${ativa ? "active" : ""}"
              data-pagina="${numeroPagina}"
              aria-label="Ir para a página ${numeroPagina}"
              ${ativa ? 'aria-current="page"' : ""}
            >
              ${numeroPagina}
            </button>
          `,
        );

        paginaAnterior = numeroPagina;
      },
    );
  }

  function atualizarDescricoesLongas() {
    elementoLista
      .querySelectorAll(".book-description-block")
      .forEach((bloco) => {
        const descricao = bloco.querySelector(".book-description");
        const botao = bloco.querySelector(".book-description-toggle");

        if (!descricao || !botao) return;

        const obraId = bloco.dataset.obraId;
        descricao.classList.add("is-collapsed");

        const possuiConteudoOculto =
          descricao.scrollHeight > descricao.clientHeight + 1;

        botao.hidden = !possuiConteudoOculto;

        if (!possuiConteudoOculto) {
          descricoesExpandidas.delete(obraId);
          botao.setAttribute("aria-expanded", "false");
          return;
        }

        const expandida = descricoesExpandidas.has(obraId);
        descricao.classList.toggle("is-collapsed", !expandida);
        botao.setAttribute("aria-expanded", String(expandida));
        botao.textContent = expandida ? "Mostrar menos" : "Mostrar mais";
      });
  }

  function criarCard(obra, numeroResultado) {
    const tags = (obra.categorias ?? [])
      .map((categoria) => `<span>${escaparHtml(categoria)}</span>`)
      .join("");
    const obraId = encodeURIComponent(String(obra.id));
    const identificadorEdicao = montarIdentificadorEdicao(obra);
    const resumoEdicao = identificadorEdicao
      ? `<p class="book-edition">${escaparHtml(identificadorEdicao)}</p>`
      : "";

    return `
      <article class="book-card">
        <span class="result-number">${numeroResultado}</span>

        <div class="book-cover">
          <img
            src="${escaparHtml(obra.capa)}"
            alt="Capa da obra ${escaparHtml(obra.titulo)}"
          />
        </div>

        <div class="book-information">
          <div class="book-heading">
            <div>
              <a href="/estante/${obraId}" class="book-title">
                ${escaparHtml(obra.titulo)}
              </a>
              <p class="book-author">${escaparHtml(obra.autor)}</p>
              ${resumoEdicao}
            </div>
            ${criarDisponibilidade(obra)}
          </div>

          <div class="book-metadata">
            <span>
              <i class="fa-solid fa-book-open"></i>
              ${escaparHtml(obra.tipo)}
            </span>
            <span>
              <i class="fa-regular fa-calendar"></i>
              ${escaparHtml(obra.ano ?? "Ano não informado")}
            </span>
            <span class="obra-isbn">
              <i class="fa-solid fa-barcode"></i>
              ISBN: ${escaparHtml(obra.isbn)}
            </span>
          </div>

          <div class="book-description-block" data-obra-id="${escaparHtml(
            obra.id,
          )}">
            <p class="book-description is-collapsed">
              ${escaparHtml(obra.descricao)}
            </p>
            <button
              type="button"
              class="book-description-toggle"
              aria-expanded="false"
              hidden
            >
              Mostrar mais
            </button>
          </div>

          <div class="book-footer">
            <div class="book-tags">${tags}</div>
            <div class="book-actions">
              <a href="/estante/${obraId}" class="button-details">
                <i class="fa-solid fa-circle-info"></i>
                Detalhes
              </a>
              ${criarAcao(obra)}
            </div>
          </div>
        </div>
      </article>
    `;
  }

  function renderizar(lista, { reiniciarPagina = false } = {}) {
    resultadosAtuais = lista;
    elementoLista.innerHTML = "";

    if (reiniciarPagina) paginaAtual = 1;

    const limite = Number(seletorItensPorPagina?.value ?? lista.length);
    const dados = calcularPaginacao(lista.length, limite, paginaAtual);
    paginaAtual = dados.paginaAtual;

    atualizarPaginacao(dados, lista.length > 0);
    elementoContador.textContent = `${lista.length} resultado${
      lista.length !== 1 ? "s" : ""
    } encontrado${lista.length !== 1 ? "s" : ""}`;

    if (lista.length === 0) {
      elementoLista.innerHTML = `
        <div class="no-results">Nenhuma obra encontrada.</div>
      `;
      return;
    }

    lista
      .slice(dados.inicio, dados.fim)
      .forEach((obra, indice) =>
        elementoLista.insertAdjacentHTML(
          "beforeend",
          criarCard(obra, dados.inicio + indice + 1),
        ),
      );

    requestAnimationFrame(atualizarDescricoesLongas);
  }

  seletorItensPorPagina?.addEventListener("change", () => {
    renderizar(resultadosAtuais, { reiniciarPagina: true });
  });

  botaoAnterior?.addEventListener("click", () => {
    paginaAtual -= 1;
    renderizar(resultadosAtuais);
  });

  botaoProximo?.addEventListener("click", () => {
    paginaAtual += 1;
    renderizar(resultadosAtuais);
  });

  paginas?.addEventListener("click", (evento) => {
    const botao = evento.target.closest("[data-pagina]");
    if (!botao) return;

    paginaAtual = Number(botao.dataset.pagina);
    renderizar(resultadosAtuais);
  });

  elementoLista.addEventListener("click", async (evento) => {
    const botaoDescricao = evento.target.closest(".book-description-toggle");

    if (botaoDescricao) {
      const bloco = botaoDescricao.closest(".book-description-block");
      const descricao = bloco?.querySelector(".book-description");
      if (!bloco || !descricao) return;

      const obraId = bloco.dataset.obraId;
      const expandir = !descricoesExpandidas.has(obraId);

      if (expandir) descricoesExpandidas.add(obraId);
      else descricoesExpandidas.delete(obraId);

      descricao.classList.toggle("is-collapsed", !expandir);
      botaoDescricao.setAttribute("aria-expanded", String(expandir));
      botaoDescricao.textContent = expandir ? "Mostrar menos" : "Mostrar mais";
      return;
    }

    const botaoReserva = evento.target.closest(".button-reserve");
    if (botaoReserva && !botaoReserva.disabled) {
      await aoReservar?.(botaoReserva.dataset.obraId, botaoReserva);
    }
  });

  globalThis.addEventListener?.("resize", () => {
    requestAnimationFrame(atualizarDescricoesLongas);
  });

  return { atualizarDescricoesLongas, renderizar };
}

export { criarListaObrasAcervo };
