/*
 * Orquestrador da página de detalhes da obra.
 * A apresentação fica isolada no componente; aqui permanecem navegação,
 * comunicação HTTP e ações do usuário.
 */
import { requisicaoComCsrf } from "../compartilhado/api/csrf.js";
import { lerRespostaHttp } from "../compartilhado/api/http.js";
import {
  atualizarStatusCarregamento,
  manterCarregamentoPagina,
} from "../compartilhado/componentes/page-loader.js";
import { toast } from "../compartilhado/componentes/toast.js";
import { compartilharOuCopiar } from "../compartilhado/utilitarios/compartilhamento.js";
import { listarReservasNoAcervo } from "../reserva/api/api-minhas-reservas.js";
import { obterIdsDeObrasReservadas } from "../reserva/regras/regras-reservas.js";
import { buscarObraDoAcervo } from "./api/api-acervo-publico.js";
import { criarApresentacaoEstante } from "./componentes/estante/apresentacao-estante.js";

const liberarCarregamentoEstante = manterCarregamentoPagina(
  "detalhes-da-obra",
);

(() => {
  "use strict";

  let obraAtual = null;
  const apresentacao = criarApresentacaoEstante();
  const { elementos } = apresentacao;

  function obterIdDaObra() {
    const partes = window.location.pathname.split("/").filter(Boolean);
    const indiceEstante = partes.lastIndexOf("estante");

    if (indiceEstante >= 0 && partes[indiceEstante + 1]) {
      const id = Number(partes[indiceEstante + 1]);
      if (Number.isInteger(id) && id > 0) return id;
    }

    const params = new URLSearchParams(window.location.search);
    const idQuery = Number(params.get("id") || params.get("obraId"));
    return Number.isInteger(idQuery) && idQuery > 0 ? idQuery : null;
  }

  async function verificarReservaDaSessao(obraId) {
    if (document.body.dataset.usuarioAutenticado !== "true") return false;

    try {
      const reservas = await listarReservasNoAcervo([Number(obraId)]);
      return obterIdsDeObrasReservadas(reservas).has(Number(obraId));
    } catch (erro) {
      console.warn("Não foi possível identificar a reserva da sessão:", erro);
      return false;
    }
  }

  async function carregarObra() {
    const obraId = obterIdDaObra();

    if (!obraId) {
      console.error("ID da obra ausente ou inválido na URL.");
      apresentacao.renderizarErro();
      liberarCarregamentoEstante();
      return;
    }

    try {
      atualizarStatusCarregamento("Carregando os detalhes da obra...");
      const obra = await buscarObraDoAcervo(obraId);
      obra.reservadaPeloUsuario = await verificarReservaDaSessao(obra.id);
      obraAtual = obra;
      apresentacao.renderizarObra(obra);
    } catch (erro) {
      console.error(
        erro instanceof Error ? erro.message : "Falha ao carregar a obra.",
      );
      apresentacao.renderizarErro();
    } finally {
      liberarCarregamentoEstante();
    }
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
        mensagemAcessoNegado: "Seu acesso à biblioteca está suspenso ou não permite reservas. Solicite a reativação à equipe.",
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
        apresentacao.renderizarDisponibilidade(obraAtual.disponibilidade);
      }

      apresentacao.aplicarStatus(obraAtual);
      toast.success(
        "Reserva solicitada. Acompanhe a confirmação antes da retirada.",
      );
    } catch (erro) {
      console.error("Não foi possível reservar a obra:", erro);
      apresentacao.aplicarStatus(obraAtual);
      toast.error(erro?.message || "Não foi possível realizar a reserva.");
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
