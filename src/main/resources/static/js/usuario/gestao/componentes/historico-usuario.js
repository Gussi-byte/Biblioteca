import { notificar } from "../../../compartilhado/componentes/toast.js";
import {
  consultarHistoricoUsuario,
  reverterAlteracaoUsuario,
} from "../api/api-gestao-usuarios.js";
import { formatarData } from "./apresentacao-usuario.js";

function criarControladorHistorico({ confirmar, aoAtualizar }) {
  function criarPainel(usuario) {
    const painel = document.createElement("section");
    painel.className = "user-history";
    painel.id = `user-history-${usuario.id}`;
    painel.hidden = true;
    painel.setAttribute("aria-live", "polite");
    return painel;
  }

  function ocultar(painel, botao) {
    painel.hidden = true;
    botao.textContent = "Ver histórico";
    botao.setAttribute("aria-expanded", "false");
  }

  async function reverter(usuarioId, item, botao) {
    const confirmado = await confirmar({
      titulo: "Reverter alteração",
      mensagem: `${item.titulo}\n\nO estado anterior do usuário será restaurado.`,
      rotulo: "Reverter",
    });
    if (!confirmado) return;
    botao.disabled = true;
    try {
      await reverterAlteracaoUsuario(usuarioId, item.id);
      notificar("success", "A alteração administrativa foi revertida.", {
        title: "Estado restaurado",
      });
      await aoAtualizar();
    } catch (erro) {
      botao.disabled = false;
      notificar("error", erro.message, { title: "Reversão não concluída" });
    }
  }

  function criarCabecalho(painel, historico, botaoAlternancia) {
    const cabecalho = document.createElement("div");
    cabecalho.className = "history-summary";
    const identidade = document.createElement("div");
    identidade.className = "history-summary__identity";
    const iconeCabecalho = document.createElement("span");
    iconeCabecalho.className = "history-summary__icon";
    const desenhoCabecalho = document.createElement("i");
    desenhoCabecalho.className = "fa-solid fa-clock-rotate-left";
    desenhoCabecalho.setAttribute("aria-hidden", "true");
    iconeCabecalho.append(desenhoCabecalho);
    const copiaCabecalho = document.createElement("div");
    const titulo = document.createElement("strong");
    titulo.textContent = "Histórico de atividades";
    const usuario = document.createElement("small");
    usuario.textContent = historico.nomeUsuario;
    copiaCabecalho.append(titulo, usuario);
    identidade.append(iconeCabecalho, copiaCabecalho);

    const totais = document.createElement("div");
    totais.className = "history-totals";
    [
      [historico.totalEmprestimos, "Empréstimos"],
      [historico.totalReservas, "Reservas"],
      [historico.totalAlteracoes, "Alterações"],
    ].forEach(([quantidade, rotulo]) => {
      const total = document.createElement("span");
      const numero = document.createElement("strong");
      numero.textContent = quantidade;
      const texto = document.createElement("small");
      texto.textContent = rotulo;
      total.append(numero, texto);
      totais.append(total);
    });

    const controles = document.createElement("div");
    controles.className = "history-summary__controls";
    const recolher = document.createElement("button");
    recolher.type = "button";
    recolher.className = "history-collapse-button";
    recolher.textContent = "Ocultar histórico";
    recolher.setAttribute("aria-controls", painel.id);
    recolher.addEventListener("click", () => {
      ocultar(painel, botaoAlternancia);
      botaoAlternancia
        .closest(".user-actions-menu")
        ?.querySelector(".user-actions-menu__trigger")
        ?.focus();
    });
    controles.append(totais, recolher);
    cabecalho.append(identidade, controles);
    return cabecalho;
  }

  function criarItem(historico, item) {
    const linha = document.createElement("div");
    const emprestimo = item.tipo === "EMPRESTIMO";
    const gestao = item.tipo.startsWith("GESTAO_");
    const classeTipo = gestao ? "management" : emprestimo ? "loan" : "reservation";
    linha.className = `history-item history-item--${classeTipo}`;

    const icone = document.createElement("span");
    icone.className = "history-icon";
    const desenho = document.createElement("i");
    desenho.className = gestao
      ? "fa-solid fa-user-gear"
      : emprestimo
        ? "fa-solid fa-book-arrow-right"
        : "fa-solid fa-bookmark";
    desenho.setAttribute("aria-hidden", "true");
    icone.append(desenho);

    const conteudo = document.createElement("div");
    conteudo.className = "history-content";
    const obra = document.createElement("strong");
    obra.textContent = item.titulo;
    const detalhe = document.createElement("small");
    detalhe.textContent = gestao
      ? `Alteração por ${item.operador ?? "administrador"} · ${formatarData(item.ocorridoEm)}`
      : `${emprestimo ? "Empréstimo" : "Reserva"} em ${formatarData(item.ocorridoEm)}`;
    conteudo.append(obra, detalhe);

    const estado = document.createElement("span");
    estado.className = "history-status";
    estado.textContent = item.status.replaceAll("_", " ");
    const acoes = document.createElement("div");
    acoes.className = "history-item-actions";
    acoes.append(estado);
    if (item.reversivel) {
      const botaoReverter = document.createElement("button");
      botaoReverter.type = "button";
      botaoReverter.className = "history-revert";
      botaoReverter.textContent = "Reverter";
      botaoReverter.addEventListener("click", () => reverter(
        historico.usuarioId,
        item,
        botaoReverter,
      ));
      acoes.append(botaoReverter);
    }
    linha.append(icone, conteudo, acoes);
    return linha;
  }

  function criarEstadoVazio() {
    const vazio = document.createElement("div");
    vazio.className = "history-empty";
    const icone = document.createElement("span");
    const desenho = document.createElement("i");
    desenho.className = "fa-regular fa-folder-open";
    desenho.setAttribute("aria-hidden", "true");
    icone.append(desenho);
    const copia = document.createElement("div");
    const titulo = document.createElement("strong");
    titulo.textContent = "Nenhuma movimentação registrada";
    const descricao = document.createElement("p");
    descricao.textContent = "Empréstimos, reservas e alterações administrativas aparecerão aqui.";
    copia.append(titulo, descricao);
    vazio.append(icone, copia);
    return vazio;
  }

  function renderizar(painel, historico, botaoAlternancia) {
    const cabecalho = criarCabecalho(painel, historico, botaoAlternancia);
    const lista = document.createElement("div");
    lista.className = "history-list";
    lista.replaceChildren(
      ...historico.itens.map((item) => criarItem(historico, item)),
    );
    if (!historico.itens.length) lista.append(criarEstadoVazio());
    painel.replaceChildren(cabecalho, lista);
  }

  async function alternar(usuario, botao) {
    const painel = document.getElementById(`user-history-${usuario.id}`);
    if (!painel.hidden) {
      ocultar(painel, botao);
      return;
    }
    painel.hidden = false;
    botao.setAttribute("aria-expanded", "true");
    botao.disabled = true;
    painel.textContent = "Carregando histórico…";
    try {
      renderizar(
        painel,
        await consultarHistoricoUsuario(usuario.id),
        botao,
      );
      botao.textContent = "Ocultar histórico";
    } catch (erro) {
      painel.textContent = erro.message;
      botao.textContent = "Tentar histórico";
    } finally {
      botao.disabled = false;
    }
  }

  return Object.freeze({ alternar, criarPainel });
}

export { criarControladorHistorico };
