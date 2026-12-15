import { criarMinhaReserva, listarReservasNoAcervo } from "../../../reserva/api/api-minhas-reservas.js";
import { notificar } from "../../../compartilhado/componentes/toast.js";
import { marcarReservasDesconhecidas, obterAcaoReservaEstante, vincularReservasDoAcervo } from "../../regras/regras-reserva-acervo.js";
import { resumirDisponibilidadeFisica } from "../../regras/regras-exibicao-acervo.js";

/** Coordena a consulta pessoal e o comando; apresentação e transporte ficam separados. */
export function criarControleReservaEstante({
  obterObra, autenticado, apresentacao,
  listar = listarReservasNoAcervo, criar = criarMinhaReserva, informar = notificar,
}) {
  let processando = false;
  const opcoes = () => ({ signal: globalThis.AbortSignal?.timeout?.(20000) });
  const renderizar = (obra, estado) => {
    if (obterObra() === obra) apresentacao.aplicarStatus(obra, estado);
  };

  async function consultar(obra) {
    const reservas = autenticado ? await listar([Number(obra.id)], opcoes()) : [];
    if (obterObra() !== obra) return false;
    vincularReservasDoAcervo([obra], reservas);
    return true;
  }

  async function verificar() {
    const obra = obterObra();
    if (processando || !obra) return;
    processando = true;
    marcarReservasDesconhecidas([obra]);
    renderizar(obra, { ocupado: true });
    try {
      return await consultar(obra);
    } catch {
      if (obterObra() === obra) informar("warning",
        "Não foi possível verificar suas reservas. Use Verificar reserva para tentar novamente.");
      return false;
    } finally {
      processando = false;
      renderizar(obra);
    }
  }

  async function executar() {
    const obra = obterObra();
    if (processando || !obra) return;
    const acao = obterAcaoReservaEstante(obra);
    if (acao === "verificar") return verificar();
    if (acao !== "reservar") return;

    processando = true;
    renderizar(obra, { ocupado: true, reservando: true });
    try {
      const reserva = await criar(obra.id, opcoes());
      if (obterObra() !== obra) return;
      vincularReservasDoAcervo([obra], [reserva]);
      if (obra.disponibilidade) {
        const resumo = resumirDisponibilidadeFisica(obra.disponibilidade);
        obra.disponibilidade.exemplaresDisponiveis = Math.max(0, resumo.disponiveis - 1);
        apresentacao.renderizarDisponibilidade(obra.disponibilidade);
      }
      informar("success", "Reserva solicitada. Acompanhe a confirmação antes da retirada.");
    } catch (erro) {
      marcarReservasDesconhecidas([obra]);
      // Uma resposta perdida não prova rollback: releia, sem repetir o POST.
      if (erro?.message !== "Sessão expirada.") {
        try { await consultar(obra); } catch { /* Mantém o estado desconhecido. */ }
      }
      if (obterObra() === obra) informar("error", erro instanceof Error
        ? erro.message : "Não foi possível realizar a reserva.");
    } finally {
      processando = false;
      renderizar(obra);
    }
  }

  return { verificar, executar };
}
