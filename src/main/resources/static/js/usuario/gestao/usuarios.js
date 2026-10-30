import { requisicaoComCsrf } from "../../compartilhado/api/csrf.js";
import { lerRespostaHttp } from "../../compartilhado/api/http.js";
import { notificar } from "../../compartilhado/componentes/toast.js";
import {
  calcularMetricas,
  filtrarUsuarios,
  paginarUsuarios,
  rotuloPerfil,
} from "./regras-gestao-usuarios.js";

const endpoint = "/api/gestao/usuarios";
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
let destinatarioMensagem = null;
let paginaAtual = 1;
let resolverConfirmacao = null;

function encerrarConfirmacao(confirmada) {
  if (elementos.confirmacaoDialogo.open) {
    elementos.confirmacaoDialogo.close();
  }
  const resolver = resolverConfirmacao;
  resolverConfirmacao = null;
  resolver?.(confirmada);
}

function confirmarAcao({ titulo, mensagem, rotulo = "Confirmar", perigo = false }) {
  if (resolverConfirmacao) encerrarConfirmacao(false);
  elementos.confirmacaoTitulo.textContent = titulo;
  elementos.confirmacaoMensagem.textContent = mensagem;
  elementos.confirmacaoExecutar.textContent = rotulo;
  elementos.confirmacaoExecutar.classList.toggle("message-button--danger", perigo);
  elementos.confirmacaoDialogo.dataset.variant = perigo ? "danger" : "default";
  elementos.confirmacaoDialogo.showModal();
  elementos.confirmacaoExecutar.focus();
  return new Promise((resolve) => {
    resolverConfirmacao = resolve;
  });
}

function obterIniciais(nome) {
  return String(nome ?? "U")
    .trim()
    .split(/\s+/)
    .slice(0, 2)
    .map((parte) => parte[0]?.toUpperCase())
    .join("") || "U";
}

function preencherAvatar(elemento, usuario) {
  elemento.replaceChildren();
  if (!usuario.fotoPerfilUrl) {
    elemento.textContent = obterIniciais(usuario.nomeUsuario);
    return;
  }
  const imagem = document.createElement("img");
  imagem.src = usuario.fotoPerfilUrl;
  imagem.alt = "";
  imagem.addEventListener("error", () => {
    elemento.replaceChildren(document.createTextNode(obterIniciais(usuario.nomeUsuario)));
  }, { once: true });
  elemento.append(imagem);
}

function criarAvatar(usuario) {
  const avatar = document.createElement("span");
  avatar.className = "user-avatar";
  preencherAvatar(avatar, usuario);
  return avatar;
}

function classeIconePerfil(perfil) {
  if (perfil === "ADMINISTRADOR") return "fa-solid fa-crown";
  if (perfil === "BIBLIOTECARIO") return "fa-solid fa-book-open-reader";
  return "fa-solid fa-glasses";
}

function atualizarIconePerfil(icone, perfil) {
  icone.className = classeIconePerfil(perfil);
}

function criarIdentidade(usuario) {
  const identidade = document.createElement("div");
  identidade.className = "user-identity";
  const copia = document.createElement("div");
  copia.className = "user-copy";
  const nome = document.createElement("strong");
  nome.textContent = usuario.nomeUsuario;
  const email = document.createElement("span");
  email.textContent = usuario.email;
  const metadados = document.createElement("div");
  metadados.className = "user-meta";
  const origem = document.createElement("small");
  origem.className = `user-account-tag user-account-tag--${usuario.googleVinculado ? "google" : "local"}`;
  const iconeOrigem = document.createElement("i");
  iconeOrigem.className = usuario.googleVinculado
    ? "fa-brands fa-google"
    : "fa-solid fa-desktop";
  iconeOrigem.setAttribute("aria-hidden", "true");
  const origemTexto = usuario.googleVinculado ? "Google vinculado" : "Conta local";
  const textoOrigem = document.createElement("span");
  textoOrigem.textContent = origemTexto;
  origem.append(iconeOrigem, textoOrigem);
  metadados.append(origem);
  copia.append(nome, email, metadados);
  identidade.append(criarAvatar(usuario), copia);
  return identidade;
}

