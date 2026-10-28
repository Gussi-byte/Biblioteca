/*
 * Gestão administrativa de empréstimos.
 * A lista recebida da API alimenta resumo, filtros e tabela; os modais cuidam
 * do registro, da devolução e da exclusão sem duplicar o estado do servidor.
 */
import {
  formatarData as formatarDataBR,
  formatarDataParaInput,
} from "../compartilhado/utilitarios/datas.js";
import { toast } from "../compartilhado/componentes/toast.js";
import {
  atualizarStatusCarregamento,
  manterCarregamentoPagina,
} from "../compartilhado/componentes/page-loader.js";
import {
  atenderReserva,
  criarEmprestimo,
  devolverEmprestimo,
  excluirEmprestimo as excluirEmprestimoNaApi,
  listarEmprestimos,
  listarReservasAprovadas,
  obterOpcoesEmprestimo,
} from "./api/api-emprestimos.js";
import { criarPainelEmprestimos } from "./componentes/painel-emprestimos.js";
import { criarSeletorOrigemEmprestimo } from "./componentes/seletor-origem-emprestimo.js";
import { criarSeletorPesquisavel } from "./componentes/seletor-pesquisavel.js";
import { rotuloStatus } from "./regras/regras-emprestimos.js";

const liberarCarregamentoEmprestimos = manterCarregamentoPagina(
  "gestao-de-emprestimos",
);

let emprestimos = [];
let emprestimoPendenteExclusao = null;

const botaoAbrirModal = document.getElementById("abrirModalEmprestimo");
const modalEmprestimo = document.getElementById("modalEmprestimo");
const botaoFecharModal = document.getElementById("fecharModalEmprestimo");
const botaoCancelar = document.getElementById("cancelarModalEmprestimo");
const formularioEmprestimo = document.getElementById("formNovoEmprestimo");

const modalExcluirEmprestimo = document.getElementById(
  "modalExcluirEmprestimo",
);

const botaoCancelarExclusao = document.getElementById(
  "cancelarExclusaoEmprestimo",
);

const botaoConfirmarExclusao = document.getElementById(
  "confirmarExclusaoEmprestimo",
);

const textoConfirmacaoExclusao = document.getElementById(
  "textoConfirmacaoExclusao",
);

const campoObra = document.getElementById("obraEmprestimo");
const campoUsuario = document.getElementById("usuarioEmprestimo");
const campoDataEmprestimo = document.getElementById("dataEmprestimo");
const campoDataDevolucao = document.getElementById("dataDevolucao");
const campoObservacoes = document.getElementById("observacoesEmprestimo");

const filtroUsuario = document.getElementById("filtroUsuario");

const seletorObra = criarSeletorPesquisavel({
  raiz: document.querySelector("[data-loan-work-picker]"),
});
const seletorUsuario = criarSeletorPesquisavel({
  raiz: document.querySelector("[data-loan-user-picker]"),
});

const painelEmprestimos = criarPainelEmprestimos({
  aoVisualizar: visualizarEmprestimo,
  aoDevolver: registrarDevolucao,
  aoExcluir: abrirModalExclusao,
  aoExplicarRestricaoExclusao: (motivo) => {
    toast.info(
      motivo || "Este empréstimo precisa ser preservado para auditoria.",
      { title: "Exclusão indisponível" },
    );
  },
});

const seletorOrigem = criarSeletorOrigemEmprestimo();

function preencherDatasPadrao() {
  const hoje = new Date();
  const devolucao = new Date(hoje);

  devolucao.setDate(devolucao.getDate() + 14);

  campoDataEmprestimo.value = formatarDataParaInput(hoje);
  campoDataEmprestimo.min = formatarDataParaInput(hoje);

  campoDataDevolucao.value = formatarDataParaInput(devolucao);
  campoDataDevolucao.min = formatarDataParaInput(hoje);
}

