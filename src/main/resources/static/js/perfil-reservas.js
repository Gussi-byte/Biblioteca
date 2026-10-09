import { notificar } from "./components/biblioteca.js";
import {
  cancelarMinhaReserva,
  listarMinhasReservas,
} from "./funcionalidades/reservas/api-minhas-reservas.js";
import { criarModalCancelamentoReserva } from "./funcionalidades/reservas/modal-cancelamento-reserva.js";
import { criarPainelReservasPerfil } from "./funcionalidades/reservas/painel-reservas-perfil.js";

document.addEventListener("DOMContentLoaded", () => {
  const painelPerfil = document.querySelector('[data-profile-panel="reservas"]');
  const container = painelPerfil?.querySelector("[data-reservas-container]");
  if (!container) return;

  let carregado = false;
  let carregando = false;
  let modalCancelamento;

  const painelReservas = criarPainelReservasPerfil({
    container,
    aoCancelar: (contexto) => {
      if (!modalCancelamento.abrir(contexto)) {
        notificar("error", "Não foi possível abrir a confirmação.", {
          title: "Cancelamento indisponível",
        });
      }
    },
    aoTentarNovamente: () => {
      carregado = false;
      void carregarReservas();
    },
  });

  modalCancelamento = criarModalCancelamentoReserva({
    aoConfirmar: async ({ reserva, card }) => {
      const atualizada = await cancelarMinhaReserva(reserva.id);
      painelReservas.removerCard(card);
      notificar("success", "A reserva foi cancelada com sucesso.", {
        title: "Reserva cancelada",
      });
      document.dispatchEvent(
        new CustomEvent("profile:reservationchanged", {
          detail: {
            reservaId: reserva.id,
            status: atualizada?.status || "CANCELADA",
          },
        }),
      );
    },
    aoErro: (erro) => {
      const mensagem = erro instanceof Error
        ? erro.message
        : "Não foi possível cancelar a reserva.";
      notificar("error", mensagem, { title: "Falha ao cancelar" });
    },
  });

  async function carregarReservas() {
    if (carregando) return;
    carregando = true;
    painelReservas.mostrarCarregando();
    try {
      const reservas = await listarMinhasReservas();
      carregado = true;
      painelReservas.renderizar(reservas);
    } catch {
      painelReservas.mostrarErro();
    } finally {
      carregando = false;
    }
  }

  document.addEventListener("profile:tabchange", (evento) => {
    if (evento.detail?.tab === "reservas" && !carregado && !carregando) {
      void carregarReservas();
    }
  });

  if (window.location.hash === "#reservas") void carregarReservas();
});
