/*
 * Gestão administrativa de empréstimos.
 * A lista recebida da API alimenta resumo, filtros e tabela; os modais cuidam
 * do registro, da devolução e da exclusão sem duplicar o estado do servidor.
 */
const API_EMPRESTIMOS = "/api/emprestimos";

let emprestimos = [];
let statusAbaAtual = "TODOS";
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

const tabelaBody = document.getElementById("tabelaEmprestimosBody");
const contadorEmprestimos = document.getElementById("contadorEmprestimos");
const buscaEmprestimos = document.getElementById("buscaEmprestimos");
const filtroStatus = document.getElementById("filtroStatus");
const filtroDataInicial = document.getElementById("filtroDataInicial");
const filtroDataFinal = document.getElementById("filtroDataFinal");
const filtroUsuario = document.getElementById("filtroUsuario");
const abasStatus = document.getElementById("abasStatus");

const resumoEmprestados = document.getElementById("resumoEmprestados");
const resumoAVencer = document.getElementById("resumoAVencer");
const resumoAtrasados = document.getElementById("resumoAtrasados");
const resumoDevolvidosMes = document.getElementById("resumoDevolvidosMes");

// Funções de apresentação e normalização usadas pelos filtros e pela tabela.
function formatarDataParaInput(data) {
  const ano = data.getFullYear();
  const mes = String(data.getMonth() + 1).padStart(2, "0");
  const dia = String(data.getDate()).padStart(2, "0");
  return `${ano}-${mes}-${dia}`;
}

function formatarDataBR(valor) {
  if (!valor) return "—";

  const [ano, mes, dia] = valor.split("-");
  return `${dia}/${mes}/${ano}`;
}

function escaparHtml(valor) {
  return String(valor ?? "")
    .replaceAll("&", "&amp;")
    .replaceAll("<", "&lt;")
    .replaceAll(">", "&gt;")
    .replaceAll('"', "&quot;")
    .replaceAll("'", "&#039;");
}

function iniciais(nome) {
  return (
    String(nome ?? "?")
      .trim()
      .split(/\s+/)
      .slice(0, 2)
      .map((parte) => parte.charAt(0).toUpperCase())
      .join("") || "?"
  );
}

function normalizarBusca(valor) {
  return String(valor ?? "")
    .normalize("NFD")
    .replace(/[\u0300-\u036f]/g, "")
    .toLowerCase()
    .trim();
}

function obterUrlCapa(nomeArquivoCapa) {
  const nome = String(nomeArquivoCapa ?? "").trim();

  return nome ? `/uploads/${encodeURIComponent(nome)}` : "/img/vazio.gif";
}

function preencherDatasPadrao() {
  const hoje = new Date();
  const devolucao = new Date(hoje);

  devolucao.setDate(devolucao.getDate() + 14);

  campoDataEmprestimo.value = formatarDataParaInput(hoje);
  campoDataEmprestimo.min = formatarDataParaInput(hoje);

  campoDataDevolucao.value = formatarDataParaInput(devolucao);
  campoDataDevolucao.min = formatarDataParaInput(hoje);
}

async function lerResposta(response) {
  const tipo = response.headers.get("content-type") || "";

  const body = tipo.includes("application/json")
    ? await response.json()
    : await response.text();

  if (!response.ok) {
    const mensagem =
      typeof body === "object" && body?.mensagem
        ? body.mensagem
        : `Erro HTTP ${response.status}.`;

    throw new Error(mensagem);
  }

  return body;
}

async function carregarOpcoes() {
  // O formulário aceita somente obras disponíveis e usuários ativos definidos
  // pelo backend, que continua sendo a fonte de verdade dessas regras.
  const response = await fetch(`${API_EMPRESTIMOS}/opcoes`, {
    headers: {
      Accept: "application/json",
    },
  });

  const dados = await lerResposta(response);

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

    option.textContent =
      `${obra.titulo} — ${obra.autor}` +
      `${obra.isbn ? ` — ISBN ${obra.isbn}` : ""}`;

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
    modalOption.textContent = `${usuario.nome} — ${usuario.email}`;

    campoUsuario.appendChild(modalOption);

    const filtroOption = document.createElement("option");

    filtroOption.value = usuario.id;
    filtroOption.textContent = usuario.nome;

    filtroUsuario?.appendChild(filtroOption);
  });
}