async function carregarOpcoes() {
  // O formulário aceita somente obras disponíveis e usuários ativos definidos
  // pelo backend, que continua sendo a fonte de verdade dessas regras.
  const dados = await obterOpcoesEmprestimo();

  if (!campoObra || !campoUsuario) {
    throw new Error(
      "Os campos do formulário de empréstimo não foram encontrados no HTML.",
    );
  }

  campoObra.innerHTML =
    '<option value="">Selecione uma obra disponível</option>';

  (dados.obras || []).forEach((obra) => {
    const option = document.createElement("option");

    option.value = obra.id;
    option.dataset.primary = obra.titulo || "Obra sem título";
    option.dataset.secondary = [
      obra.autor || "Autor não informado",
      obra.isbn ? `ISBN ${obra.isbn}` : null,
    ].filter(Boolean).join(" · ");
    option.dataset.search = [obra.titulo, obra.autor, obra.isbn]
      .filter(Boolean)
      .join(" ");
    option.textContent = `${option.dataset.primary} — ${option.dataset.secondary}`;

    campoObra.appendChild(option);
  });

  campoUsuario.innerHTML =
    '<option value="">Selecione um usuário cadastrado</option>';

  if (filtroUsuario) {
    filtroUsuario.innerHTML =
      '<option value="TODOS">Todos os usuários</option>';
  }

  (dados.usuarios || []).forEach((usuario) => {
    const modalOption = document.createElement("option");

    modalOption.value = usuario.id;
    modalOption.dataset.primary = usuario.nome || "Usuário sem nome";
    modalOption.dataset.secondary = usuario.email || "E-mail não informado";
    modalOption.dataset.search = [usuario.nome, usuario.email]
      .filter(Boolean)
      .join(" ");
    modalOption.textContent =
      `${modalOption.dataset.primary} — ${modalOption.dataset.secondary}`;

    campoUsuario.appendChild(modalOption);

    const filtroOption = document.createElement("option");

    filtroOption.value = usuario.id;
    filtroOption.textContent = usuario.nome;

    filtroUsuario?.appendChild(filtroOption);
  });

  seletorObra.atualizar();
  seletorUsuario.atualizar();
}

async function carregarEmprestimos() {
  // Substitui o estado local por um retrato completo antes de recalcular a tela.
  emprestimos = await listarEmprestimos();
  painelEmprestimos.atualizar(emprestimos);
}

async function carregarReservasAprovadas() {
  const reservas = await listarReservasAprovadas();
  seletorOrigem.atualizarReservas(reservas);
}

async function abrirModalEmprestimo() {
  // Atualiza opções no momento da abertura para não oferecer dados obsoletos.
  try {
    await Promise.all([carregarOpcoes(), carregarReservasAprovadas()]);

    preencherDatasPadrao();

    campoObservacoes.value = "";
    seletorObra.limpar();
    seletorUsuario.limpar();
    seletorOrigem.reiniciar();

    modalEmprestimo.classList.add("active");

    modalEmprestimo.setAttribute("aria-hidden", "false");

    document.body.classList.add("modal-open");

    setTimeout(() => {
      seletorObra.focar();
    }, 100);
  } catch (erro) {
    toast.error(
      `Não foi possível carregar obras e usuários: ${erro.message}`,
      {
        title: "Erro ao carregar dados",
      },
    );
  }
}

function fecharModalEmprestimo() {
  modalEmprestimo.classList.remove("active");

  modalEmprestimo.setAttribute("aria-hidden", "true");

  document.body.classList.remove("modal-open");
}

function abrirModalExclusao(id) {
  const emprestimo = emprestimos.find((item) => String(item.id) === String(id));

  if (!emprestimo) {
    toast.warning("Não foi possível localizar o empréstimo.", {
      title: "Empréstimo não encontrado",
    });

    return;
  }

  emprestimoPendenteExclusao = emprestimo;

  const titulo = emprestimo.obra?.titulo || "Obra não informada";

  const usuario = emprestimo.usuario?.nome || "Usuário não informado";

  if (textoConfirmacaoExclusao) {
    textoConfirmacaoExclusao.textContent =
      `Tem certeza de que deseja excluir ` +
      `o empréstimo da obra "${titulo}" ` +
      `realizado para ${usuario}?`;
  }

  modalExcluirEmprestimo?.classList.add("active");

  modalExcluirEmprestimo?.setAttribute("aria-hidden", "false");

  document.body.classList.add("modal-open");

  setTimeout(() => {
    botaoCancelarExclusao?.focus();
  }, 100);
}

