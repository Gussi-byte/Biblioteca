import {
  formatarData,
  formatarDataHora,
} from "../compartilhado/utilitarios/datas.js";
import { notificar } from "../compartilhado/componentes/toast.js";
import { obterUrlCapa } from "../compartilhado/utilitarios/recursos.js";
import {
  decidirRenovacao as decidirRenovacaoNaApi,
  decidirReserva as decidirReservaNaApi,
  listarSolicitacoesPendentes,
} from "./api/api-solicitacoes.js";
import { criarFilaSolicitacoes } from "./componentes/fila-solicitacoes.js";

document.addEventListener("DOMContentLoaded", () => {
  const obter = (seletor) => document.querySelector(seletor);
  const modalReserva = obter("#modalSolicitacaoReserva");
  const modalRejeicao = obter("#modalRejeitarSolicitacao");
  const modalRenovacao = obter("#modalSolicitacaoRenovacao");
  let selecionada = null;
  let tipoSelecionado = null;
  let carregando = false;
  let carregado = false;
  let focoRetornoReserva = null;
  let focoRetornoRenovacao = null;
  let focoRetornoRejeicao = null;

  function abrirModal(modal, focoInicial) {
    if (!modal) return;
    modal.inert = false;
    modal.setAttribute("aria-hidden", "false");
    modal.classList.add("active");
    requestAnimationFrame(() => focoInicial?.focus());
  }

  function fecharModal(modal, focoRetorno) {
    if (!modal) return;
    const focoAtivo = document.activeElement;
    if (focoAtivo && modal.contains(focoAtivo)) {
      if (focoRetorno?.isConnected) focoRetorno.focus();
      else focoAtivo.blur?.();
    }
    modal.classList.remove("active");
    modal.setAttribute("aria-hidden", "true");
    modal.inert = true;
  }

  const fila = criarFilaSolicitacoes({
    aoAbrirReserva: abrirReserva,
    aoAbrirRenovacao: abrirRenovacao,
    aoAtualizar: carregarSolicitacoes,
  });
  if (!fila.disponivel) return;

  async function carregarSolicitacoes({
    silencioso = false,
    notificarSucesso = false,
    forcar = false,
  } = {}) {
    if (carregando || (carregado && !forcar && !notificarSucesso)) return;
    carregando = true;
    if (!silencioso) fila.estadoTabela("Carregando solicitações...");
    try {
      const dados = await listarSolicitacoesPendentes();
      fila.renderizar(dados);
      carregado = true;
      if (notificarSucesso) {
        notificar("success", "Solicitações atualizadas.", {
          title: "Atualização concluída",
        });
      }
    } catch (erro) {
      fila.estadoTabela("Não foi possível carregar as solicitações.");
      const mensagem = erro instanceof Error
        ? erro.message
        : "Não foi possível carregar as solicitações.";
      notificar("error", mensagem, { title: "Falha ao carregar solicitações" });
    } finally {
      carregando = false;
    }
  }

  function abrirReserva(reserva) {
    focoRetornoReserva = document.activeElement;
    selecionada = reserva;
    tipoSelecionado = "RESERVA";
    const capa = obter("#solicitacaoCapa");
    if (capa) {
      capa.src = obterUrlCapa(reserva.obra?.capa);
      capa.addEventListener("error", () => { capa.src = "/img/vazio.gif"; }, {
        once: true,
      });
    }
    const campos = {
      "#solicitacaoTitulo": reserva.obra?.titulo || "Título não informado",
      "#solicitacaoAutor": reserva.obra?.autor || "Autor não informado",
      "#solicitacaoIsbn": `ISBN: ${reserva.obra?.isbn || "não informado"}`,
      "#solicitacaoUsuario": reserva.usuario?.nome || "Usuário não informado",
      "#solicitacaoUsuarioInfo": [
        reserva.usuario?.id ? `ID: ${reserva.usuario.id}` : null,
        reserva.usuario?.email,
      ].filter(Boolean).join(" • ") || "—",
      "#solicitacaoData": formatarDataHora(reserva.criadoEm),
    };
    Object.entries(campos).forEach(([seletor, valor]) => {
      const elemento = obter(seletor);
      if (elemento) elemento.textContent = valor;
    });
    abrirModal(modalReserva, obter("#fecharModalSolicitacao"));
  }

  function fecharReserva() {
    fecharModal(modalReserva, focoRetornoReserva);
    focoRetornoReserva = null;
    if (tipoSelecionado === "RESERVA") {
      selecionada = null;
      tipoSelecionado = null;
    }
  }

  function abrirRenovacao(renovacao) {
    focoRetornoRenovacao = document.activeElement;
    selecionada = renovacao;
    tipoSelecionado = "RENOVACAO";
    obter("#renovacaoObra").textContent = renovacao.obra || "Obra não informada";
    obter("#renovacaoLeitor").textContent =
      `${renovacao.usuario || "Usuário não informado"} • ID ${renovacao.usuarioId ?? "—"}`;
    obter("#renovacaoDataAtual").textContent = formatarData(renovacao.devolucaoAtual);
    obter("#renovacaoSolicitadaEm").textContent =
      `Solicitada em ${formatarDataHora(renovacao.solicitadoEm)}`;
    const novaData = obter("#renovacaoNovaData");
    if (novaData) {
      novaData.min = renovacao.dataMinimaPermitida || "";
      novaData.max = renovacao.dataMaximaPermitida || "";
      novaData.value = renovacao.dataMaximaPermitida || "";
    }
    const observacao = obter("#renovacaoObservacao");
    if (observacao) observacao.value = "";
    abrirModal(modalRenovacao, obter("#fecharModalRenovacao"));
  }

  function fecharRenovacao() {
    fecharModal(modalRenovacao, focoRetornoRenovacao);
    focoRetornoRenovacao = null;
    if (tipoSelecionado === "RENOVACAO") {
      selecionada = null;
      tipoSelecionado = null;
    }
  }

  async function executarDecisao(botao, operacao) {
    if (!botao) return operacao();
    const conteudo = botao.innerHTML;
    botao.disabled = true;
    botao.textContent = "Processando...";
    try {
      return await operacao();
    } finally {
      botao.disabled = false;
      botao.innerHTML = conteudo;
    }
  }

  async function decidirReserva(acao) {
    if (tipoSelecionado !== "RESERVA" || !selecionada) return;
    const reserva = selecionada;
    const botao = acao === "aprovar"
      ? obter("#aprovarSolicitacao")
      : obter("#confirmarRejeicaoSolicitacao");
    try {
      await executarDecisao(botao, () => decidirReservaNaApi(reserva.id, acao));
      fecharModal(modalRejeicao, focoRetornoRejeicao);
      focoRetornoRejeicao = null;
      fecharReserva();
      await carregarSolicitacoes({ silencioso: true, forcar: true });
      notificar(
        "success",
        acao === "aprovar" ? "Reserva aprovada." : "Reserva rejeitada.",
        { title: "Solicitação analisada" },
      );
    } catch (erro) {
      const mensagem = erro instanceof Error
        ? erro.message
        : "Não foi possível analisar a reserva.";
      notificar("error", mensagem, {
        title: "Falha ao analisar reserva",
      });
    }
  }

  async function decidirRenovacao(acao) {
    if (tipoSelecionado !== "RENOVACAO" || !selecionada) return;
    const renovacao = selecionada;
    const botao = acao === "aprovar"
      ? obter("#aprovarRenovacao")
      : obter("#rejeitarRenovacao");
    const dados = { observacao: obter("#renovacaoObservacao")?.value?.trim() || null };
    if (acao === "aprovar") {
      dados.novaDataDevolucao = obter("#renovacaoNovaData")?.value || null;
    }
    try {
      const atualizada = await executarDecisao(botao, () =>
        decidirRenovacaoNaApi(renovacao.id, acao, dados),
      );
      fecharRenovacao();
      await carregarSolicitacoes({ silencioso: true, forcar: true });
      const mensagem = acao === "aprovar"
        ? `Renovação aprovada até ${formatarData(atualizada.novaDataDevolucao)}.`
        : "Renovação rejeitada.";
      notificar("success", mensagem, { title: "Renovação analisada" });
    } catch (erro) {
      const mensagemErro = erro instanceof Error
        ? erro.message
        : "Não foi possível analisar a renovação.";
      notificar("error", mensagemErro, {
        title: "Falha ao analisar renovação",
      });
    }
  }

  obter("#fecharModalSolicitacao")?.addEventListener("click", fecharReserva);
  obter("#voltarSolicitacao")?.addEventListener("click", fecharReserva);
  obter("#aprovarSolicitacao")?.addEventListener("click", () => void decidirReserva("aprovar"));
  obter("#rejeitarSolicitacao")?.addEventListener("click", () => {
    if (!selecionada) return;
    focoRetornoRejeicao = document.activeElement;
    obter("#textoRejeitarSolicitacao").textContent =
      `Deseja rejeitar a reserva de "${selecionada.obra?.titulo || "esta obra"}"?`;
    abrirModal(modalRejeicao, obter("#cancelarRejeicaoSolicitacao"));
  });
  obter("#cancelarRejeicaoSolicitacao")?.addEventListener("click", () => {
    fecharModal(modalRejeicao, focoRetornoRejeicao);
    focoRetornoRejeicao = null;
  });
  obter("#confirmarRejeicaoSolicitacao")?.addEventListener("click", () =>
    void decidirReserva("rejeitar"),
  );
  obter("#fecharModalRenovacao")?.addEventListener("click", fecharRenovacao);
  obter("#voltarRenovacao")?.addEventListener("click", fecharRenovacao);
  obter("#aprovarRenovacao")?.addEventListener("click", () => void decidirRenovacao("aprovar"));
  obter("#rejeitarRenovacao")?.addEventListener("click", () => void decidirRenovacao("rejeitar"));
  modalReserva?.addEventListener("click", (evento) => {
    if (evento.target === modalReserva) fecharReserva();
  });
  modalRenovacao?.addEventListener("click", (evento) => {
    if (evento.target === modalRenovacao) fecharRenovacao();
  });
  document.addEventListener("keydown", (evento) => {
    if (evento.key !== "Escape") return;
    if (modalRenovacao?.classList.contains("active")) fecharRenovacao();
    else if (modalRejeicao?.classList.contains("active")) {
      fecharModal(modalRejeicao, focoRetornoRejeicao);
      focoRetornoRejeicao = null;
    }
    else if (modalReserva?.classList.contains("active")) fecharReserva();
  });

  void carregarSolicitacoes({ silencioso: true });
});
