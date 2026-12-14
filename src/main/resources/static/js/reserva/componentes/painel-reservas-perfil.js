import {
  formatarData,
  formatarDataHora,
} from "../../compartilhado/utilitarios/datas.js";
import { obterUrlCapa } from "../../compartilhado/utilitarios/recursos.js";

function formatarDiasRestantes(dias) {
  const quantidade = Number(dias);
  if (!Number.isFinite(quantidade)) return "";
  if (quantidade <= 0) return "Último dia para retirada.";
  if (quantidade === 1) return "1 dia restante para retirada.";
  return `${quantidade} dias restantes para retirada.`;
}

function criarEstado(icone, titulo, mensagem) {
  const estado = document.createElement("div");
  estado.className = "profile-empty-state";
  const conteudo = document.createElement("div");
  conteudo.className = "profile-empty-state__content";
  const caixaIcone = document.createElement("div");
  caixaIcone.className = "profile-empty-state__icon";
  caixaIcone.setAttribute("aria-hidden", "true");
  const elementoIcone = document.createElement("i");
  elementoIcone.className = icone;
  const cabecalho = document.createElement("h2");
  cabecalho.textContent = titulo;
  const paragrafo = document.createElement("p");
  paragrafo.textContent = mensagem;
  caixaIcone.append(elementoIcone);
  conteudo.append(caixaIcone, cabecalho, paragrafo);
  estado.append(conteudo);
  return estado;
}

function criarMeta(rotulo, valor) {
  const item = document.createElement("span");
  item.className = "reservation-card__meta-item";
  const destaque = document.createElement("strong");
  destaque.textContent = `${rotulo}: `;
  item.append(destaque, document.createTextNode(valor || "-"));
  return item;
}

function criarStatus(reserva) {
  const badge = document.createElement("span");
  badge.className = `reservation-status reservation-status--${reserva.status.toLowerCase()}`;
  if (reserva.status === "PENDENTE") {
    badge.textContent = "Aguardando aprovação";
  } else if (reserva.status === "APROVADA") {
    badge.textContent = "Reserva aprovada";
  } else {
    badge.textContent = reserva.status;
  }
  return badge;
}

