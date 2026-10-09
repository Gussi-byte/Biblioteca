import { notificar } from "./components/biblioteca.js";
import {
  atualizarObra,
  buscarObra,
  excluirObra as excluirObraNaApi,
} from "./funcionalidades/repositorio/api-obras.js";
import { iniciarFiltrosObras } from "./funcionalidades/repositorio/filtros-obras.js";
import { criarFormularioObra } from "./funcionalidades/repositorio/formulario-obra.js";
import { criarModalExclusaoObra } from "./funcionalidades/repositorio/modal-exclusao-obra.js";

let obraParaExcluir = null;

const formularioObra = criarFormularioObra({
  aoEditar: salvarEdicao,
  aoSolicitarExclusao: abrirConfirmacaoExclusao,
});
const modalExclusao = criarModalExclusaoObra({ aoConfirmar: excluirObra });

function recarregarAposFeedback() {
  window.setTimeout(() => window.location.reload(), 1600);
}

async function prepararEdicao(gatilho) {
  const id = gatilho?.dataset?.id;
  if (!id) {
    notificar("warning", "Não foi possível identificar a obra selecionada.", {
      title: "Obra não identificada",
    });
    return;
  }

  try {
    const obra = await buscarObra(id);
    formularioObra.abrirEdicao(obra);
  } catch {
    notificar("error", "Não foi possível carregar os dados da obra.", {
      title: "Erro ao carregar obra",
      duration: 6000,
    });
  }
}

async function salvarEdicao({ id, dados }) {
  formularioObra.definirSalvando(true);

  try {
    await atualizarObra(id, dados);
    formularioObra.fechar();
    notificar("success", "As alterações da obra foram salvas com sucesso.", {
      title: "Obra atualizada",
      duration: 1500,
    });
    recarregarAposFeedback();
  } catch (erro) {
    const mensagem = erro instanceof Error
      ? erro.message
      : "Não foi possível atualizar a obra.";
    notificar("error", mensagem, {
      title: "Erro ao atualizar obra",
      duration: 6000,
    });
    formularioObra.definirSalvando(false);
  }
}

function abrirConfirmacaoExclusao({ id, titulo, elementoRetorno }) {
  if (!id) {
    notificar("warning", "Nenhuma obra foi selecionada.", {
      title: "Selecione uma obra",
    });
    return;
  }

  obraParaExcluir = { id, titulo };
  modalExclusao.abrir({ titulo, elementoRetorno });
}

async function excluirObra() {
  if (!obraParaExcluir?.id) return;
  modalExclusao.definirProcessando(true);

  try {
    await excluirObraNaApi(obraParaExcluir.id);
    obraParaExcluir = null;
    modalExclusao.definirProcessando(false);
    modalExclusao.fechar({ restaurarFoco: false });
    formularioObra.fechar();
    notificar("success", "A obra foi excluída com sucesso.", {
      title: "Obra excluída",
      duration: 1500,
    });
    recarregarAposFeedback();
  } catch (erro) {
    modalExclusao.definirProcessando(false);
    const mensagem = erro instanceof Error
      ? erro.message
      : "Não foi possível excluir a obra.";
    notificar("error", mensagem, {
      title: "Erro ao excluir obra",
      duration: 6000,
    });
  }
}

document.getElementById("bookGrid")?.addEventListener("click", (evento) => {
  const gatilho = evento.target instanceof Element
    ? evento.target.closest('[data-action="editar-obra"]')
    : null;
  if (gatilho) void prepararEdicao(gatilho);
});

document.addEventListener("keydown", (evento) => {
  if (evento.key !== "Escape") return;

  if (modalExclusao.estaAberto()) {
    modalExclusao.fechar();
  } else if (formularioObra.zoomEstaAberto()) {
    formularioObra.fecharZoom();
  } else if (formularioObra.estaAberto()) {
    formularioObra.fechar();
  }
});

iniciarFiltrosObras();
