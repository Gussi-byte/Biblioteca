import { notificar } from "../../compartilhado/componentes/toast.js";
import {
  alterarPerfilUsuario,
  alterarStatusUsuario,
  consultarExclusaoUsuario,
  excluirUsuario,
  listarUsuarios,
} from "./api/api-gestao-usuarios.js";
import {
  atualizarIconePerfil,
} from "./componentes/apresentacao-usuario.js";
import { criarDialogoConfirmacao } from "./componentes/dialogo-confirmacao.js";
import { criarControladorHistorico } from "./componentes/historico-usuario.js";
import { criarDialogoMensagem } from "./componentes/dialogo-mensagem.js";
import { criarRenderizadorUsuario } from "./componentes/linha-usuario.js";
import {
  calcularMetricas,
  filtrarUsuarios,
  paginarUsuarios,
  rotuloPerfil,
} from "./regras/regras-gestao-usuarios.js";

const elementos = {
  lista: document.getElementById("usersList"),
  carregando: document.getElementById("usersLoading"),
  vazio: document.getElementById("usersEmpty"),
  erro: document.getElementById("usersError"),
  contador: document.getElementById("resultCount"),
  busca: document.getElementById("userSearch"),
  perfil: document.getElementById("profileFilter"),
  status: document.getElementById("statusFilter"),
  atualizar: document.getElementById("refreshUsers"),
  tentarNovamente: document.getElementById("retryUsers"),
  limparFiltros: document.getElementById("clearUserFilters"),
  total: document.getElementById("metricTotal"),
  ativos: document.getElementById("metricActive"),
  equipe: document.getElementById("metricStaff"),
  suspensos: document.getElementById("metricSuspended"),
  mensagemDialogo: document.getElementById("messageUserDialog"),
  mensagemFormulario: document.getElementById("messageUserForm"),
  mensagemFechar: document.getElementById("closeMessageUserDialog"),
  mensagemCancelar: document.getElementById("cancelMessageUser"),
  mensagemEnviar: document.getElementById("sendMessageUser"),
  mensagemTexto: document.getElementById("messageUserText"),
  mensagemContador: document.getElementById("messageUserCount"),
  mensagemNome: document.getElementById("messageUserName"),
  mensagemEmail: document.getElementById("messageUserEmail"),
  mensagemAvatar: document.getElementById("messageUserAvatar"),
  paginacaoResumo: document.getElementById("usersPaginationSummary"),
  paginaIndicador: document.getElementById("usersPageIndicator"),
  paginaAnterior: document.getElementById("previousUsersPage"),
  proximaPagina: document.getElementById("nextUsersPage"),
  confirmacaoDialogo: document.getElementById("actionConfirmDialog"),
  confirmacaoFormulario: document.getElementById("actionConfirmForm"),
  confirmacaoFechar: document.getElementById("closeActionConfirmDialog"),
  confirmacaoCancelar: document.getElementById("cancelActionConfirm"),
  confirmacaoExecutar: document.getElementById("confirmAction"),
  confirmacaoTitulo: document.getElementById("actionConfirmTitle"),
  confirmacaoMensagem: document.getElementById("actionConfirmMessage"),
};

const USUARIOS_POR_PAGINA = 10;
let usuarios = [];
let carregando = false;
let paginaAtual = 1;

const dialogoConfirmacao = criarDialogoConfirmacao({
  dialogo: elementos.confirmacaoDialogo,
  formulario: elementos.confirmacaoFormulario,
  fechar: elementos.confirmacaoFechar,
  cancelar: elementos.confirmacaoCancelar,
  executar: elementos.confirmacaoExecutar,
  titulo: elementos.confirmacaoTitulo,
  mensagem: elementos.confirmacaoMensagem,
});

const dialogoMensagem = criarDialogoMensagem({
  dialogo: elementos.mensagemDialogo,
  formulario: elementos.mensagemFormulario,
  fechar: elementos.mensagemFechar,
  cancelar: elementos.mensagemCancelar,
  enviar: elementos.mensagemEnviar,
  texto: elementos.mensagemTexto,
  contador: elementos.mensagemContador,
  nome: elementos.mensagemNome,
  email: elementos.mensagemEmail,
  avatar: elementos.mensagemAvatar,
});

const controladorHistorico = criarControladorHistorico({
  confirmar: (opcoes) => dialogoConfirmacao.abrir(opcoes),
  aoAtualizar: () => carregarUsuarios(),
});