async function carregarEmprestimos() {
  // Substitui o estado local por um retrato completo antes de recalcular a tela.
  const response = await fetch(API_EMPRESTIMOS, {
    headers: {
      Accept: "application/json",
    },
  });

  emprestimos = await lerResposta(response);

  atualizarResumo();
  renderizarEmprestimos();
}

/*
 * Expõe somente a rotina de recarga para módulos complementares
 * da própria tela, como emprestimos-reservas.js.
 */
window.carregarEmprestimos = carregarEmprestimos;

function atualizarResumo() {
  const emprestados = emprestimos.filter((e) => e.status === "EMPRESTADO");

  const atrasados = emprestimos.filter((e) => e.status === "ATRASADO");

  const devolvidos = emprestimos.filter((e) => e.status === "DEVOLVIDO");

  const aVencer = emprestimos.filter(
    (e) =>
      e.status === "EMPRESTADO" && e.diasRestantes >= 0 && e.diasRestantes <= 3,
  );

  if (resumoEmprestados) {
    resumoEmprestados.textContent = emprestados.length;
  }

  if (resumoAVencer) {
    resumoAVencer.textContent = aVencer.length;
  }

  if (resumoAtrasados) {
    resumoAtrasados.textContent = atrasados.length;
  }

  if (resumoDevolvidosMes) {
    resumoDevolvidosMes.textContent = devolvidos.length;
  }
}

function correspondeStatus(emprestimo, status) {
  if (!status || status === "TODOS") {
    return true;
  }

  if (status === "A_VENCER") {
    if (emprestimo.status === "DEVOLVIDO" || emprestimo.status === "ATRASADO") {
      return false;
    }

    const hoje = new Date();
    hoje.setHours(0, 0, 0, 0);

    const limite = new Date(hoje);
    limite.setDate(limite.getDate() + 7);

    const prevista = new Date(`${emprestimo.dataDevolucaoPrevista}T00:00:00`);

    return prevista >= hoje && prevista <= limite;
  }

  return emprestimo.status === status;
}

function estaDentroDoPeriodo(dataEmprestimo, dataDevolucao, inicio, fim) {
  if (!dataEmprestimo || !dataDevolucao) {
    return false;
  }

  if (inicio && dataEmprestimo < inicio) {
    return false;
  }

  if (fim && dataDevolucao > fim) {
    return false;
  }

  return true;
}

function obterEmprestimosFiltrados() {
  // Todos os filtros são combinados sobre a lista original; renderizações
  // sucessivas não filtram um resultado já reduzido.
  const termo = normalizarBusca(buscaEmprestimos?.value);

  const statusSelect = filtroStatus?.value || "TODOS";

  const usuario = filtroUsuario?.value || "TODOS";

  const dataInicial = filtroDataInicial?.value || "";

  const dataFinal = filtroDataFinal?.value || "";

  return emprestimos.filter((e) => {
    const titulo = normalizarBusca(e.obra?.titulo);

    if (termo && !titulo.includes(termo)) {
      return false;
    }

    if (!correspondeStatus(e, statusSelect)) {
      return false;
    }

    if (!correspondeStatus(e, statusAbaAtual)) {
      return false;
    }

    if (usuario !== "TODOS" && String(e.usuario?.id) !== usuario) {
      return false;
    }

    if (
      !estaDentroDoPeriodo(
        e.dataEmprestimo,
        e.dataDevolucaoPrevista,
        dataInicial,
        dataFinal,
      )
    ) {
      return false;
    }

    return true;
  });
}

function sincronizarFiltrosDeData() {
  const inicio = filtroDataInicial?.value || "";

  const fim = filtroDataFinal?.value || "";

  if (filtroDataFinal) {
    if (inicio) {
      filtroDataFinal.min = inicio;
    } else {
      filtroDataFinal.removeAttribute("min");
    }
  }

  if (filtroDataInicial) {
    if (fim) {
      filtroDataInicial.max = fim;
    } else {
      filtroDataInicial.removeAttribute("max");
    }
  }
}

function classeStatus(status) {
  if (status === "ATRASADO") {
    return "overdue";
  }

  if (status === "DEVOLVIDO") {
    return "returned";
  }

  return "borrowed";
}

function rotuloStatus(status) {
  if (status === "ATRASADO") {
    return "Atrasado";
  }

  if (status === "DEVOLVIDO") {
    return "Devolvido";
  }

  return "Emprestado";
}