function fecharModalExclusao() {
  modalExcluirEmprestimo?.classList.remove("active");

  modalExcluirEmprestimo?.setAttribute("aria-hidden", "true");

  document.body.classList.remove("modal-open");

  emprestimoPendenteExclusao = null;
}

async function excluirEmprestimo() {
  // A confirmação mantém o ID fora do DOM e só fecha após resposta bem-sucedida.
  if (!emprestimoPendenteExclusao) {
    return;
  }

  const id = emprestimoPendenteExclusao.id;

  const conteudoOriginal = botaoConfirmarExclusao?.innerHTML;

  try {
    if (botaoConfirmarExclusao) {
      botaoConfirmarExclusao.disabled = true;

      botaoConfirmarExclusao.innerHTML = `
        <i
          class="fa-solid fa-spinner fa-spin"
        ></i>
        Excluindo...
      `;
    }

    await excluirEmprestimoNaApi(id);

    fecharModalExclusao();

    /*
     * Recarrega:
     * 1. empréstimos;
     * 2. indicadores;
     * 3. tabela;
     * 4. lista de obras disponíveis;
     * 5. usuários dos filtros.
     */
    await Promise.all([
      carregarEmprestimos(),
      carregarOpcoes(),
      carregarReservasAprovadas(),
    ]);

    toast.success("Empréstimo excluído com sucesso.", {
      title: "Exclusão concluída",
    });
  } catch (erro) {
    toast.error(
      `Não foi possível excluir o empréstimo: ${erro.message}`,
      {
        title: "Erro ao excluir empréstimo",
      },
    );
  } finally {
    if (botaoConfirmarExclusao) {
      botaoConfirmarExclusao.disabled = false;

      botaoConfirmarExclusao.innerHTML =
        conteudoOriginal ||
        `
          <i
            class="fa-regular fa-trash-can"
          ></i>
          Excluir empréstimo
        `;
    }
  }
}

async function registrarEmprestimo(event) {
  // O servidor repete as validações e aplica o lock da obra; a checagem local
  // existe apenas para oferecer retorno imediato.
  event.preventDefault();

  const dadosOperacionais = {
    dataEmprestimo: campoDataEmprestimo.value,
    dataDevolucaoPrevista: campoDataDevolucao.value,
    observacoes: campoObservacoes.value.trim() || null,
  };

  try {
    const usaReserva = seletorOrigem.obterModo() === "reserva";
    if (usaReserva) {
      const reserva = seletorOrigem.obterReservaSelecionada();
      if (!reserva) {
        toast.warning("Selecione uma reserva aprovada para continuar.", {
          title: "Reserva necessária",
        });
        return;
      }
      await atenderReserva(reserva.id, dadosOperacionais);
    } else {
      const obraId = seletorObra.obterValor();
      const usuarioId = seletorUsuario.obterValor();
      if (!obraId || !usuarioId) {
        toast.warning("Selecione uma obra e um usuário para continuar.", {
          title: "Dados obrigatórios",
        });
        (!obraId ? seletorObra : seletorUsuario).focar();
        return;
      }
      await criarEmprestimo({
        obraId: Number(obraId),
        usuarioId: Number(usuarioId),
        ...dadosOperacionais,
      });
    }

    fecharModalEmprestimo();

    formularioEmprestimo.reset();
    seletorObra.limpar();
    seletorUsuario.limpar();

    await Promise.all([
      carregarEmprestimos(),
      carregarOpcoes(),
      carregarReservasAprovadas(),
    ]);

    toast.success(
      usaReserva
        ? "A retirada foi registrada e a reserva foi atendida."
        : "Empréstimo registrado com sucesso.",
      {
        title: usaReserva ? "Reserva atendida" : "Empréstimo cadastrado",
      },
    );
  } catch (erro) {
    toast.error(
      `Não foi possível registrar o empréstimo: ${erro.message}`,
      {
        title: "Erro ao registrar empréstimo",
      },
    );
  }
}

