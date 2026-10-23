import { notificar } from "../compartilhado/componentes/toast.js";
import {
  atualizarObra,
  buscarObra,
  excluirObra as excluirObraNaApi,
} from "./api/api-obras.js";
import {
  listarEdicoesCatalogo,
  pesquisarObrasBibliograficas,
} from "./api/api-catalogo.js";
import {
  detalharEdicaoOpenLibrary,
  detalharObraOpenLibrary,
  listarEdicoesOpenLibrary,
  pesquisarOpenLibrary,
} from "./api/api-catalogo-externo.js";
import { iniciarPainelObras } from "./componentes/painel-obras.js";
import { criarFormularioObra } from "./componentes/formulario-obra.js";
import { criarModalExclusaoObra } from "./componentes/modal-exclusao-obra.js";
import { criarSeletorCatalogo } from "./componentes/seletor-catalogo.js";
import { criarImportadorOpenLibrary } from "./componentes/importador-open-library.js";

let obraParaExcluir = null;
let seletorCatalogo;
let importadorOpenLibrary;

const feedback = document.getElementById("feedbackRepositorio");
if (feedback?.dataset.sucesso) {
  notificar("success", feedback.dataset.sucesso, { title: "Acervo atualizado" });
} else if (feedback?.dataset.erro) {
  notificar("error", feedback.dataset.erro, {
    title: "Não foi possível cadastrar",
    duration: 6000,
  });
}

const formularioObra = criarFormularioObra({
  aoEditar: salvarEdicao,
  aoSolicitarExclusao: abrirConfirmacaoExclusao,
  aoAbrirCadastro: () => {
    seletorCatalogo?.resetar();
    importadorOpenLibrary?.resetar();
  },
  aoFechar: () => {
    seletorCatalogo?.resetar();
    importadorOpenLibrary?.fechar({ restaurarFoco: false });
    importadorOpenLibrary?.resetar();
  },
});
importadorOpenLibrary = criarImportadorOpenLibrary({
  pesquisar: pesquisarOpenLibrary,
  detalharObra: detalharObraOpenLibrary,
  listarEdicoes: listarEdicoesOpenLibrary,
  detalharEdicao: detalharEdicaoOpenLibrary,
  aoSelecionar: formularioObra.preencherImportacaoExterna,
});
seletorCatalogo = criarSeletorCatalogo({
  pesquisarObras: pesquisarObrasBibliograficas,
  listarEdicoes: listarEdicoesCatalogo,
  aoSelecionarObra: formularioObra.preencherObraCatalogo,
  aoSelecionarEdicao: formularioObra.preencherEdicaoCatalogo,
  aoLimparEdicao: formularioObra.limparEdicaoCatalogo,
  aoLimpar: formularioObra.limparSelecaoCatalogo,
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
  } else if (importadorOpenLibrary.estaAberto()) {
    importadorOpenLibrary.fechar();
  } else if (formularioObra.zoomEstaAberto()) {
    formularioObra.fecharZoom();
  } else if (formularioObra.estaAberto()) {
    formularioObra.fechar();
  }
});

iniciarPainelObras();