function renderizarEmprestimos() {
  // Reconstrói somente o corpo da tabela e preserva controles/modais externos.
  const lista = obterEmprestimosFiltrados();

  if (!lista.length) {
    if (tabelaBody) {
      tabelaBody.innerHTML = `
        <tr class="loans-empty-row">
          <td
            colspan="7"
            class="loans-empty-cell"
          >
            <div class="loans-empty-state">
              <i class="fa-regular fa-folder-open" aria-hidden="true"></i>
              <span>Nenhum empréstimo encontrado.</span>
            </div>
          </td>
        </tr>
      `;
    }
  } else {
    tabelaBody.innerHTML = lista
      .map((e) => {
        const podeDevolver = e.status !== "DEVOLVIDO";

        return `
          <tr>

            <td data-label="Obra">

              <div class="book-cell">

                <img
                  class="mini-cover"
                  src="${escaparHtml(obterUrlCapa(e.obra?.capa))}"
                  alt="Capa de ${escaparHtml(e.obra?.titulo || "obra")}"
                  loading="lazy"
                  onerror="
                    this.onerror=null;
                    this.src='/img/vazio.gif';
                  "
                />

                <div>

                  <strong>
                    ${escaparHtml(e.obra?.titulo || "Obra não informada")}
                  </strong>

                  <span>
                    ${escaparHtml(e.obra?.autor || "Autor não informado")}
                  </span>

                </div>

              </div>

            </td>

            <td data-label="Usuário">

              <div class="user-cell">

                <span class="user-initials">
                  ${escaparHtml(iniciais(e.usuario?.nome))}
                </span>

                <div>

                  <strong>
                    ${escaparHtml(e.usuario?.nome || "Usuário não informado")}
                  </strong>

                  <small>
                    ID: ${escaparHtml(e.usuario?.id)}
                  </small>

                </div>

              </div>

            </td>

            <td data-label="Data do empréstimo">

              <strong>
                ${formatarDataBR(e.dataEmprestimo)}
              </strong>

            </td>

            <td data-label="Data de devolução">

              <strong>
                ${formatarDataBR(e.dataDevolucaoPrevista)}
              </strong>

            </td>

            <td data-label="Prazo">
              ${escaparHtml(e.prazo)}
            </td>

            <td data-label="Status">

              <span
                class="status-badge ${classeStatus(e.status)}"
              >
                ${rotuloStatus(e.status)}
              </span>

            </td>

            <td data-label="Ações">

              <div class="actions">

                <button
                  type="button"
                  title="Visualizar"
                  data-acao="visualizar"
                  data-id="${e.id}"
                >
                  <i
                    class="fa-regular fa-eye"
                  ></i>
                </button>

                ${
                  podeDevolver
                    ? `
                      <button
                        type="button"
                        title="Registrar devolução"
                        data-acao="devolver"
                        data-id="${e.id}"
                      >
                        <i
                          class="fa-solid fa-arrow-rotate-left"
                        ></i>
                      </button>
                    `
                    : ""
                }

                <button
                  type="button"
                  class="delete-action"
                  title="Excluir empréstimo"
                  aria-label="Excluir empréstimo"
                  data-acao="excluir"
                  data-id="${e.id}"
                >
                  <i
                    class="fa-regular fa-trash-can"
                  ></i>
                </button>

              </div>

            </td>

          </tr>
        `;
      })
      .join("");
  }

  if (contadorEmprestimos) {
    contadorEmprestimos.innerHTML =
      `Exibindo <strong>${lista.length}</strong>` +
      ` de <strong>${emprestimos.length}</strong>` +
      ` empréstimos`;
  }
}

