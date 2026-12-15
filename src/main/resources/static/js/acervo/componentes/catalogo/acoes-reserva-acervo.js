import { criarMinhaReserva, cancelarMinhaReserva } from "../../../reserva/api/api-minhas-reservas.js";
import { criarModalCancelamentoReserva } from "../../../reserva/componentes/modal-cancelamento-reserva.js";
import { notificar } from "../../../compartilhado/componentes/toast.js";
import { obterAcaoReservaAcervo } from "../../regras/regras-reserva-acervo.js";

/** Coordena comandos e confirmação; o servidor continua responsável pelas permissões. */
export function criarAcoesReservaAcervo({
  obterObra, atualizarAcervo, focarAcao,
  criar = criarMinhaReserva, cancelar = cancelarMinhaReserva,
  criarConfirmacao = criarModalCancelamentoReserva, informar = notificar,
}) {
  let processando = false;
  const mensagemErro = erro => erro instanceof Error ? erro.message : "Não foi possível concluir a operação.";

  function atualizarBotao(botao, ocupado, tipo, original) {
    if (!botao?.isConnected) return;
    botao.disabled = ocupado;
    botao.toggleAttribute("aria-busy", ocupado);
    const texto = botao.querySelector("span"), icone = botao.querySelector("i");
    if (texto) texto.textContent = ocupado ? (tipo === "reservar" ? "Reservando..." : "Cancelando...") : original.texto;
    if (icone) icone.className = ocupado ? "fa-solid fa-spinner fa-spin" : original.icone;
  }

  async function executar(tipo, obraId, botao, reservaEsperada) {
    if (processando) throw new Error("Aguarde a operação em andamento.");
    const obra = obterObra(Number(obraId));
    if (!obra || obterAcaoReservaAcervo(obra) !== tipo
        || (tipo === "cancelar" && Number(obra.reservaDoUsuario.id) !== Number(reservaEsperada?.id))) {
      throw new Error("A situação da reserva mudou. Atualize o acervo antes de continuar.");
    }
    const original = { texto: botao?.querySelector("span")?.textContent, icone: botao?.querySelector("i")?.className };
    processando = true;
    atualizarBotao(botao, true, tipo, original);
    try {
      const opcoes = { signal: globalThis.AbortSignal?.timeout?.(20000) };
      const resultado = tipo === "reservar" ? await criar(obra.id, opcoes)
        : await cancelar(obra.reservaDoUsuario.id, opcoes);
      if (tipo === "reservar") {
        obra.reservadaPeloUsuario = true;
        obra.reservaDoUsuario = resultado;
      } else {
        obra.reservadaPeloUsuario = false;
        obra.reservaDoUsuario = null;
      }
      // A disponibilidade só será confirmada pela leitura posterior ao comando.
      obra.reservasConhecidas = false;
      let sincronizado = true;
      try { await atualizarAcervo(); } catch { sincronizado = false; }
      const expirada = resultado?.status === "EXPIRADA";
      const mensagem = tipo === "reservar"
        ? "Reserva solicitada. Acompanhe a confirmação em Minhas Reservas."
        : expirada ? "O prazo da reserva já havia terminado; ela foi encerrada."
          : "Reserva cancelada com sucesso.";
      informar(sincronizado ? (expirada ? "info" : "success") : "warning",
        mensagem + (sincronizado ? "" : " Não foi possível atualizar o acervo. Atualize a página para conferir os dados."),
        { title: tipo === "reservar" ? "Reserva solicitada" : "Reserva encerrada" });
      return resultado;
    } catch (erro) {
      // Não repetir comandos: uma falha de rede pode ocorrer depois da gravação.
      if (mensagemErro(erro) !== "Sessão expirada.") {
        try { await atualizarAcervo(); } catch { /* O painel mantém as ações sem confirmação bloqueadas. */ }
      }
      throw erro;
    } finally {
      processando = false;
      atualizarBotao(botao, false, tipo, original);
    }
  }

  const confirmacao = criarConfirmacao({
    aoConfirmar: ({ obraId, botao, reserva }) => executar("cancelar", obraId, botao, reserva),
    restaurarFoco: ({ obraId }) => focarAcao(obraId),
    aoErro: erro => informar("error", mensagemErro(erro), { title: "Falha ao cancelar" }),
  });

  return {
    async reservar(obraId, botao) {
      try { await executar("reservar", obraId, botao); }
      catch (erro) { informar("error", mensagemErro(erro), { title: "Falha ao reservar" }); }
      finally { focarAcao(obraId); }
    },
    abrirCancelamento(obraId, botao) {
      const obra = obterObra(Number(obraId));
      if (processando) {
        informar("warning", "Aguarde a operação em andamento.");
        return;
      }
      if (obterAcaoReservaAcervo(obra) !== "cancelar") {
        informar("warning", "Esta reserva não está disponível para cancelamento. Atualize o acervo.");
        return;
      }
      if (!confirmacao.abrir({ obraId: Number(obraId), reserva: obra.reservaDoUsuario, botao })) {
        informar("error", "Não foi possível abrir a confirmação de cancelamento.");
      }
    },
  };
}