function criarPerfil(usuario) {
  const campo = document.createElement("div");
  campo.className = "user-permission";
  const rotulo = document.createElement("span");
  rotulo.className = "user-field-label";
  rotulo.textContent = "Perfil institucional";
  if (!usuario.podeAlterarPerfil) {
    const perfil = document.createElement("span");
    perfil.className = "role-badge";
    const icone = document.createElement("i");
    atualizarIconePerfil(icone, usuario.perfil);
    icone.setAttribute("aria-hidden", "true");
    const texto = document.createElement("span");
    texto.textContent = rotuloPerfil(usuario.perfil);
    perfil.append(icone, texto);
    campo.append(rotulo, perfil);
    return campo;
  }

  const seletor = document.createElement("select");
  seletor.className = "user-role-select";
  seletor.disabled = !usuario.contaAtiva;
  ["LEITOR", "BIBLIOTECARIO", "ADMINISTRADOR"].forEach((perfil) => {
    const opcao = document.createElement("option");
    opcao.value = perfil;
    opcao.textContent = rotuloPerfil(perfil);
    seletor.append(opcao);
  });
  seletor.value = usuario.perfil;
  const controle = document.createElement("div");
  controle.className = "role-control";
  const icone = document.createElement("i");
  atualizarIconePerfil(icone, usuario.perfil);
  icone.setAttribute("aria-hidden", "true");
  seletor.addEventListener("change", () => {
    atualizarIconePerfil(icone, seletor.value);
    alterarPerfil(usuario, seletor, icone);
  });
  controle.append(icone, seletor);
  campo.append(rotulo, controle);
  return campo;
}

function criarDataCriacao(usuario) {
  const campo = document.createElement("div");
  campo.className = "user-created";
  const rotulo = document.createElement("span");
  rotulo.className = "user-field-label";
  rotulo.textContent = "Data de criação";
  const valor = document.createElement("time");
  valor.className = "user-created__value";
  if (usuario.criadoEm) valor.dateTime = usuario.criadoEm;
  const icone = document.createElement("i");
  icone.className = "fa-regular fa-calendar";
  icone.setAttribute("aria-hidden", "true");
  const texto = document.createElement("span");
  texto.textContent = formatarData(usuario.criadoEm);
  valor.append(icone, texto);
  campo.append(rotulo, valor);
  return campo;
}

function criarStatus(usuario) {
  const campo = document.createElement("div");
  campo.className = "user-access-status";
  const rotulo = document.createElement("span");
  rotulo.className = "user-field-label";
  rotulo.textContent = "Estado do acesso";
  const badge = document.createElement("span");
  badge.className = `status-badge status-badge--${usuario.ativo ? "active" : "suspended"}`;
  badge.textContent = usuario.ativo ? "Ativo" : "Suspenso";
  const detalhe = document.createElement("small");
  detalhe.className = "status-detail";
  detalhe.textContent = !usuario.contaAtiva
    ? "Conta desativada no sistema"
    : usuario.ativo
      ? "Circulação liberada"
      : "Reservas e empréstimos bloqueados";
  campo.append(rotulo, badge, detalhe);
  return campo;
}