const renderizadorUsuario = criarRenderizadorUsuario({
  aoAlterarPerfil: (usuario, seletor, icone) => alterarPerfil(usuario, seletor, icone),
  aoAlterarStatus: (usuario, botao) => alterarStatus(usuario, botao),
  aoExcluir: (usuario, botao) => excluirConta(usuario, botao),
  aoEnviarMensagem: (usuario) => dialogoMensagem.abrir(usuario),
  aoAlternarHistorico: (usuario, botao) => controladorHistorico.alternar(usuario, botao),
  criarPainelHistorico: (usuario) => controladorHistorico.criarPainel(usuario),
});

function atualizarMetricas() {
  const metricas = calcularMetricas(usuarios);
  elementos.total.textContent = metricas.total;
  elementos.ativos.textContent = metricas.ativos;
  elementos.equipe.textContent = metricas.equipe;
  elementos.suspensos.textContent = metricas.suspensos;
}

function atualizarPaginacao(total, quantidadeVisivel) {
  const totalPaginas = Math.max(1, Math.ceil(total / USUARIOS_POR_PAGINA));
  elementos.paginaIndicador.textContent = `Página ${paginaAtual} de ${totalPaginas}`;
  elementos.paginaAnterior.disabled = paginaAtual <= 1;
  elementos.proximaPagina.disabled = paginaAtual >= totalPaginas;
  const exibidos = document.createElement("strong");
  exibidos.textContent = String(quantidadeVisivel);
  const quantidade = document.createElement("strong");
  quantidade.textContent = String(total);
  elementos.paginacaoResumo.replaceChildren(
    "Exibindo ",
    exibidos,
    " de ",
    quantidade,
    total === 1 ? " usuário" : " usuários",
  );
}

function renderizar() {
  const filtrados = filtrarUsuarios(usuarios, {
    busca: elementos.busca.value,
    perfil: elementos.perfil.value,
    status: elementos.status.value,
  });
  const paginacao = paginarUsuarios(
    filtrados,
    paginaAtual,
    USUARIOS_POR_PAGINA,
  );
  paginaAtual = paginacao.pagina;
  const pagina = paginacao.itens;
  elementos.lista.replaceChildren(...pagina.map(renderizadorUsuario.criarLinha));
  elementos.contador.textContent = String(filtrados.length);
  elementos.vazio.hidden = filtrados.length !== 0 || carregando;
  atualizarPaginacao(paginacao.total, paginacao.quantidadeVisivel);
  atualizarMetricas();
}

function substituirUsuario(atualizado) {
  usuarios = usuarios.map((usuario) => usuario.id === atualizado.id ? atualizado : usuario);
  renderizar();
}

async function alterarPerfil(usuario, seletor, icone) {
  const perfilAnterior = usuario.perfil;
  const novoPerfil = seletor.value;
  if (novoPerfil === perfilAnterior) return;
  const confirmado = await dialogoConfirmacao.abrir({
    titulo: "Alterar perfil institucional",
    mensagem: `${usuario.nomeUsuario} passará a ter o perfil ${rotuloPerfil(novoPerfil)}.`,
    rotulo: "Alterar perfil",
  });
  if (!confirmado) {
    seletor.value = perfilAnterior;
    atualizarIconePerfil(icone, perfilAnterior);
    return;
  }
  seletor.disabled = true;
  try {
    substituirUsuario(await alterarPerfilUsuario(usuario.id, novoPerfil));
    notificar("success", "Perfil institucional atualizado.", { title: "Usuário atualizado" });
  } catch (erro) {
    seletor.value = perfilAnterior;
    atualizarIconePerfil(icone, perfilAnterior);
    seletor.disabled = false;
    notificar("error", erro.message, { title: "Alteração não concluída" });
  }
}

