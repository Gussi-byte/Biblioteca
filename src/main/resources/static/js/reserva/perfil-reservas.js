import { notificar } from "../compartilhado/componentes/toast.js";
import { cancelarMinhaReserva, listarMinhasReservas } from "./api/api-minhas-reservas.js";
import { criarModalCancelamentoReserva } from "./componentes/modal-cancelamento-reserva.js";
import { criarPainelReservasPerfil } from "./componentes/painel-reservas-perfil.js";
import { criarNavegacaoReservas } from "./componentes/navegacao-reservas-perfil.js";

document.addEventListener("DOMContentLoaded", () => {
  const navegacoes = new Map();
  let modal;
  for (const [aba, situacao] of [["reservas", "ATIVAS"], ["historico", "ENCERRADAS"]]) {
    const container = document.querySelector(`[data-profile-panel="${aba}"] [data-reservas-container]`);
    if (!container) continue;
    let navegacao;
    const painel = criarPainelReservasPerfil({
      container, historico: aba === "historico",
      aoCancelar: contexto => {
        if (!modal?.abrir(contexto)) notificar("error", "Não foi possível abrir a confirmação.", { title: "Cancelamento indisponível" });
      },
      aoTentarNovamente: () => void navegacao.carregar(undefined, { focar: true }),
      aoNavegar: pagina => void navegacao.carregar(pagina, { focar: true }),
    });
    navegacao = criarNavegacaoReservas({ consultar: listarMinhasReservas, situacao, painel });
    navegacoes.set(aba, navegacao);
  }
  if (!navegacoes.size) return;
  const abrirAtual = () => void navegacoes.get(window.location.hash.slice(1))?.abrir();
  modal = criarModalCancelamentoReserva({
    restaurarFoco: () => {
      const container = document.querySelector('[data-profile-panel="reservas"] [data-reservas-container]');
      if (container) { container.tabIndex = -1; container.focus({ preventScroll: true }); }
    },
    aoConfirmar: async ({ reserva }) => {
      const atualizada = await cancelarMinhaReserva(reserva.id);
      navegacoes.forEach(navegacao => navegacao.invalidar());
      document.dispatchEvent(new CustomEvent("profile:reservationchanged", {
        detail: { reservaId: reserva.id, status: atualizada?.status || "CANCELADA" },
      }));
      notificar("success", "A reserva foi cancelada com sucesso.", { title: "Reserva cancelada" });
      await navegacoes.get("reservas")?.carregar();
    },
    aoErro: erro => notificar("error", erro instanceof Error ? erro.message : "Não foi possível cancelar a reserva.", { title: "Falha ao cancelar" }),
  });
  document.addEventListener("profile:tabchange", evento => void navegacoes.get(evento.detail?.tab)?.abrir());
  window.addEventListener("pageshow", evento => {
    if (evento.persisted) { navegacoes.forEach(navegacao => navegacao.invalidar()); abrirAtual(); }
  });
  abrirAtual();
});