function criarAcao(usuario) {
  const campo = document.createElement("div");
  campo.className = "user-actions-field";
  const acoes = document.createElement("details");
  acoes.className = "user-actions-menu";
  const resumo = document.createElement("summary");
  resumo.className = "user-actions-menu__trigger";
  const textoResumo = document.createElement("span");
  textoResumo.textContent = "Ações";
  const seta = document.createElement("i");
  seta.className = "fa-solid fa-chevron-down";
  seta.setAttribute("aria-hidden", "true");
  resumo.append(textoResumo, seta);
  const menu = document.createElement("div");
  menu.className = "user-actions-menu__content";
  menu.setAttribute("role", "menu");

  const acesso = document.createElement("button");
  acesso.className = `action-menu-item${usuario.ativo ? " action-menu-item--danger" : ""}`;
  acesso.type = "button";
  acesso.setAttribute("role", "menuitem");
  acesso.disabled = !usuario.podeAlterarStatus
    || (!usuario.contaAtiva && !usuario.ativo);
  acesso.textContent = usuario.ativo ? "Suspender acesso" : "Reativar acesso";
  if (!usuario.podeAlterarStatus) {
    acesso.setAttribute("aria-disabled", "true");
    acesso.title = usuario.perfil === "ADMINISTRADOR"
      ? "Contas administrativas têm o acesso protegido."
      : "Seu perfil não permite alterar este acesso.";
  }
  acesso.addEventListener("click", () => {
    acoes.open = false;
    alterarStatus(usuario, acesso);
  });

  const historico = document.createElement("button");
  historico.className = "history-button action-menu-item";
  historico.type = "button";
  historico.setAttribute("role", "menuitem");
  historico.textContent = "Ver histórico";
  historico.setAttribute("aria-expanded", "false");
  historico.setAttribute("aria-controls", `user-history-${usuario.id}`);
  historico.addEventListener("click", () => {
    acoes.open = false;
    alternarHistorico(usuario, historico);
  });

  const mensagem = document.createElement("button");
  mensagem.className = "message-row-button action-menu-item";
  mensagem.type = "button";
  mensagem.setAttribute("role", "menuitem");
  mensagem.disabled = !usuario.contaAtiva;
  mensagem.title = usuario.contaAtiva
    ? `Enviar mensagem para ${usuario.nomeUsuario}`
    : "A conta está desativada e não pode acessar notificações.";
  mensagem.textContent = "Mensagem";
  mensagem.addEventListener("click", () => {
    acoes.open = false;
    abrirMensagem(usuario);
  });

  menu.append(acesso, mensagem, historico);
  if (usuario.podeExcluir || usuario.perfil === "ADMINISTRADOR") {
    const separador = document.createElement("span");
    separador.className = "action-menu-divider";
    separador.setAttribute("role", "separator");
    const excluir = document.createElement("button");
    excluir.className = "action-menu-item action-menu-item--delete";
    excluir.type = "button";
    excluir.setAttribute("role", "menuitem");
    excluir.textContent = "Excluir conta";
    excluir.disabled = !usuario.podeExcluir;
    if (!usuario.podeExcluir) {
      excluir.setAttribute("aria-disabled", "true");
      excluir.title = "Contas administrativas não podem ser excluídas.";
    }
    excluir.addEventListener("click", () => {
      acoes.open = false;
      excluirConta(usuario, excluir);
    });
    menu.append(separador, excluir);
  }
  acoes.addEventListener("toggle", () => {
    if (acoes.open) fecharOutrosMenus(acoes);
  });
  acoes.append(resumo, menu);
  campo.append(acoes);
  return campo;
}

function fecharOutrosMenus(menuAtual = null) {
  document.querySelectorAll(".user-actions-menu[open]").forEach((menu) => {
    if (menu !== menuAtual) menu.open = false;
  });
}

function criarPainelHistorico(usuario) {
  const painel = document.createElement("section");
  painel.className = "user-history";
  painel.id = `user-history-${usuario.id}`;
  painel.hidden = true;
  painel.setAttribute("aria-live", "polite");
  return painel;
}

function criarLinha(usuario) {
  const linha = document.createElement("article");
  linha.className = `user-row${usuario.ativo ? "" : " user-row--suspended"}`;
  linha.dataset.userId = usuario.id;
  linha.append(
    criarIdentidade(usuario),
    criarPerfil(usuario),
    criarStatus(usuario),
    criarDataCriacao(usuario),
    criarAcao(usuario),
    criarPainelHistorico(usuario),
  );
  return linha;
}

function formatarData(valor) {
  if (!valor) return "Data não informada";
  const data = new Date(valor);
  return Number.isNaN(data.getTime())
    ? "Data não informada"
    : new Intl.DateTimeFormat("pt-BR").format(data);
}

function atualizarContadorMensagem() {
  elementos.mensagemContador.textContent = `${elementos.mensagemTexto.value.length}/240`;
}