async function alterarStatus(usuario, botao) {
  const proximoEstado = !usuario.vinculoAtivo;
  const confirmado = await dialogoConfirmacao.abrir({
    titulo: `${proximoEstado ? "Reativar" : "Suspender"} acesso`,
    mensagem: proximoEstado
      ? `${usuario.nomeUsuario} voltará a poder reservar, renovar e solicitar empréstimos nesta biblioteca.`
      : `${usuario.nomeUsuario} continuará podendo entrar, consultar o perfil e ver notificações, mas não poderá reservar, renovar ou solicitar empréstimos.`,
    rotulo: proximoEstado ? "Reativar acesso" : "Suspender acesso",
    perigo: !proximoEstado,
  });
  if (!confirmado) return;
  botao.disabled = true;
  try {
    substituirUsuario(await alterarStatusUsuario(usuario.id, proximoEstado));
    notificar("success", `Acesso ${proximoEstado ? "reativado" : "suspenso"}.`, { title: "Usuário atualizado" });
  } catch (erro) {
    botao.disabled = false;
    notificar("error", erro.message, { title: "Alteração não concluída" });
  }
}

async function excluirConta(usuario, botao) {
  botao.disabled = true;
  let verificacao;
  try {
    verificacao = await consultarExclusaoUsuario(usuario.id);
  } catch (erro) {
    notificar("error", erro.message, { title: "Não foi possível validar a exclusão" });
    botao.disabled = false;
    return;
  }

  if (!verificacao.permitida) {
    notificar("warning", verificacao.motivo, {
      title: "Vínculo preservado",
      duration: 7000,
    });
    botao.disabled = false;
    return;
  }

  const confirmado = await dialogoConfirmacao.abrir({
    titulo: "Remover vínculo com esta biblioteca",
    mensagem: `O vínculo e o histórico encerrado de ${usuario.nomeUsuario} nesta biblioteca serão removidos permanentemente. A conta do portal, a foto e os vínculos com outras bibliotecas serão preservados. Esta operação não poderá ser desfeita.`,
    rotulo: "Remover vínculo",
    perigo: true,
  });
  if (!confirmado) {
    botao.disabled = false;
    return;
  }

  try {
    await excluirUsuario(usuario.id);
    usuarios = usuarios.filter((item) => item.id !== usuario.id);
    renderizar();
    notificar("success", "O vínculo foi removido. A conta do portal foi preservada.", {
      title: "Vínculo removido",
    });
  } catch (erro) {
    botao.disabled = false;
    notificar("error", erro.message, { title: "Vínculo não removido" });
  }
}

async function carregarUsuarios() {
  if (carregando) return;
  carregando = true;
  elementos.carregando.style.display = "flex";
  elementos.erro.hidden = true;
  elementos.vazio.hidden = true;
  elementos.lista.replaceChildren();
  elementos.atualizar.disabled = true;
  try {
    usuarios = await listarUsuarios();
  } catch (erro) {
    usuarios = [];
    elementos.erro.querySelector("p").textContent = erro.message;
    elementos.erro.hidden = false;
    elementos.contador.textContent = "0";
    atualizarMetricas();
  } finally {
    carregando = false;
    elementos.carregando.style.display = "none";
    elementos.atualizar.disabled = false;
  }
  if (elementos.erro.hidden) renderizar();
}

function limparFiltros() {
  elementos.busca.value = "";
  elementos.perfil.value = "";
  elementos.status.value = "";
  paginaAtual = 1;
  renderizar();
  elementos.busca.focus();
}

[elementos.busca, elementos.perfil, elementos.status].forEach((elemento) => {
  elemento.addEventListener(elemento === elementos.busca ? "input" : "change", () => {
    paginaAtual = 1;
    renderizar();
  });
});
elementos.atualizar.addEventListener("click", carregarUsuarios);
elementos.tentarNovamente.addEventListener("click", carregarUsuarios);
elementos.limparFiltros.addEventListener("click", limparFiltros);
elementos.mensagemDialogo.addEventListener("click", (evento) => {
  if (evento.target === elementos.mensagemDialogo) elementos.mensagemDialogo.close();
});
elementos.paginaAnterior.addEventListener("click", () => {
  if (paginaAtual <= 1) return;
  paginaAtual -= 1;
  renderizar();
  elementos.lista.scrollIntoView({ behavior: "smooth", block: "start" });
});
elementos.proximaPagina.addEventListener("click", () => {
  paginaAtual += 1;
  renderizar();
  elementos.lista.scrollIntoView({ behavior: "smooth", block: "start" });
});
document.addEventListener("click", (evento) => {
  if (!evento.target.closest?.(".user-actions-menu")) {
    renderizadorUsuario.fecharOutrosMenus();
  }
});
document.addEventListener("keydown", (evento) => {
  if (evento.key === "Escape") renderizadorUsuario.fecharOutrosMenus();
});

carregarUsuarios();
