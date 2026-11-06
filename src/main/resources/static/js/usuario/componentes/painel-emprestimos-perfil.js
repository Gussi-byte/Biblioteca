import {
  listarEmprestimosAtuais,
  listarRenovacoesAtuais,
  solicitarRenovacaoEmprestimo,
} from "../api/api-perfil.js";
import { notificar } from "../../compartilhado/componentes/toast.js";
import { formatarData } from "../../compartilhado/utilitarios/datas.js";
import { obterUrlCapa } from "../../compartilhado/utilitarios/recursos.js";

function criarPainelEmprestimosPerfil({ documento = document, ambiente = globalThis } = {}) {
  const selecionar = (seletor) => documento.querySelector(seletor);
  const definirTexto = (seletor, valor) => {
    const elemento = selecionar(seletor);
    if (elemento) elemento.textContent = valor ?? "—";
  };
  const criarElemento = (tag, classe, valor) => {
    const elemento = documento.createElement(tag);
    if (classe) elemento.className = classe;
    if (valor != null) elemento.textContent = String(valor);
    return elemento;
  };

  let renovacoes = [];
  let emprestimoModal = null;
  let ultimoElementoFocado = null;

  const estaAtivo = (emprestimo) => emprestimo.status === "ATIVO";
  const renovacaoPendente = (id) =>
    renovacoes.find((item) => item.emprestimoId === id && item.status === "PENDENTE");
  const ultimaRenovacao = (id) =>
    renovacoes.find((item) => item.emprestimoId === id);
  const notificarPainel = (tipo, mensagem, titulo) =>
    notificar(tipo, mensagem, titulo ? { title: titulo } : {});

  function configurarBotaoRenovar(botao, emprestimo) {
    if (!botao) return;
    const pendente = renovacaoPendente(emprestimo.id);
    const atrasado = Number(emprestimo.diasRestantes) < 0;
    botao.dataset.emprestimoId = String(emprestimo.id);
    botao.classList.toggle("is-pending", Boolean(pendente));
    if (pendente) {
      botao.disabled = true;
      botao.title = "Existe uma solicitação aguardando análise da biblioteca.";
      botao.innerHTML = '<i class="fa-regular fa-clock"></i> Renovação pendente';
    } else if (atrasado) {
      botao.disabled = true;
      botao.title = "Empréstimos em atraso exigem atendimento da biblioteca.";
      botao.innerHTML = '<i class="fa-solid fa-rotate"></i> Renovar empréstimo';
    } else {
      botao.disabled = false;
      botao.title = "Enviar solicitação de renovação para a biblioteca";
      botao.innerHTML = '<i class="fa-solid fa-rotate"></i> Solicitar renovação';
    }
  }

  async function solicitarRenovacao(emprestimo, botao) {
    if (!emprestimo || botao?.disabled) return;
    const textoOriginal = botao.innerHTML;
    botao.disabled = true;
    botao.innerHTML = '<i class="fa-solid fa-spinner fa-spin"></i> Enviando...';
    try {
      renovacoes.unshift(await solicitarRenovacaoEmprestimo(emprestimo.id));
      notificarPainel(
        "success",
        "Sua solicitação foi enviada para análise da biblioteca.",
        "Renovação solicitada",
      );
      await carregarEmprestimos();
    } catch (erro) {
      console.error("Solicitação de renovação", erro);
      botao.disabled = false;
      botao.innerHTML = textoOriginal;
      notificarPainel(
        "error",
        erro.message,
        "Não foi possível solicitar a renovação",
      );
    }
  }

  function fecharDetalhes() {
    const modal = selecionar("#loanModal");
    if (!modal || modal.hidden) return;
    modal.classList.remove("is-open");
    modal.setAttribute("aria-hidden", "true");
    documento.body.classList.remove("modal-open");
    ambiente.setTimeout(() => {
      modal.hidden = true;
      emprestimoModal = null;
      ultimoElementoFocado?.focus?.();
      ultimoElementoFocado = null;
    }, 180);
  }

  function exibirDetalhes(emprestimo, botao) {
    emprestimoModal = emprestimo;
    ultimoElementoFocado = botao || documento.activeElement;
    const modal = selecionar("#loanModal");
    if (!modal) return;
    const campos = {
      "#modalCategory": emprestimo.categoria,
      "#modalBookTitle": emprestimo.titulo,
      "#modalAuthor": emprestimo.autor,
      "#modalYear": emprestimo.ano,
      "#modalEdition": emprestimo.edicao,
      "#modalIsbn": emprestimo.isbn,
      "#modalPages": emprestimo.paginas,
      "#modalLanguage": emprestimo.idioma,
      "#modalSummary": emprestimo.descricao,
      "#modalLoanDate": formatarData(emprestimo.dataEmprestimo),
      "#modalReturnDate": formatarData(emprestimo.dataDevolucaoPrevista),
      "#modalRemaining": emprestimo.status === "DEVOLVIDO"
        ? "Devolvido"
        : emprestimo.diasRestantes < 0
          ? `${Math.abs(emprestimo.diasRestantes)} dia(s) em atraso`
          : `${emprestimo.diasRestantes} dia(s) restantes`,
    };
    Object.entries(campos).forEach(([seletor, valor]) =>
      definirTexto(seletor, valor || "—"),
    );

    const capa = selecionar("#modalCover");
    if (capa) {
      capa.src = obterUrlCapa(emprestimo.capa);
      capa.onerror = () => {
        capa.onerror = null;
        capa.src = "/img/vazio.gif";
      };
    }

    const status = selecionar("#modalRenewalStatus");
    const ultima = ultimaRenovacao(emprestimo.id);
    if (status) {
      status.hidden = !ultima;
      status.className = `modal-renewal-status${ultima?.status === "PENDENTE" ? " is-pending" : ""}`;
      if (ultima?.status === "PENDENTE") {
        status.textContent = `Renovação solicitada em análise. Prazo atual: ${formatarData(emprestimo.dataDevolucaoPrevista)}.`;
      } else if (ultima?.status === "APROVADA") {
        status.textContent = `Última renovação aprovada. Nova devolução: ${formatarData(ultima.novaDataDevolucao || emprestimo.dataDevolucaoPrevista)}.`;
      } else if (ultima?.status === "REJEITADA") {
        status.textContent = `Última solicitação de renovação foi rejeitada${ultima.observacao ? `: ${ultima.observacao}` : "."}`;
      }
    }

    const renovar = modal.querySelector(".modal-renew");
    configurarBotaoRenovar(renovar, emprestimo);
    if (renovar) renovar.onclick = () => solicitarRenovacao(emprestimo, renovar);
    const cancelar = modal.querySelector(".modal-cancel-loan");
    if (cancelar) {
      cancelar.disabled = true;
      cancelar.title = "Cancelamento indisponível nesta etapa";
    }
    modal.hidden = false;
    modal.classList.add("is-open");
    modal.setAttribute("aria-hidden", "false");
    documento.body.classList.add("modal-open");
    modal.querySelector(".loan-modal")?.focus();
  }

  function renderizar(emprestimosRecebidos) {
    const lista = selecionar("#profileLoansList");
    const vazio = selecionar("#profileLoansEmpty");
    if (!lista || !vazio) return;
    lista.replaceChildren();
    const ativos = emprestimosRecebidos.filter(estaAtivo);
    vazio.hidden = ativos.length > 0;
    const titulo = selecionar("#profileLoansEmptyTitle");
    if (titulo) titulo.textContent = "Nenhum empréstimo ativo";
    const mensagem = vazio.querySelector("p");
    if (mensagem) {
      mensagem.textContent = "Você não possui obras emprestadas no momento.";
    }

    ativos.forEach((emprestimo) => {
      const cartao = criarElemento("article", "loan-card");
      const capa = criarElemento("img", "book-cover");
      capa.src = obterUrlCapa(emprestimo.capa);
      capa.alt = `Capa de ${emprestimo.titulo || "obra"}`;
      capa.onerror = () => {
        capa.onerror = null;
        capa.src = "/img/vazio.gif";
      };
      const informacoes = criarElemento("div", "book-info");
      informacoes.append(
        criarElemento("h3", "", emprestimo.titulo || "Obra sem título"),
        criarElemento("p", "author", emprestimo.autor || "Autor não informado"),
        criarElemento("span", "category", emprestimo.categoria || "Obra"),
      );
      const ultima = ultimaRenovacao(emprestimo.id);
      if (ultima) {
        const nota = criarElemento("p", "loan-renewal-note");
        nota.textContent = ultima.status === "PENDENTE"
          ? "Renovação aguardando análise"
          : ultima.status === "APROVADA"
            ? "Última renovação aprovada"
            : "Última renovação rejeitada";
        informacoes.append(nota);
      }
      const devolucao = criarElemento("div", "return-block");
      devolucao.append(
        criarElemento(
          "div",
          "return-date",
          `Devolução prevista: ${formatarData(emprestimo.dataDevolucaoPrevista)}`,
        ),
        criarElemento(
          "div",
          emprestimo.diasRestantes < 0 ? "remaining danger" : "remaining success",
          emprestimo.diasRestantes < 0
            ? `${Math.abs(emprestimo.diasRestantes)} dia(s) em atraso`
            : `${emprestimo.diasRestantes} dia(s) restantes`,
        ),
      );
      const acoes = criarElemento("div", "loan-actions");
      const detalhes = criarElemento("button", "details-button", "Ver detalhes");
      detalhes.type = "button";
      detalhes.addEventListener("click", () => exibirDetalhes(emprestimo, detalhes));
      const renovar = criarElemento("button", "quick-renew-button");
      renovar.type = "button";
      configurarBotaoRenovar(renovar, emprestimo);
      renovar.addEventListener("click", () => solicitarRenovacao(emprestimo, renovar));
      acoes.append(
        criarElemento(
          "span",
          emprestimo.diasRestantes < 0
            ? "status status-warning"
            : "status status-success",
          emprestimo.diasRestantes < 0 ? "Atrasado" : "Em dia",
        ),
        detalhes,
        renovar,
      );
      cartao.append(capa, informacoes, devolucao, acoes);
      lista.append(cartao);
    });

    const resumo = selecionar(".summary-item.green strong");
    if (resumo) resumo.textContent = String(ativos.length);
    const atrasados = selecionar(".summary-item.red strong");
    if (atrasados) {
      atrasados.textContent = String(
        ativos.filter((item) => item.diasRestantes < 0).length,
      );
    }
    const uso = selecionar(".usage-box");
    if (uso) uso.hidden = true;
  }

  async function carregarRenovacoes() {
    try {
      const dados = await listarRenovacoesAtuais();
      renovacoes = Array.isArray(dados) ? dados : [];
    } catch (erro) {
      console.error("Perfil: renovações", erro);
      renovacoes = [];
    }
  }

  async function carregarEmprestimos() {
    try {
      const emprestimos = await listarEmprestimosAtuais();
      if (!Array.isArray(emprestimos)) {
        throw new Error("Formato de resposta inesperado");
      }
      renderizar(emprestimos);
      if (emprestimoModal) {
        const atualizado = emprestimos.find(
          (emprestimo) => emprestimo.id === emprestimoModal.id,
        );
        if (atualizado) emprestimoModal = atualizado;
      }
    } catch (erro) {
      console.error("Perfil: empréstimos", erro);
      const vazio = selecionar("#profileLoansEmpty");
      if (vazio) {
        vazio.hidden = false;
        const titulo = selecionar("#profileLoansEmptyTitle");
        if (titulo) titulo.textContent = "Falha ao carregar empréstimos";
        const mensagem = vazio.querySelector("p");
        if (mensagem) {
          mensagem.textContent =
            "Não foi possível carregar os empréstimos. Atualize a página para tentar novamente.";
        }
      }
    }
  }

  async function carregar() {
    await carregarRenovacoes();
    await carregarEmprestimos();
  }

  const modal = selecionar("#loanModal");
  modal?.querySelectorAll(".modal-close, .modal-secondary-close").forEach((botao) =>
    botao.addEventListener("click", fecharDetalhes),
  );
  modal?.addEventListener("click", (evento) => {
    if (evento.target === modal) fecharDetalhes();
  });
  documento.addEventListener("keydown", (evento) => {
    if (evento.key === "Escape") fecharDetalhes();
  });

  const reservas = selecionar(".summary-item.blue strong");
  if (reservas) reservas.textContent = "—";
  const uso = selecionar(".usage-box");
  if (uso) uso.hidden = true;

  return { carregar };
}

export { criarPainelEmprestimosPerfil };
