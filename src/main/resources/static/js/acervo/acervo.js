/*
 * Orquestrador da tela pública do acervo.
 * Componentes cuidam da apresentação; este arquivo coordena dados, filtros e
 * a ação de reserva.
 */
import { lerRespostaHttp } from "../compartilhado/api/http.js";
import { requisicaoComCsrf } from "../compartilhado/api/csrf.js";
import { notificar } from "../compartilhado/componentes/toast.js";
import {
  atualizarStatusCarregamento,
  manterCarregamentoPagina,
} from "../compartilhado/componentes/page-loader.js";
import { obterUrlCapa } from "../compartilhado/utilitarios/recursos.js";
import { listarMinhasReservas } from "../reserva/api/api-minhas-reservas.js";
import { obterIdsDeObrasReservadas } from "../reserva/regras/regras-reservas.js";
import { listarObrasDoAcervo } from "./api/api-acervo-publico.js";
import { criarControleVisualizacaoAcervo } from "./componentes/components-acervo/controle-visualizacao-acervo.js";
import { criarListaObrasAcervo } from "./componentes/components-acervo/lista-obras-acervo.js";
import { criarPainelFiltrosAcervo } from "./componentes/components-acervo/painel-filtros-acervo.js";
import {
  filtrarObras,
  formatarTipoObra,
  ordenarObras,
} from "./regras/regras-exibicao-acervo.js";

const liberarCarregamentoAcervo = manterCarregamentoPagina("acervo-publico");

let obras = [];

function converterObraDaApi(obra) {
  return {
    id: obra.id,
    titulo: obra.titulo,
    autor: obra.autores?.length
      ? obra.autores.join(", ")
      : "Autor não informado",
    tipo: formatarTipoObra(obra.tipo),
    ano: obra.anoPublicacao,
    isbn: obra.isbn || "Não informado",
    edicao: obra.edicao,
    volume: obra.volume,
    descricao: obra.descricao || "Descrição não informada",
    categorias: obra.categorias || [],
    status: obra.status,
    reservadaPeloUsuario: false,
    capa: obterUrlCapa(obra.nomeArquivoCapa),
  };
}

async function carregarObras() {
  try {
    const dados = await listarObrasDoAcervo();
    obras = dados.map(converterObraDaApi);
  } catch (erro) {
    console.error("Erro ao buscar as obras:", erro);
  }
}

async function identificarReservasDoUsuario() {
  if (document.body.dataset.usuarioAutenticado !== "true") return;

  try {
    const reservas = await listarMinhasReservas();
    const obrasReservadas = obterIdsDeObrasReservadas(reservas);

    obras.forEach((obra) => {
      obra.reservadaPeloUsuario = obrasReservadas.has(Number(obra.id));
    });
  } catch (erro) {
    console.warn("Não foi possível identificar as reservas da sessão:", erro);
  }
}