async function abrirModalEmprestimo() {
  // Atualiza opções no momento da abertura para não oferecer dados obsoletos.
  try {
    await carregarOpcoes();

    preencherDatasPadrao();

    campoObservacoes.value = "";

    modalEmprestimo.classList.add("active");

    modalEmprestimo.setAttribute("aria-hidden", "false");

    document.body.classList.add("modal-open");

    setTimeout(() => {
      campoObra?.focus();
    }, 100);
  } catch (erro) {
    window.toast.error(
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
    window.toast.warning("Não foi possível localizar o empréstimo.", {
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

    const response = await csrfFetch(`${API_EMPRESTIMOS}/${id}`, {
      method: "DELETE",

      headers: {
        Accept: "application/json",
      },
    });

    /*
     * DELETE retorna 204 quando funciona.
     */
    if (!response.ok) {
      await lerResposta(response);
    }

    fecharModalExclusao();

    /*
     * Recarrega:
     * 1. empréstimos;
     * 2. indicadores;
     * 3. tabela;
     * 4. lista de obras disponíveis;
     * 5. usuários dos filtros.
     */
    await Promise.all([carregarEmprestimos(), carregarOpcoes()]);

    window.toast.success("Empréstimo excluído com sucesso.", {
      title: "Exclusão concluída",
    });
  } catch (erro) {
    window.toast.error(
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

  const payload = {
    obraId: Number(campoObra.value),

    usuarioId: Number(campoUsuario.value),

    dataEmprestimo: campoDataEmprestimo.value,

    dataDevolucaoPrevista: campoDataDevolucao.value,

    observacoes: campoObservacoes.value.trim() || null,
  };

  try {
    const response = await csrfFetch(API_EMPRESTIMOS, {
      method: "POST",

      headers: {
        "Content-Type": "application/json",

        Accept: "application/json",
      },

      body: JSON.stringify(payload),
    });

    await lerResposta(response);

    fecharModalEmprestimo();

    formularioEmprestimo.reset();

    await carregarEmprestimos();

    window.toast.success("Empréstimo registrado com sucesso.", {
      title: "Empréstimo cadastrado",
    });
  } catch (erro) {
    window.toast.error(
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
    const response = await csrfFetch(`${API_EMPRESTIMOS}/${id}/devolver`, {
      method: "PATCH",

      headers: {
        Accept: "application/json",
      },
    });

    await lerResposta(response);

    await Promise.all([carregarEmprestimos(), carregarOpcoes()]);

    window.toast.success(
      "A devolução foi registrada e a obra está disponível novamente.",
      {
        title: "Devolução concluída",
      },
    );
  } catch (erro) {
    window.toast.error(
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

filtroDataInicial?.addEventListener("change", () => {
  sincronizarFiltrosDeData();
});

filtroDataFinal?.addEventListener("change", () => {
  sincronizarFiltrosDeData();
});

[
  buscaEmprestimos,
  filtroStatus,
  filtroDataInicial,
  filtroDataFinal,
  filtroUsuario,
]
  .filter(Boolean)
  .forEach((elemento) => {
    elemento.addEventListener(
      elemento.tagName === "INPUT" && elemento.type === "search"
        ? "input"
        : "change",

      renderizarEmprestimos,
    );
  });

abasStatus?.addEventListener("click", (event) => {
  const botao = event.target.closest("button[data-status]");

  if (!botao) {
    return;
  }

  statusAbaAtual = botao.dataset.status || "TODOS";

  abasStatus.querySelectorAll("button").forEach((item) => {
    item.classList.toggle("active", item === botao);
  });

  renderizarEmprestimos();
});

tabelaBody?.addEventListener("click", (event) => {
  const botao = event.target.closest("button[data-acao]");

  if (!botao) {
    return;
  }

  if (botao.dataset.acao === "devolver") {
    registrarDevolucao(botao.dataset.id);
  }

  if (botao.dataset.acao === "visualizar") {
    visualizarEmprestimo(botao.dataset.id);
  }

  if (botao.dataset.acao === "excluir") {
    abrirModalExclusao(botao.dataset.id);
  }
});

/* =====================================================
   INICIALIZAÇÃO
===================================================== */

// Inicialização: define datas, carrega filtros/opções e só então mostra a lista.
document.addEventListener("DOMContentLoaded", async () => {
  try {
    await Promise.all([carregarEmprestimos(), carregarOpcoes()]);
  } catch (erro) {
    console.error(erro);

    window.toast?.error("Não foi possível carregar os dados dos empréstimos.", {
      title: "Erro ao carregar página",
      duration: 6000,
    });

    if (tabelaBody) {
      tabelaBody.innerHTML = `
          <tr>
            <td
              colspan="7"
              style="
                text-align:center;
                padding:32px;
              "
            >
              Não foi possível carregar os empréstimos.
              Verifique se a aplicação e o PostgreSQL
              estão ativos.
            </td>
          </tr>
        `;
    }
  }
});