function fecharMensagem() {
  if (elementos.mensagemDialogo.open) elementos.mensagemDialogo.close();
}

function abrirMensagem(usuario) {
  destinatarioMensagem = usuario;
  elementos.mensagemNome.textContent = usuario.nomeUsuario;
  elementos.mensagemEmail.textContent = usuario.email;
  preencherAvatar(elementos.mensagemAvatar, usuario);
  elementos.mensagemFormulario.reset();
  atualizarContadorMensagem();
  elementos.mensagemDialogo.showModal();
  elementos.mensagemTexto.focus();
}

async function enviarMensagem(evento) {
  evento.preventDefault();
  if (!destinatarioMensagem) return;
  const mensagem = elementos.mensagemTexto.value.trim();
  if (!mensagem) {
    notificar("warning", "Escreva uma mensagem antes de enviar.", {
      title: "Mensagem vazia",
    });
    elementos.mensagemTexto.focus();
    return;
  }

  elementos.mensagemEnviar.disabled = true;
  try {
    const resposta = await requisicaoComCsrf(
      `${endpoint}/${destinatarioMensagem.id}/notificacoes`,
      {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ mensagem }),
      },
    );
    await lerRespostaHttp(resposta);
    fecharMensagem();
    notificar("success", "A mensagem já está na central de notificações do usuário.", {
      title: "Mensagem enviada",
    });
  } catch (erro) {
    notificar("error", erro.message, { title: "Mensagem não enviada" });
  } finally {
    elementos.mensagemEnviar.disabled = false;
  }
}

function renderizarHistorico(painel, historico, botaoAlternancia) {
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
  const ocultar = document.createElement("button");
  ocultar.type = "button";
  ocultar.className = "history-collapse-button";
  ocultar.textContent = "Ocultar histórico";
  ocultar.setAttribute("aria-controls", painel.id);
  ocultar.addEventListener("click", () => {
    ocultarHistorico(painel, botaoAlternancia);
    botaoAlternancia
      .closest(".user-actions-menu")
      ?.querySelector(".user-actions-menu__trigger")
      ?.focus();
  });
  controles.append(totais, ocultar);
  cabecalho.append(identidade, controles);

  const lista = document.createElement("div");
  lista.className = "history-list";
  historico.itens.forEach((item) => {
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
      const reverter = document.createElement("button");
      reverter.type = "button";
      reverter.className = "history-revert";
      reverter.textContent = "Reverter";
      reverter.addEventListener("click", () => reverterAlteracao(
        historico.usuarioId,
        item,
        reverter,
      ));
      acoes.append(reverter);
    }
    linha.append(icone, conteudo, acoes);
    lista.append(linha);
  });
  if (!historico.itens.length) {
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
    lista.append(vazio);
  }
  painel.replaceChildren(cabecalho, lista);
}

function ocultarHistorico(painel, botao) {
  painel.hidden = true;
  botao.textContent = "Ver histórico";
  botao.setAttribute("aria-expanded", "false");
}

async function reverterAlteracao(usuarioId, item, botao) {
  const confirmado = await confirmarAcao({
    titulo: "Reverter alteração",
    mensagem: `${item.titulo}\n\nO estado anterior do usuário será restaurado.`,
    rotulo: "Reverter",
  });
  if (!confirmado) return;
  botao.disabled = true;
  try {
    const resposta = await requisicaoComCsrf(
      `${endpoint}/${usuarioId}/historico/${item.id}/reverter`,
      { method: "POST" },
    );
    await lerRespostaHttp(resposta);
    notificar("success", "A alteração administrativa foi revertida.", {
      title: "Estado restaurado",
    });
    await carregarUsuarios();
  } catch (erro) {
    botao.disabled = false;
    notificar("error", erro.message, { title: "Reversão não concluída" });
  }
}

