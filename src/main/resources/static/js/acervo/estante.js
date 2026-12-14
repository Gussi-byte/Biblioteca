/*
 * Orquestrador da página de detalhes da obra.
 * A apresentação fica isolada no componente; aqui permanecem navegação,
 * comunicação HTTP e ações do usuário.
 */
import {
  atualizarStatusCarregamento,
  manterCarregamentoPagina,
} from "../compartilhado/componentes/page-loader.js";
import { toast } from "../compartilhado/componentes/toast.js";
import { compartilharOuCopiar } from "../compartilhado/utilitarios/compartilhamento.js";
import { buscarObraDoAcervo } from "./api/api-acervo-publico.js";
import { criarApresentacaoEstante } from "./componentes/estante/apresentacao-estante.js";
import { criarControleReservaEstante } from "./componentes/estante/controle-reserva-estante.js";
import { marcarReservasDesconhecidas } from "./regras/regras-reserva-acervo.js";

const liberarCarregamentoEstante = manterCarregamentoPagina(
  "detalhes-da-obra",
);

(() => {
  "use strict";

  let obraAtual = null;
  const apresentacao = criarApresentacaoEstante();
  const { elementos } = apresentacao;
  const reservas = criarControleReservaEstante({
    obterObra: () => obraAtual,
    autenticado: document.body.dataset.usuarioAutenticado === "true",
    apresentacao,
  });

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
      marcarReservasDesconhecidas([obra]);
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
    if (obraAtual) await reservas.verificar();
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
    elementos.disponibilidade?.addEventListener("click", reservas.executar);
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