async function registrarDevolucao(id) {
  // A lista é recarregada porque a devolução também altera status e resumos.
  if (!confirm("Confirmar a devolução desta obra?")) {
    return;
  }

  try {
    await devolverEmprestimo(id);

    await Promise.all([
      carregarEmprestimos(),
      carregarOpcoes(),
      carregarReservasAprovadas(),
    ]);

    toast.success(
      "A devolução foi registrada e a obra está disponível novamente.",
      {
        title: "Devolução concluída",
      },
    );
  } catch (erro) {
    toast.error(
      `Não foi possível registrar a devolução: ${erro.message}`,
      {
        title: "Erro ao registrar devolução",
      },
    );
  }
}

function visualizarEmprestimo(id) {
  const e = emprestimos.find((item) => String(item.id) === String(id));

  if (!e) {
    return;
  }

  const detalhes = [
    `Obra: ${e.obra?.titulo || "—"}`,

    `Usuário: ${e.usuario?.nome || "—"}`,

    `Empréstimo: ${formatarDataBR(e.dataEmprestimo)}`,

    `Previsão: ${formatarDataBR(e.dataDevolucaoPrevista)}`,

    `Status: ${rotuloStatus(e.status)}`,

    e.dataDevolucaoReal
      ? `Devolvido em: ${formatarDataBR(e.dataDevolucaoReal)}`
      : null,

    e.observacoes ? `Observações: ${e.observacoes}` : null,
  ]
    .filter(Boolean)
    .join("\n");

  /*
   * Mantido temporariamente.
   * Como há várias informações,
   * este conteúdo é mais adequado
   * para um modal do que para toast.
   */
  alert(detalhes);
}

/* =====================================================
   EVENTOS
===================================================== */

botaoAbrirModal?.addEventListener("click", abrirModalEmprestimo);

botaoFecharModal?.addEventListener("click", fecharModalEmprestimo);

botaoCancelar?.addEventListener("click", fecharModalEmprestimo);

formularioEmprestimo?.addEventListener("submit", registrarEmprestimo);

botaoCancelarExclusao?.addEventListener("click", fecharModalExclusao);

botaoConfirmarExclusao?.addEventListener("click", excluirEmprestimo);

modalEmprestimo?.addEventListener("click", (event) => {
  if (event.target === modalEmprestimo) {
    fecharModalEmprestimo();
  }
});

modalExcluirEmprestimo?.addEventListener("click", (event) => {
  if (event.target === modalExcluirEmprestimo) {
    fecharModalExclusao();
  }
});

document.addEventListener("keydown", (event) => {
  if (event.key !== "Escape") {
    return;
  }

  if (modalExcluirEmprestimo?.classList.contains("active")) {
    fecharModalExclusao();
    return;
  }

  if (modalEmprestimo?.classList.contains("active")) {
    fecharModalEmprestimo();
  }
});

campoDataEmprestimo?.addEventListener("change", () => {
  if (!campoDataEmprestimo.value) {
    return;
  }

  campoDataDevolucao.min = campoDataEmprestimo.value;

  if (
    campoDataDevolucao.value &&
    campoDataDevolucao.value < campoDataEmprestimo.value
  ) {
    campoDataDevolucao.value = campoDataEmprestimo.value;
  }
});

/* =====================================================
   INICIALIZAÇÃO
===================================================== */

// Inicialização: define datas, carrega filtros/opções e só então mostra a lista.
document.addEventListener("DOMContentLoaded", async () => {
  try {
    atualizarStatusCarregamento("Carregando empréstimos e opções...");
    await Promise.all([
      carregarEmprestimos(),
      carregarOpcoes(),
      carregarReservasAprovadas(),
    ]);
  } catch {
    toast.error("Não foi possível carregar os dados dos empréstimos.", {
      title: "Erro ao carregar página",
      duration: 6000,
    });
    painelEmprestimos.renderizarErro();
  } finally {
    liberarCarregamentoEmprestimos();
  }
});