document.addEventListener("DOMContentLoaded", async () => {
  const searchForm = document.querySelector(".search-form");
  const searchInput = document.querySelector(".search-input");
  const searchFilter = document.querySelector(".search-filter");
  const ordenacao = document.querySelector("#ordenacao");
  const resultsList = document.querySelector(".results-list");
  const resultsHeaderText = document.querySelector(".results-summary h1 span");
  const resultsCount = document.querySelector(".results-summary p");

  if (
    !searchForm ||
    !searchInput ||
    !searchFilter ||
    !ordenacao ||
    !resultsList ||
    !resultsHeaderText ||
    !resultsCount
  ) {
    console.error("Algum elemento necessário da página não foi encontrado.");
    liberarCarregamentoAcervo();
    return;
  }

  let resultadosAtuais = [];

  function mostrarToastReserva(mensagem, tipo = "success") {
    notificar(tipo, mensagem);
  }

  async function reservarObra(obraId, botao) {
    const id = Number(obraId);

    if (!Number.isInteger(id) || id <= 0 || !botao) {
      mostrarToastReserva(
        "Não foi possível identificar a obra selecionada.",
        "error",
      );
      return;
    }

    const conteudoOriginal = botao.innerHTML;
    botao.disabled = true;
    botao.setAttribute("aria-busy", "true");
    botao.innerHTML = `
      <i class="fa-solid fa-spinner fa-spin"></i>
      <span>Reservando...</span>
    `;

    try {
      const resposta = await requisicaoComCsrf("/api/reservas", {
        method: "POST",
        headers: {
          "Content-Type": "application/json",
          Accept: "application/json",
        },
        body: JSON.stringify({ obraId: id }),
      });

      await lerRespostaHttp(resposta, {
        mensagemPadrao: "Não foi possível realizar a reserva.",
        mensagemAcessoNegado: "Seu acesso à biblioteca está suspenso ou não permite reservas. Solicite a reativação à equipe.",
        redirecionarParaLogin: true,
      });

      const obraNoAcervo = obras.find((obra) => obra.id === id);
      if (obraNoAcervo) {
        obraNoAcervo.status = "RESERVADO";
        obraNoAcervo.reservadaPeloUsuario = true;
      }

      const obraNosResultados = resultadosAtuais.find(
        (obra) => obra.id === id,
      );
      if (obraNosResultados) {
        obraNosResultados.status = "RESERVADO";
        obraNosResultados.reservadaPeloUsuario = true;
      }

      painelLista.renderizar(resultadosAtuais);
      mostrarToastReserva(
        "Reserva solicitada com sucesso. Acompanhe a confirmação em Minhas Reservas.",
      );
    } catch (erro) {
      console.error("Erro ao reservar obra:", erro);

      if (botao.isConnected) {
        botao.disabled = false;
        botao.removeAttribute("aria-busy");
        botao.innerHTML = conteudoOriginal;
      }

      mostrarToastReserva(
        erro.message || "Não foi possível realizar a reserva.",
        "error",
      );
    }
  }

  const painelLista = criarListaObrasAcervo({
    elementoLista: resultsList,
    elementoContador: resultsCount,
    seletorItensPorPagina: document.querySelector("#itensPorPagina"),
    paginacao: document.querySelector(".pagination"),
    paginas: document.querySelector(".pagination-pages"),
    botaoAnterior: document.querySelector("#paginaAnterior"),
    botaoProximo: document.querySelector("#proximaPagina"),
    resumoPaginacao: document.querySelector("#resumoPaginacao"),
    aoReservar: reservarObra,
  });

  criarControleVisualizacaoAcervo({
    lista: resultsList,
    botoes: document.querySelectorAll("[data-visualizacao]"),
    aoAlterar: () =>
      requestAnimationFrame(painelLista.atualizarDescricoesLongas),
  });

  function filtrarResultados() {
    resultadosAtuais = ordenarObras(
      filtrarObras(obras, {
        termo: searchInput.value,
        tipoBusca: searchFilter.value,
        ...painelFiltros.obterFiltros(),
      }),
      ordenacao.value,
    );

    const nomeFiltro = searchFilter.options[searchFilter.selectedIndex].text;
    resultsHeaderText.textContent = searchInput.value.trim()
      ? `${nomeFiltro}: "${searchInput.value}"`
      : "Todo o acervo";

    painelLista.renderizar(resultadosAtuais, { reiniciarPagina: true });
  }

  const painelFiltros = criarPainelFiltrosAcervo({
    aoAplicar: filtrarResultados,
  });

  searchForm.addEventListener("submit", (evento) => {
    evento.preventDefault();
    filtrarResultados();
  });
  searchInput.addEventListener("input", filtrarResultados);
  searchFilter.addEventListener("change", filtrarResultados);
  ordenacao.addEventListener("change", filtrarResultados);

  atualizarStatusCarregamento("Consultando o acervo...");
  await carregarObras();
  await identificarReservasDoUsuario();

  painelFiltros.atualizarContagens(obras);
  filtrarResultados();
  liberarCarregamentoAcervo();
});