function criarPainelReservasPerfil({ container, aoCancelar, aoTentarNovamente, aoNavegar, historico = false }) {
  container.setAttribute("aria-live", "polite");
  const limpar = () => container.replaceChildren();

  const mostrarCarregando = () => {
    limpar();
    container.append(
      criarEstado(
        "fa-solid fa-spinner fa-spin",
        "Carregando reservas",
        "Aguarde enquanto buscamos suas reservas.",
      ),
    );
  };

  const mostrarVazio = () => {
    limpar();
    container.append(
      criarEstado(
        "fa-regular fa-bookmark",
        historico ? "Nenhuma reserva encerrada" : "Nenhuma reserva ativa",
        historico ? "Suas reservas encerradas aparecerão aqui." : "Você não possui reservas pendentes ou aprovadas no momento.",
      ),
    );
  };

  const mostrarErro = ({ focar = false } = {}) => {
    limpar();
    const estado = criarEstado(
      "fa-solid fa-triangle-exclamation",
      "Não foi possível carregar suas reservas",
      "Tente novamente em alguns instantes.",
    );
    const botao = document.createElement("button");
    botao.type = "button";
    botao.className = "btn-reservation";
    botao.textContent = "Tentar novamente";
    botao.addEventListener("click", aoTentarNovamente);
    estado.querySelector(".profile-empty-state__content")?.append(botao);
    container.append(estado);
    if (focar) { estado.tabIndex = -1; estado.focus({ preventScroll: true }); }
  };

  const criarInformacoes = (reserva) => {
    const informacoes = document.createElement("div");
    informacoes.className = "reservation-card__info";
    if (reserva.status === "PENDENTE") {
      const mensagem = document.createElement("p");
      mensagem.textContent =
        "Sua solicitação foi enviada e aguarda confirmação da biblioteca.";
      const detalhe = document.createElement("p");
      detalhe.className = "reservation-card__muted";
      detalhe.textContent =
        "O prazo para retirada começará somente após a aprovação.";
      informacoes.append(mensagem, detalhe);
    } else if (reserva.status === "APROVADA") {
      const mensagem = document.createElement("p");
      mensagem.textContent =
        "Sua reserva foi aprovada. A obra já pode ser retirada na biblioteca.";
      informacoes.append(mensagem);
      if (reserva.expiraEm) {
        const retirada = document.createElement("p");
        retirada.textContent = `Retire até ${formatarDataHora(reserva.expiraEm)}.`;
        informacoes.append(retirada);
      }
      if (reserva.diasRestantes !== null && reserva.diasRestantes !== undefined) {
        const dias = document.createElement("p");
        dias.className = "reservation-card__remaining";
        dias.textContent = formatarDiasRestantes(reserva.diasRestantes);
        informacoes.append(dias);
      }
    }
    if (["CANCELADA", "REJEITADA", "EXPIRADA", "ATENDIDA"].includes(reserva.status)) {
      const texto = document.createElement("p");
      texto.textContent = { CANCELADA: "Reserva cancelada.", REJEITADA: "Solicitação não aprovada pela biblioteca.",
        EXPIRADA: "O prazo de retirada desta reserva terminou.", ATENDIDA: "Solicitação atendida pela biblioteca." }[reserva.status];
      informacoes.append(texto);
    }
    return informacoes;
  };

  const criarCard = (reserva) => {
    const card = document.createElement("article");
    card.className = "reservation-card";
    card.dataset.reservaId = reserva.id;

    const caixaCapa = document.createElement("div");
    caixaCapa.className = "reservation-card__cover";
    const capa = document.createElement("img");
    capa.src = obterUrlCapa(reserva.obra?.capa);
    capa.alt = reserva.obra?.titulo
      ? `Capa da obra ${reserva.obra.titulo}`
      : "Capa da obra";
    capa.loading = "lazy";
    capa.addEventListener("error", () => { capa.src = "/img/vazio.gif"; }, {
      once: true,
    });
    caixaCapa.append(capa);

    const conteudo = document.createElement("div");
    conteudo.className = "reservation-card__content";
    const cabecalho = document.createElement("div");
    cabecalho.className = "reservation-card__header";
    const titulos = document.createElement("div");
    const titulo = document.createElement("h3");
    titulo.textContent = reserva.obra?.titulo || "Título não informado";
    const autor = document.createElement("p");
    autor.className = "reservation-card__author";
    autor.textContent = reserva.obra?.autor || "Autor não informado";
    titulos.append(titulo, autor);
    cabecalho.append(titulos, criarStatus(reserva));

    const metadados = document.createElement("div");
    metadados.className = "reservation-card__metadata";
    if (reserva.criadoEm) {
      metadados.append(criarMeta("Solicitada em", formatarData(reserva.criadoEm)));
    }
    if (reserva.obra?.isbn) metadados.append(criarMeta("ISBN", reserva.obra.isbn));

    const acoes = document.createElement("div");
    acoes.className = "reservation-card__actions";
    if (reserva.podeCancelar) {
      const cancelar = document.createElement("button");
      cancelar.type = "button";
      cancelar.className = "btn-reservation btn-reservation--danger";
      cancelar.textContent = "Cancelar reserva";
      cancelar.addEventListener("click", () => aoCancelar({ reserva, card, botao: cancelar }));
      acoes.append(cancelar);
    }

    conteudo.append(cabecalho, criarInformacoes(reserva), metadados, acoes);
    card.append(caixaCapa, conteudo);
    return card;
  };

  const renderizar = (pagina, { focar = false } = {}) => {
    limpar();
    if (!pagina || !Array.isArray(pagina.itens)) { mostrarErro(); return; }
    if (!pagina.itens.length) { mostrarVazio(); return; }
    const lista = document.createElement("div");
    lista.className = "reservation-list";
    pagina.itens.forEach(reserva => lista.append(criarCard(reserva)));
    const nav = document.createElement("nav");
    nav.className = "reservation-pagination";
    nav.setAttribute("aria-label", historico ? "Páginas do histórico de reservas" : "Páginas das reservas ativas");
    const adicionar = (texto, destino, habilitado) => {
      const botao = document.createElement("button");
      botao.type = "button";
      botao.className = "btn-reservation";
      botao.textContent = texto;
      botao.disabled = !habilitado;
      botao.addEventListener("click", () => aoNavegar(destino));
      nav.append(botao);
    };
    adicionar("Anterior", pagina.pagina - 1, pagina.pagina > 0);
    const total = document.createElement("span");
    total.textContent = `Página ${pagina.pagina + 1} de ${pagina.totalPaginas} · ${pagina.totalItens} reservas`;
    total.setAttribute("aria-live", "polite");
    nav.append(total);
    adicionar("Próxima", pagina.pagina + 1, pagina.pagina + 1 < pagina.totalPaginas);
    container.append(lista, nav);
    if (focar) { nav.tabIndex = -1; nav.focus({ preventScroll: true }); }
  };

  return { mostrarCarregando, mostrarErro, renderizar };
}

export { criarPainelReservasPerfil };
