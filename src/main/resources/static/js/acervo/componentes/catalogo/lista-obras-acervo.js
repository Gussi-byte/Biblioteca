import { obterAcaoReservaAcervo } from "../../regras/regras-reserva-acervo.js";
import { escaparHtml } from "../../../compartilhado/utilitarios/textos.js";
import {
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
  aoCancelar,
  aoMudarPagina,
  aoMudarTamanho,
}) {
  let paginaAtual = 1;
  let totalPaginas = 1;
  let carregando = false;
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
    const acao = obterAcaoReservaAcervo(obra);
    const configuracao = {
      reservar: ["button-reserve", "fa-regular fa-bookmark", "Reservar"],
      cancelar: ["button-cancel-reservation", "fa-regular fa-circle-xmark", "Cancelar reserva"],
      reservada: ["button-queue", "fa-regular fa-bookmark", "Reservado"],
      verificar: ["button-queue", "fa-solid fa-rotate", "Verificar reserva"],
      indisponivel: ["button-queue", "fa-solid fa-ban", "Indisponível"],
    }[acao];
    const habilitada = acao === "reservar" || acao === "cancelar";
    return `<button type="button" class="${configuracao[0]}" data-obra-id="${escaparHtml(obra.id)}"
      ${acao === "cancelar" ? 'aria-haspopup="dialog" aria-controls="reservationCancelModal" aria-label="' + escaparHtml("Cancelar reserva de " + obra.titulo) + '"' : ""}
      ${habilitada ? "" : 'disabled aria-disabled="true"'}
      ${acao === "verificar" ? 'title="Atualize a página para verificar suas reservas."' : ""}>
      <i class="${configuracao[1]}" aria-hidden="true"></i><span>${configuracao[2]}</span>
    </button>`;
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

  function renderizar(lista, { pagina = 0, tamanho = 12, totalItens = lista.length, totalPaginas: total = 1 } = {}) {
    paginaAtual = pagina + 1;
    totalPaginas = total;
    elementoLista.innerHTML = "";
    const visiveis = new Set(lista.map(obra => String(obra.id)));
    for (const id of descricoesExpandidas) if (!visiveis.has(id)) descricoesExpandidas.delete(id);
    atualizarPaginacao({ paginaAtual, totalPaginas }, totalItens > 0);
    elementoContador.textContent = `${totalItens} resultado${totalItens !== 1 ? "s" : ""} encontrado${totalItens !== 1 ? "s" : ""}`;
    if (lista.length === 0) {
      elementoLista.innerHTML = '<div class="no-results">Nenhuma obra encontrada.</div>';
      return;
    }
    lista.forEach((obra, indice) => elementoLista.insertAdjacentHTML("beforeend", criarCard(obra, pagina * tamanho + indice + 1)));
    requestAnimationFrame(atualizarDescricoesLongas);
  }

  function definirCarregando(valor) {
    carregando = valor;
    elementoLista.setAttribute?.("aria-busy", String(valor));
    if (botaoAnterior) botaoAnterior.disabled = valor || paginaAtual === 1;
    if (botaoProximo) botaoProximo.disabled = valor || paginaAtual === totalPaginas;
  }

  function navegar(pagina) {
    if (!carregando && Number.isSafeInteger(pagina) && pagina >= 1 && pagina <= totalPaginas) aoMudarPagina?.(pagina - 1);
  }
  seletorItensPorPagina?.addEventListener("change", () => aoMudarTamanho?.(Number(seletorItensPorPagina.value)));
  botaoAnterior?.addEventListener("click", () => navegar(paginaAtual - 1));
  botaoProximo?.addEventListener("click", () => navegar(paginaAtual + 1));
  paginas?.addEventListener("click", evento => {
    const botao = evento.target.closest("[data-pagina]");
    if (botao) navegar(Number(botao.dataset.pagina));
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

    const botaoCancelar = evento.target.closest(".button-cancel-reservation");
    if (botaoCancelar && !botaoCancelar.disabled) {
      aoCancelar?.(botaoCancelar.dataset.obraId, botaoCancelar);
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

  return { atualizarDescricoesLongas, renderizar, definirCarregando };
}

export { criarListaObrasAcervo };
