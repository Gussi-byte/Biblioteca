import {
  escaparHtml,
  obterIniciais,
} from "../../compartilhado/utilitarios/textos.js";
import { formatarData } from "../../compartilhado/utilitarios/datas.js";
import { obterUrlCapa } from "../../compartilhado/utilitarios/recursos.js";
import {
  classeStatus,
  filtrarEmprestimos,
  rotuloStatus,
  resumirEmprestimos,
} from "../regras/regras-emprestimos.js";

function criarPainelEmprestimos({
  aoVisualizar,
  aoDevolver,
  aoExcluir,
  aoExplicarRestricaoExclusao,
}) {
  const corpoTabela = document.getElementById("tabelaEmprestimosBody");
  const contador = document.getElementById("contadorEmprestimos");
  const busca = document.getElementById("buscaEmprestimos");
  const filtroStatus = document.getElementById("filtroStatus");
  const filtroDataInicial = document.getElementById("filtroDataInicial");
  const filtroDataFinal = document.getElementById("filtroDataFinal");
  const filtroUsuario = document.getElementById("filtroUsuario");
  const abasStatus = document.getElementById("abasStatus");
  const indicadores = {
    emprestados: document.getElementById("resumoEmprestados"),
    aVencer: document.getElementById("resumoAVencer"),
    atrasados: document.getElementById("resumoAtrasados"),
    devolvidosNoMes: document.getElementById("resumoDevolvidosMes"),
  };
  let emprestimos = [];
  let statusAba = "EMPRESTADO";

  const obterFiltrados = () =>
    filtrarEmprestimos(emprestimos, {
      termo: busca?.value,
      status: filtroStatus?.value,
      statusAba,
      usuario: filtroUsuario?.value,
      dataInicial: filtroDataInicial?.value,
      dataFinal: filtroDataFinal?.value,
    });

  const sincronizarDatas = () => {
    const inicio = filtroDataInicial?.value || "";
    const fim = filtroDataFinal?.value || "";
    if (filtroDataFinal) {
      inicio
        ? filtroDataFinal.setAttribute("min", inicio)
        : filtroDataFinal.removeAttribute("min");
    }
    if (filtroDataInicial) {
      fim
        ? filtroDataInicial.setAttribute("max", fim)
        : filtroDataInicial.removeAttribute("max");
    }
  };

  const renderizarContador = (quantidade) => {
    if (!contador) return;
    const visiveis = document.createElement("strong");
    const total = document.createElement("strong");
    visiveis.textContent = String(quantidade);
    total.textContent = String(
      filtrarEmprestimos(emprestimos, { statusAba }).length,
    );
    contador.replaceChildren(
      "Exibindo ",
      visiveis,
      " de ",
      total,
      " empréstimos",
    );
  };

  const renderizarResumo = () => {
    const resumo = resumirEmprestimos(emprestimos);
    Object.entries(indicadores).forEach(([chave, elemento]) => {
      if (elemento) elemento.textContent = resumo[chave];
    });
  };

  const renderizarEstadoVazio = () => {
    if (!corpoTabela) return;
    corpoTabela.innerHTML = `
      <tr class="loans-empty-row">
        <td colspan="7" class="loans-empty-cell">
          <div class="loans-empty-state">
            <i class="fa-regular fa-folder-open" aria-hidden="true"></i>
            <span>Nenhum empréstimo encontrado.</span>
          </div>
        </td>
      </tr>
    `;
  };

  const criarLinha = (emprestimo) => {
    const podeDevolver = emprestimo.status !== "DEVOLVIDO";
    const podeExcluir = emprestimo.podeExcluir !== false;
    const id = escaparHtml(emprestimo.id);
    const titulo = escaparHtml(
      emprestimo.obra?.titulo || "Obra não informada",
    );
    const autor = escaparHtml(
      emprestimo.obra?.autor || "Autor não informado",
    );
    const usuario = escaparHtml(
      emprestimo.usuario?.nome || "Usuário não informado",
    );

    return `
      <tr>
        <td data-label="Obra">
          <div class="book-cell">
            <img class="mini-cover"
              src="${escaparHtml(obterUrlCapa(emprestimo.obra?.capa))}"
              alt="Capa de ${titulo}" loading="lazy" />
            <div><strong>${titulo}</strong><span>${autor}</span></div>
          </div>
        </td>
        <td data-label="Usuário">
          <div class="user-cell">
            <span class="user-initials">${escaparHtml(obterIniciais(emprestimo.usuario?.nome))}</span>
            <div><strong>${usuario}</strong><small>ID: ${escaparHtml(emprestimo.usuario?.id)}</small></div>
          </div>
        </td>
        <td data-label="Data do empréstimo"><strong>${formatarData(emprestimo.dataEmprestimo)}</strong></td>
        <td data-label="Data de devolução"><strong>${formatarData(emprestimo.dataDevolucaoPrevista)}</strong></td>
        <td data-label="Prazo">${escaparHtml(emprestimo.prazo)}</td>
        <td data-label="Status">
          <span class="status-badge ${classeStatus(emprestimo.status)}">${rotuloStatus(emprestimo.status)}</span>
        </td>
        <td data-label="Ações">
          <div class="actions">
            <button type="button" title="Visualizar" data-acao="visualizar" data-id="${id}">
              <i class="fa-regular fa-eye" aria-hidden="true"></i>
            </button>
            ${podeDevolver ? `
              <button type="button" title="Registrar devolução" data-acao="devolver" data-id="${id}">
                <i class="fa-solid fa-arrow-rotate-left" aria-hidden="true"></i>
              </button>` : ""}
            ${podeExcluir ? `
              <button type="button" class="delete-action" title="Excluir empréstimo"
                aria-label="Excluir empréstimo" data-acao="excluir" data-id="${id}">
                <i class="fa-regular fa-trash-can" aria-hidden="true"></i>
              </button>` : `
              <button type="button" title="Registro preservado por histórico de renovação"
                aria-label="Explicar por que este empréstimo não pode ser excluído"
                data-acao="restricao-exclusao" data-id="${id}">
                <i class="fa-solid fa-lock" aria-hidden="true"></i>
              </button>`}
          </div>
        </td>
      </tr>
    `;
  };

  const renderizar = () => {
    const filtrados = obterFiltrados();
    if (!filtrados.length) {
      renderizarEstadoVazio();
    } else if (corpoTabela) {
      corpoTabela.innerHTML = filtrados.map(criarLinha).join("");
      corpoTabela.querySelectorAll(".mini-cover").forEach((imagem) => {
        imagem.addEventListener(
          "error",
          () => {
            imagem.src = "/img/vazio.gif";
          },
          { once: true },
        );
      });
    }
    renderizarContador(filtrados.length);
  };

  const atualizar = (novosEmprestimos) => {
    emprestimos = Array.isArray(novosEmprestimos) ? novosEmprestimos : [];
    renderizarResumo();
    renderizar();
  };

  const renderizarErro = () => {
    if (!corpoTabela) return;
    corpoTabela.innerHTML = `
      <tr><td colspan="7" class="loans-empty-cell">
        Não foi possível carregar os empréstimos. Verifique a aplicação e o banco de dados.
      </td></tr>
    `;
    renderizarContador(0);
  };

  [busca, filtroStatus, filtroDataInicial, filtroDataFinal, filtroUsuario]
    .filter(Boolean)
    .forEach((elemento) => {
      elemento.addEventListener(
        elemento.type === "search" ? "input" : "change",
        renderizar,
      );
    });
  filtroDataInicial?.addEventListener("change", sincronizarDatas);
  filtroDataFinal?.addEventListener("change", sincronizarDatas);
  abasStatus?.addEventListener("click", (evento) => {
    const botao = evento.target.closest("button[data-status]");
    if (!botao) return;
    statusAba = botao.dataset.status || "EMPRESTADO";
    abasStatus.querySelectorAll("button[data-status]").forEach((item) => {
      item.classList.toggle("active", item === botao);
    });
    renderizar();
  });
  // Recalcula o mês mesmo quando a tela permanece aberta durante a virada.
  const atualizarPeriodo = () => {
    renderizarResumo();
    renderizar();
  };
  const agendarViradaDoDia = () => {
    const agora = new Date();
    const amanha = new Date(agora);
    amanha.setHours(24, 0, 0, 0);
    setTimeout(() => {
      atualizarPeriodo();
      agendarViradaDoDia();
    }, amanha.getTime() - agora.getTime());
  };
  agendarViradaDoDia();
  document.addEventListener("visibilitychange", () => {
    if (!document.hidden) atualizarPeriodo();
  });
  corpoTabela?.addEventListener("click", (evento) => {
    const botao = evento.target.closest("button[data-acao]");
    if (!botao) return;
    if (botao.dataset.acao === "visualizar") aoVisualizar(botao.dataset.id);
    if (botao.dataset.acao === "devolver") void aoDevolver(botao.dataset.id);
    if (botao.dataset.acao === "excluir") aoExcluir(botao.dataset.id);
    if (botao.dataset.acao === "restricao-exclusao") {
      const emprestimo = emprestimos.find(
        (item) => String(item.id) === String(botao.dataset.id),
      );
      aoExplicarRestricaoExclusao?.(emprestimo?.restricaoExclusao);
    }
  });

  return { atualizar, renderizarErro };
}

export { criarPainelEmprestimos };
