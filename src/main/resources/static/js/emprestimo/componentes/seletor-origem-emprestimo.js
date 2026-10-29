import { formatarDataHora } from "../../compartilhado/utilitarios/datas.js";

function normalizarBusca(valor) {
  return String(valor ?? "")
    .normalize("NFD")
    .replace(/[\u0300-\u036f]/g, "")
    .toLowerCase()
    .trim();
}

function criarSeletorOrigemEmprestimo({ raiz = document } = {}) {
  const abas = [...raiz.querySelectorAll("[data-loan-origin]")];
  const painelManual = raiz.querySelector("#painelEmprestimoManual");
  const painelReserva = raiz.querySelector("#painelEmprestimoReserva");
  const lista = raiz.querySelector("[data-approved-list]");
  const busca = raiz.querySelector("[data-approved-search]");
  const contador = raiz.querySelector("[data-approved-count]");
  const descricao = raiz.querySelector("#modalEmprestimoDescricao");
  const rotuloEnvio = raiz.querySelector("[data-loan-submit-label]");
  const botaoEnvio = raiz.querySelector("[data-loan-submit]");
  const resumoSelecao = raiz.querySelector("[data-approved-selection]");
  const textoSelecao = raiz.querySelector("[data-approved-selection-text]");
  const campoBuscaObra = raiz.querySelector("[data-loan-work-picker] [data-search-input]");
  const camposManuais = [
    raiz.querySelector("#obraEmprestimo"),
    raiz.querySelector("#usuarioEmprestimo"),
  ].filter(Boolean);

  let modo = "manual";
  let reservas = [];
  let reservaSelecionadaId = null;

  function reservaSelecionada() {
    return reservas.find(
      (reserva) => String(reserva.id) === String(reservaSelecionadaId),
    ) ?? null;
  }

  function atualizarSelecao() {
    const reserva = reservaSelecionada();
    const usaReserva = modo === "reserva";

    if (resumoSelecao) resumoSelecao.hidden = !reserva;
    if (textoSelecao) {
      textoSelecao.textContent = reserva
        ? [reserva.obra?.titulo, reserva.usuario?.nome]
          .filter(Boolean)
          .join(" · ")
        : "";
    }
    if (botaoEnvio) botaoEnvio.disabled = usaReserva && !reserva;
  }

  function atualizarApresentacao() {
    const usaReserva = modo === "reserva";
    painelManual.hidden = usaReserva;
    painelReserva.hidden = !usaReserva;
    camposManuais.forEach((campo) => {
      campo.disabled = usaReserva;
    });

    abas.forEach((aba) => {
      const ativa = aba.dataset.loanOrigin === modo;
      aba.classList.toggle("active", ativa);
      aba.setAttribute("aria-selected", String(ativa));
      aba.tabIndex = ativa ? 0 : -1;
    });

    if (descricao) {
      descricao.textContent = usaReserva
        ? "Conclua a retirada de uma reserva já aprovada."
        : "Associe uma obra disponível a um usuário cadastrado.";
    }
    if (rotuloEnvio) {
      rotuloEnvio.textContent = usaReserva
        ? "Registrar retirada"
        : "Registrar empréstimo";
    }
    atualizarSelecao();
  }

  function selecionarModo(novoModo, { focar = true } = {}) {
    modo = novoModo === "reserva" ? "reserva" : "manual";
    atualizarApresentacao();
    if (!focar) return;
    if (modo === "reserva") busca?.focus();
    else campoBuscaObra?.focus();
  }

  function criarItem(reserva) {
    const documento = lista.ownerDocument;
    const item = documento.createElement("button");
    const selecionada = String(reserva.id) === String(reservaSelecionadaId);
    item.type = "button";
    item.className = "loan-reservation-card";
    item.dataset.reservationId = String(reserva.id);
    item.setAttribute("role", "radio");
    item.setAttribute("aria-checked", String(selecionada));
    item.classList.toggle("selected", selecionada);

    const indicador = documento.createElement("span");
    indicador.className = "loan-reservation-card__indicator";
    indicador.innerHTML = selecionada
      ? '<i class="fa-solid fa-check" aria-hidden="true"></i>'
      : '<i class="fa-solid fa-circle" aria-hidden="true"></i>';

    const conteudo = documento.createElement("span");
    conteudo.className = "loan-reservation-card__content";

    const topo = documento.createElement("span");
    topo.className = "loan-reservation-card__top";
    const titulo = documento.createElement("strong");
    titulo.textContent = reserva.obra?.titulo || "Obra não informada";
    const prazo = documento.createElement("small");
    prazo.textContent = reserva.expiraEm
      ? `Retirar até ${formatarDataHora(reserva.expiraEm)}`
      : "Prazo não informado";
    topo.append(titulo, prazo);

    const leitor = documento.createElement("span");
    leitor.className = "loan-reservation-card__reader";
    leitor.textContent = [reserva.usuario?.nome, reserva.usuario?.email]
      .filter(Boolean)
      .join(" · ") || "Leitor não informado";

    const detalhes = documento.createElement("span");
    detalhes.className = "loan-reservation-card__details";
    detalhes.textContent = [
      reserva.obra?.autor,
      reserva.obra?.isbn ? `ISBN ${reserva.obra.isbn}` : null,
    ].filter(Boolean).join(" · ") || "Dados bibliográficos não informados";

    conteudo.append(topo, leitor, detalhes);
    item.append(indicador, conteudo);
    item.addEventListener("click", () => {
      reservaSelecionadaId = reserva.id;
      lista.querySelectorAll("[data-reservation-id]").forEach((opcao) => {
        const ativa = opcao.dataset.reservationId === String(reserva.id);
        opcao.classList.toggle("selected", ativa);
        opcao.setAttribute("aria-checked", String(ativa));
        const icone = opcao.querySelector(".loan-reservation-card__indicator i");
        if (icone) {
          icone.className = ativa
            ? "fa-solid fa-check"
            : "fa-solid fa-circle";
        }
      });
      atualizarSelecao();
    });
    return item;
  }

  function renderizarReservas() {
    if (!lista) return;
    const termo = normalizarBusca(busca?.value);
    const visiveis = reservas.filter((reserva) => normalizarBusca([
      reserva.obra?.titulo,
      reserva.obra?.autor,
      reserva.obra?.isbn,
      reserva.usuario?.nome,
      reserva.usuario?.email,
    ].filter(Boolean).join(" ")).includes(termo));

    lista.replaceChildren();
    if (visiveis.length === 0) {
      const estado = lista.ownerDocument.createElement("p");
      estado.className = "loan-reservations__state";
      estado.textContent = reservas.length === 0
        ? "Nenhuma reserva aprovada aguarda retirada."
        : "Nenhuma reserva corresponde à busca.";
      lista.appendChild(estado);
      return;
    }
    visiveis.forEach((reserva) => lista.appendChild(criarItem(reserva)));
  }

  function atualizarReservas(novasReservas = []) {
    reservas = Array.isArray(novasReservas) ? novasReservas : [];
    if (!reservas.some((reserva) => String(reserva.id)
      === String(reservaSelecionadaId))) {
      reservaSelecionadaId = null;
    }
    if (contador) contador.textContent = String(reservas.length);
    renderizarReservas();
    atualizarSelecao();
  }

  function reiniciar() {
    reservaSelecionadaId = null;
    if (busca) busca.value = "";
    selecionarModo("manual", { focar: false });
    renderizarReservas();
    atualizarSelecao();
  }

  abas.forEach((aba, indice) => {
    aba.addEventListener("click", () => selecionarModo(aba.dataset.loanOrigin));
    aba.addEventListener("keydown", (evento) => {
      if (!["ArrowLeft", "ArrowRight"].includes(evento.key)) return;
      evento.preventDefault();
      const direcao = evento.key === "ArrowRight" ? 1 : -1;
      const proxima = abas[(indice + direcao + abas.length) % abas.length];
      selecionarModo(proxima.dataset.loanOrigin);
      proxima.focus();
    });
  });
  busca?.addEventListener("input", renderizarReservas);
  atualizarApresentacao();

  return {
    atualizarReservas,
    obterModo: () => modo,
    obterReservaSelecionada: reservaSelecionada,
    reiniciar,
    selecionarModo,
  };
}

export { criarSeletorOrigemEmprestimo, normalizarBusca };