async function alternarHistorico(usuario, botao) {
  const painel = document.getElementById(`user-history-${usuario.id}`);
  if (!painel.hidden) {
    ocultarHistorico(painel, botao);
    return;
  }
  painel.hidden = false;
  botao.setAttribute("aria-expanded", "true");
  botao.disabled = true;
  painel.textContent = "Carregando histórico…";
  try {
    const resposta = await fetch(`${endpoint}/${usuario.id}/historico`, {
      headers: { Accept: "application/json" },
    });
    renderizarHistorico(
      painel,
      await lerRespostaHttp(resposta, { redirecionarParaLogin: true }),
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
  elementos.lista.replaceChildren(...pagina.map(criarLinha));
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
  const confirmado = await confirmarAcao({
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
    const resposta = await requisicaoComCsrf(`${endpoint}/${usuario.id}/perfil`, {
      method: "PATCH",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ perfil: novoPerfil }),
    });
    substituirUsuario(await lerRespostaHttp(resposta));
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
  const confirmado = await confirmarAcao({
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
    const resposta = await requisicaoComCsrf(`${endpoint}/${usuario.id}/status`, {
      method: "PATCH",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ ativo: proximoEstado }),
    });
    substituirUsuario(await lerRespostaHttp(resposta));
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
    const respostaVerificacao = await fetch(
      `${endpoint}/${usuario.id}/exclusao`,
      { headers: { Accept: "application/json" } },
    );
    verificacao = await lerRespostaHttp(respostaVerificacao, {
      redirecionarParaLogin: true,
    });
  } catch (erro) {
    notificar("error", erro.message, { title: "Não foi possível validar a exclusão" });
    botao.disabled = false;
    return;
  }

  if (!verificacao.permitida) {
    notificar("warning", verificacao.motivo, {
      title: "Conta preservada",
      duration: 7000,
    });
    botao.disabled = false;
    return;
  }

  const confirmado = await confirmarAcao({
    titulo: "Excluir conta permanentemente",
    mensagem: `A conta de ${usuario.nomeUsuario} não possui histórico impeditivo e será removida de forma permanente. Esta operação não poderá ser desfeita.`,
    rotulo: "Excluir conta",
    perigo: true,
  });
  if (!confirmado) {
    botao.disabled = false;
    return;
  }

  try {
    const resposta = await requisicaoComCsrf(`${endpoint}/${usuario.id}`, {
      method: "DELETE",
    });
    await lerRespostaHttp(resposta);
    usuarios = usuarios.filter((item) => item.id !== usuario.id);
    renderizar();
    notificar("success", "A conta e seus dados sem histórico foram removidos.", {
      title: "Conta excluída",
    });
  } catch (erro) {
    botao.disabled = false;
    notificar("error", erro.message, { title: "Conta não excluída" });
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
    const resposta = await fetch(endpoint, { headers: { Accept: "application/json" } });
    usuarios = await lerRespostaHttp(resposta, { redirecionarParaLogin: true });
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
elementos.mensagemFechar.addEventListener("click", fecharMensagem);
elementos.mensagemCancelar.addEventListener("click", fecharMensagem);
elementos.mensagemTexto.addEventListener("input", atualizarContadorMensagem);
elementos.mensagemFormulario.addEventListener("submit", enviarMensagem);
elementos.confirmacaoFechar.addEventListener("click", () => encerrarConfirmacao(false));
elementos.confirmacaoCancelar.addEventListener("click", () => encerrarConfirmacao(false));
elementos.confirmacaoFormulario.addEventListener("submit", (evento) => {
  evento.preventDefault();
  encerrarConfirmacao(true);
});
elementos.confirmacaoDialogo.addEventListener("cancel", (evento) => {
  evento.preventDefault();
  encerrarConfirmacao(false);
});
elementos.mensagemDialogo.addEventListener("close", () => {
  destinatarioMensagem = null;
  elementos.mensagemFormulario.reset();
  atualizarContadorMensagem();
});
elementos.mensagemDialogo.addEventListener("click", (evento) => {
  if (evento.target === elementos.mensagemDialogo) fecharMensagem();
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
  if (!evento.target.closest?.(".user-actions-menu")) fecharOutrosMenus();
});
document.addEventListener("keydown", (evento) => {
  if (evento.key === "Escape") fecharOutrosMenus();
});

carregarUsuarios();
