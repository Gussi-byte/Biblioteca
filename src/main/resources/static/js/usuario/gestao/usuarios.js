import { notificar } from "../../compartilhado/componentes/toast.js";
import {
  alterarPerfilUsuario,
  alterarStatusUsuario,
  consultarExclusaoUsuario,
  excluirUsuario,
} from "./api/api-gestao-usuarios.js";
import { criarConsultaUsuarios } from "./api/consulta-usuarios.js";
import {
  atualizarIconePerfil,
} from "./componentes/apresentacao-usuario.js";
import { criarDialogoConfirmacao } from "./componentes/dialogo-confirmacao.js";
import { criarControladorHistorico } from "./componentes/historico-usuario.js";
import { criarDialogoMensagem } from "./componentes/dialogo-mensagem.js";
import { criarRenderizadorUsuario } from "./componentes/linha-usuario.js";
import { criarListaUsuarios } from "./componentes/lista-usuarios.js";
import { rotuloPerfil } from "./regras/regras-gestao-usuarios.js";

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
  mensagemAviso: document.getElementById("messageUserFeedback"),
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
let paginaAtual = 0;
let totalItens = 0;
let totalPaginas = 1;
let resumo;
let pesquisaAgendada;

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
  aviso: elementos.mensagemAviso,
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

const listaUsuarios = criarListaUsuarios({
  lista: elementos.lista,
  criarLinha: renderizadorUsuario.criarLinha,
});

function atualizarMetricas() {
  elementos.total.textContent = resumo?.total ?? "—";
  elementos.ativos.textContent = resumo?.ativos ?? "—";
  elementos.equipe.textContent = resumo?.equipe ?? "—";
  elementos.suspensos.textContent = resumo?.suspensos ?? "—";
}

function atualizarPaginacao(total, quantidadeVisivel) {
  elementos.paginaIndicador.textContent = `Página ${paginaAtual + 1} de ${totalPaginas}`;
  elementos.paginaAnterior.disabled = carregando || paginaAtual <= 0;
  elementos.proximaPagina.disabled = carregando || paginaAtual + 1 >= totalPaginas;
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
  listaUsuarios.atualizar(usuarios);
  elementos.contador.textContent = String(totalItens);
  elementos.vazio.hidden = totalItens !== 0 || carregando || !elementos.erro.hidden;
  atualizarPaginacao(totalItens, usuarios.length);
  atualizarMetricas();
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
    await alterarPerfilUsuario(usuario.id, novoPerfil);
    await carregarUsuarios();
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
    await alterarStatusUsuario(usuario.id, proximoEstado);
    await carregarUsuarios();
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
    mensagem: verificacao.encerraPendencias
      ? `O vínculo e o histórico de gestão de ${usuario.nomeUsuario} nesta biblioteca serão apagados. Reservas pendentes serão recusadas, reservas aprovadas serão canceladas e todos os empréstimos e suas renovações serão descartados, liberando os exemplares. A conta do portal e os vínculos com outras bibliotecas serão preservados. Esta operação não poderá ser desfeita.`
      : `O vínculo e os históricos de gestão e circulação encerrada de ${usuario.nomeUsuario} nesta biblioteca serão removidos permanentemente. A conta do portal, a foto e os vínculos com outras bibliotecas serão preservados. Esta operação não poderá ser desfeita.`,
    rotulo: "Remover vínculo",
    perigo: true,
  });
  if (!confirmado) {
    botao.disabled = false;
    return;
  }

  try {
    await excluirUsuario(usuario.id);
    await carregarUsuarios();
    notificar("success", "O vínculo foi removido. A conta do portal foi preservada.", {
      title: "Vínculo removido",
    });
  } catch (erro) {
    botao.disabled = false;
    notificar("error", erro.message, { title: "Vínculo não removido" });
  }
}

const consultaUsuarios = criarConsultaUsuarios({
  aoIniciar() {
    carregando = true;
    elementos.lista.setAttribute("aria-busy", "true");
    elementos.carregando.style.display = usuarios.length ? "none" : "flex";
    elementos.erro.hidden = true;
    elementos.vazio.hidden = true;
    elementos.atualizar.disabled = true;
    atualizarPaginacao(totalItens, usuarios.length);
  },
  aoSucesso(dados) {
    usuarios = dados.itens;
    paginaAtual = dados.pagina;
    totalItens = dados.totalItens;
    totalPaginas = dados.totalPaginas;
    resumo = dados.resumo;
    renderizar();
  },
  aoErro(erro) {
    usuarios = [];
    totalItens = 0;
    totalPaginas = 1;
    paginaAtual = 0;
    resumo = undefined;
    listaUsuarios.limpar();
    elementos.erro.querySelector("p").textContent = erro.message;
    elementos.erro.hidden = false;
    elementos.contador.textContent = "0";
    atualizarMetricas();
  },
  aoFinalizar() {
    carregando = false;
    elementos.lista.setAttribute("aria-busy", "false");
    elementos.carregando.style.display = "none";
    elementos.atualizar.disabled = false;
    elementos.vazio.hidden = totalItens !== 0 || !elementos.erro.hidden;
    atualizarPaginacao(totalItens, usuarios.length);
  },
});

function carregarUsuarios() {
  clearTimeout(pesquisaAgendada);
  return consultaUsuarios.executar({
    pagina: paginaAtual,
    tamanho: USUARIOS_POR_PAGINA,
    busca: elementos.busca.value,
    perfil: elementos.perfil.value,
    status: elementos.status.value,
  });
}

function limparFiltros() {
  elementos.busca.value = "";
  elementos.perfil.value = "";
  elementos.status.value = "";
  paginaAtual = 0;
  carregarUsuarios();
  elementos.busca.focus();
}

[elementos.busca, elementos.perfil, elementos.status].forEach((elemento) => {
  elemento.addEventListener(elemento === elementos.busca ? "input" : "change", () => {
    paginaAtual = 0;
    if (elemento === elementos.busca) {
      clearTimeout(pesquisaAgendada);
      consultaUsuarios.cancelar();
      pesquisaAgendada = setTimeout(carregarUsuarios, 250);
    } else carregarUsuarios();
  });
});
elementos.atualizar.addEventListener("click", carregarUsuarios);
elementos.tentarNovamente.addEventListener("click", carregarUsuarios);
elementos.limparFiltros.addEventListener("click", limparFiltros);
elementos.mensagemDialogo.addEventListener("click", (evento) => {
  if (evento.target === elementos.mensagemDialogo) elementos.mensagemDialogo.close();
});
elementos.paginaAnterior.addEventListener("click", () => {
  if (paginaAtual <= 0 || carregando) return;
  paginaAtual -= 1;
  carregarUsuarios();
  elementos.lista.scrollIntoView({ behavior: "smooth", block: "start" });
});
elementos.proximaPagina.addEventListener("click", () => {
  if (carregando || paginaAtual + 1 >= totalPaginas) return;
  paginaAtual += 1;
  carregarUsuarios();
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

window.addEventListener("pagehide", () => {
  clearTimeout(pesquisaAgendada);
  consultaUsuarios.cancelar();
});

carregarUsuarios();
