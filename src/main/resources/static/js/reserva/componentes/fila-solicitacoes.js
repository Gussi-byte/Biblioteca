import {
  formatarData,
  formatarDataHora,
} from "../../compartilhado/utilitarios/datas.js";
import { obterIniciais } from "../../compartilhado/utilitarios/textos.js";
import { obterUrlCapa } from "../../compartilhado/utilitarios/recursos.js";

function criarFilaSolicitacoes({ aoAbrirReserva, aoAbrirRenovacao, aoAtualizar }) {
  const abas = document.getElementById("abasStatus");
  const abaSolicitacoes = abas?.querySelector('[data-status="SOLICITACOES"]');
  const painelEmprestimos = document.getElementById("painelTabelaEmprestimos");
  const rodapeEmprestimos = document.getElementById("rodapeTabelaEmprestimos");
  const contadorEmprestimos = document.getElementById("contadorEmprestimos");
  const painel = document.getElementById("painelSolicitacoes");
  const tabela = document.getElementById("tabelaSolicitacoesBody");
  const contador = document.getElementById("contadorSolicitacoes");
  const contadorAba = document.getElementById("contadorSolicitacoesAba");
  const botaoAtualizar =
    document.getElementById("botaoAtualizar")
    || document.getElementById("atualizarEmprestimos");
  let reservas = [];
  let renovacoes = [];

  const disponivel = Boolean(abas && abaSolicitacoes && painel && tabela);
  const pendentes = (itens) => itens.filter((item) => item.status === "PENDENTE");

  const estadoTabela = (mensagem) => {
    if (!tabela) return;
    const linha = document.createElement("tr");
    const celula = document.createElement("td");
    celula.colSpan = 5;
    celula.className = "requests-table__state";
    celula.textContent = mensagem;
    linha.append(celula);
    tabela.replaceChildren(linha);
  };

  const criarIcone = (classe) => {
    const icone = document.createElement("i");
    icone.className = classe;
    icone.setAttribute("aria-hidden", "true");
    return icone;
  };

  const criarBadge = (tipo) => {
    const badge = document.createElement("span");
    const renovacao = tipo === "RENOVACAO";
    badge.className = `request-kind-badge request-kind-badge--${renovacao ? "renewal" : "reservation"}`;
    badge.append(
      criarIcone(renovacao ? "fa-solid fa-rotate" : "fa-regular fa-bookmark"),
      document.createTextNode(renovacao ? " Renovação" : " Reserva"),
    );
    return badge;
  };

  const criarStatusPendente = () => {
    const badge = document.createElement("span");
    badge.className = "request-pending-badge";
    const texto = document.createElement("span");
    texto.textContent = "Pendente";
    badge.append(criarIcone("fa-solid fa-circle"), texto);
    return badge;
  };

  const criarLeitor = (nome, detalhe) => {
    const leitor = document.createElement("div");
    leitor.className = "requests-reader";
    const avatar = document.createElement("span");
    avatar.className = "requests-reader__avatar";
    avatar.textContent = obterIniciais(nome);
    const texto = document.createElement("div");
    const titulo = document.createElement("strong");
    titulo.textContent = nome || "Usuário não informado";
    const complemento = document.createElement("small");
    complemento.textContent = detalhe;
    texto.append(titulo, complemento);
    leitor.append(avatar, texto);
    return leitor;
  };

  const criarBotao = (atributo, id, titulo) => {
    const botao = document.createElement("button");
    botao.type = "button";
    botao.className = "request-view-btn";
    botao.dataset[atributo] = String(id);
    botao.title = titulo;
    botao.append(criarIcone("fa-regular fa-eye"));
    return botao;
  };

  const criarLinhaReserva = (reserva) => {
    const linha = document.createElement("tr");
    linha.dataset.tipoSolicitacao = "RESERVA";
    const obra = document.createElement("td");
    const blocoObra = document.createElement("div");
    blocoObra.className = "requests-book";
    const capa = document.createElement("img");
    capa.className = "requests-book__cover";
    capa.src = obterUrlCapa(reserva.obra?.capa);
    capa.alt = `Capa de ${reserva.obra?.titulo || "obra"}`;
    capa.addEventListener("error", () => { capa.src = "/img/vazio.gif"; }, {
      once: true,
    });
    const textoObra = document.createElement("div");
    const titulo = document.createElement("strong");
    titulo.textContent = reserva.obra?.titulo || "Título não informado";
    const autor = document.createElement("small");
    autor.textContent = reserva.obra?.autor || "Autor não informado";
    textoObra.append(criarBadge("RESERVA"), titulo, autor);
    blocoObra.append(capa, textoObra);
    obra.append(blocoObra);

    const leitor = document.createElement("td");
    leitor.append(
      criarLeitor(
        reserva.usuario?.nome,
        reserva.usuario?.email || "E-mail não informado",
      ),
    );
    const data = document.createElement("td");
    data.textContent = formatarDataHora(reserva.criadoEm);
    const status = document.createElement("td");
    status.append(criarStatusPendente());
    const acao = document.createElement("td");
    acao.append(criarBotao("reservaId", reserva.id, "Analisar reserva"));
    linha.append(obra, leitor, data, status, acao);
    return linha;
  };

  const criarLinhaRenovacao = (renovacao) => {
    const linha = document.createElement("tr");
    linha.dataset.tipoSolicitacao = "RENOVACAO";
    const obra = document.createElement("td");
    const blocoObra = document.createElement("div");
    blocoObra.className = "requests-book";
    const textoObra = document.createElement("div");
    const titulo = document.createElement("strong");
    titulo.textContent = renovacao.obra || "Obra não informada";
    const prazo = document.createElement("small");
    prazo.textContent = `Empréstimo #${renovacao.emprestimoId ?? "—"} • prazo ${formatarData(renovacao.devolucaoAtual)}`;
    textoObra.append(criarBadge("RENOVACAO"), titulo, prazo);
    blocoObra.append(textoObra);
    obra.append(blocoObra);

    const leitor = document.createElement("td");
    leitor.append(
      criarLeitor(
        renovacao.usuario,
        `ID: ${renovacao.usuarioId ?? "—"}`,
      ),
    );
    const data = document.createElement("td");
    data.textContent = formatarDataHora(renovacao.solicitadoEm);
    const status = document.createElement("td");
    status.append(criarStatusPendente());
    const acao = document.createElement("td");
    acao.append(
      criarBotao("renovacaoId", renovacao.id, "Analisar renovação"),
    );
    linha.append(obra, leitor, data, status, acao);
    return linha;
  };

  const atualizarContadores = () => {
    const total = pendentes(reservas).length + pendentes(renovacoes).length;
    if (contadorAba) {
      contadorAba.textContent = String(total);
      contadorAba.hidden = total === 0;
    }
    if (contador) {
      contador.textContent = total === 1
        ? "Exibindo 1 solicitação pendente"
        : `Exibindo ${total} solicitações pendentes`;
    }
  };

  const renderizar = (novosDados) => {
    reservas = novosDados.reservas || [];
    renovacoes = novosDados.renovacoes || [];
    atualizarContadores();
    const itens = [
      ...pendentes(reservas).map((item) => ({ tipo: "RESERVA", data: item.criadoEm, item })),
      ...pendentes(renovacoes).map((item) => ({ tipo: "RENOVACAO", data: item.solicitadoEm, item })),
    ].sort((a, b) => new Date(a.data || 0) - new Date(b.data || 0));
    if (!itens.length) {
      estadoTabela("Nenhuma solicitação aguardando análise.");
      return;
    }
    tabela.replaceChildren(
      ...itens.map(({ tipo, item }) =>
        tipo === "RESERVA" ? criarLinhaReserva(item) : criarLinhaRenovacao(item),
      ),
    );
  };

  const mostrarPainel = (ativo) => {
    if (!disponivel) return;
    painel.hidden = !ativo;
    [painelEmprestimos, rodapeEmprestimos, contadorEmprestimos].forEach((elemento) => {
      if (!elemento) return;
      elemento.hidden = ativo;
      elemento.style.display = ativo ? "none" : "";
    });
    document.querySelectorAll("[data-loan-only]").forEach((elemento) => {
      elemento.hidden = ativo;
      elemento.style.display = ativo ? "none" : "";
    });
  };

  abas?.addEventListener("click", (evento) => {
    const botao = evento.target.closest("button[data-status]");
    if (!botao) return;
    const ativo = botao.dataset.status === "SOLICITACOES";
    mostrarPainel(ativo);
    if (ativo) aoAtualizar({ silencioso: true });
  });
  tabela?.addEventListener("click", (evento) => {
    const botaoReserva = evento.target.closest("[data-reserva-id]");
    const botaoRenovacao = evento.target.closest("[data-renovacao-id]");
    if (botaoReserva) {
      const reserva = reservas.find((item) => item.id === Number(botaoReserva.dataset.reservaId));
      if (reserva) aoAbrirReserva(reserva);
    } else if (botaoRenovacao) {
      const renovacao = renovacoes.find((item) => item.id === Number(botaoRenovacao.dataset.renovacaoId));
      if (renovacao) aoAbrirRenovacao(renovacao);
    }
  });
  botaoAtualizar?.addEventListener("click", async () => {
    const ativa = abas?.querySelector("button[data-status].active")?.dataset.status;
    if (ativa !== "SOLICITACOES") return;
    botaoAtualizar.disabled = true;
    try {
      await aoAtualizar({ silencioso: true, notificarSucesso: true });
    } finally {
      botaoAtualizar.disabled = false;
    }
  });

  return { disponivel, estadoTabela, renderizar };
}

export { criarFilaSolicitacoes };
