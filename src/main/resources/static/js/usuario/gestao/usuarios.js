import { requisicaoComCsrf } from "../../compartilhado/api/csrf.js";
import { lerRespostaHttp } from "../../compartilhado/api/http.js";
import { notificar } from "../../compartilhado/componentes/toast.js";
import {
  calcularMetricas,
  filtrarUsuarios,
  rotuloPerfil,
} from "./regras-gestao-usuarios.js";

const endpoint = "/api/gestao/usuarios";
const elementos = {
  lista: document.getElementById("usersList"),
  carregando: document.getElementById("usersLoading"),
  vazio: document.getElementById("usersEmpty"),
  erro: document.getElementById("usersError"),
  resumo: document.getElementById("usersSummary"),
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
};

let usuarios = [];
let carregando = false;

function obterIniciais(nome) {
  return String(nome ?? "U")
    .trim()
    .split(/\s+/)
    .slice(0, 2)
    .map((parte) => parte[0]?.toUpperCase())
    .join("") || "U";
}

function criarAvatar(usuario) {
  const avatar = document.createElement("span");
  avatar.className = "user-avatar";
  if (usuario.fotoPerfilUrl) {
    const imagem = document.createElement("img");
    imagem.src = usuario.fotoPerfilUrl;
    imagem.alt = "";
    imagem.addEventListener("error", () => {
      avatar.replaceChildren(document.createTextNode(obterIniciais(usuario.nomeUsuario)));
    }, { once: true });
    avatar.append(imagem);
  } else {
    avatar.textContent = obterIniciais(usuario.nomeUsuario);
  }
  return avatar;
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
  const origem = document.createElement("small");
  origem.className = "user-origin";
  origem.textContent = usuario.googleVinculado ? "Conta Google vinculada" : "Conta local";
  copia.append(nome, email, origem);
  identidade.append(criarAvatar(usuario), copia);
  return identidade;
}

function criarPerfil(usuario) {
  const campo = document.createElement("div");
  const rotulo = document.createElement("span");
  rotulo.className = "user-field-label";
  rotulo.textContent = "Perfil institucional";
  const seletor = document.createElement("select");
  seletor.className = "user-role-select";
  seletor.disabled = !usuario.podeAlterarPerfil || !usuario.contaAtiva;
  ["LEITOR", "BIBLIOTECARIO", "ADMINISTRADOR"].forEach((perfil) => {
    const opcao = document.createElement("option");
    opcao.value = perfil;
    opcao.textContent = rotuloPerfil(perfil);
    seletor.append(opcao);
  });
  seletor.value = usuario.perfil;
  seletor.addEventListener("change", () => alterarPerfil(usuario, seletor));
  campo.append(rotulo, seletor);
  return campo;
}

function criarStatus(usuario) {
  const campo = document.createElement("div");
  const rotulo = document.createElement("span");
  rotulo.className = "user-field-label";
  rotulo.textContent = "Estado do acesso";
  const badge = document.createElement("span");
  badge.className = `status-badge status-badge--${usuario.ativo ? "active" : "suspended"}`;
  badge.textContent = usuario.ativo ? "Ativo" : "Suspenso";
  const detalhe = document.createElement("small");
  detalhe.className = "status-detail";
  detalhe.textContent = usuario.contaAtiva
    ? "Acesso nesta unidade"
    : "Conta global inativa";
  campo.append(rotulo, badge, detalhe);
  return campo;
}

function criarAcao(usuario) {
  const campo = document.createElement("div");
  const rotulo = document.createElement("span");
  rotulo.className = "user-field-label";
  rotulo.textContent = "Ações";
  const acoes = document.createElement("div");
  acoes.className = "user-actions";
  const botao = document.createElement("button");
  botao.className = `access-button${usuario.ativo ? " access-button--danger" : ""}`;
  botao.type = "button";
  botao.disabled = !usuario.podeAlterarStatus
    || (!usuario.contaAtiva && !usuario.ativo);
  botao.textContent = usuario.podeAlterarStatus
    ? usuario.ativo ? "Suspender acesso" : "Reativar acesso"
    : usuario.perfil === "ADMINISTRADOR" ? "Protegido" : "Sem permissão";
  botao.addEventListener("click", () => alterarStatus(usuario, botao));

  const historico = document.createElement("button");
  historico.className = "history-button";
  historico.type = "button";
  historico.textContent = "Ver histórico";
  historico.addEventListener("click", () => alternarHistorico(usuario, historico));
  acoes.append(botao, historico);
  campo.append(rotulo, acoes);
  return campo;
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

function renderizarHistorico(painel, historico) {
  const cabecalho = document.createElement("div");
  cabecalho.className = "history-summary";
  const titulo = document.createElement("strong");
  titulo.textContent = `Histórico de ${historico.nomeUsuario}`;
  const totais = document.createElement("span");
  totais.textContent = `${historico.totalEmprestimos} empréstimo(s) · ${historico.totalReservas} reserva(s)`;
  cabecalho.append(titulo, totais);

  const lista = document.createElement("div");
  lista.className = "history-list";
  historico.itens.forEach((item) => {
    const linha = document.createElement("div");
    linha.className = "history-item";
    const tipo = document.createElement("span");
    tipo.className = "history-type";
    tipo.textContent = item.tipo === "EMPRESTIMO" ? "Empréstimo" : "Reserva";
    const obra = document.createElement("strong");
    obra.textContent = item.titulo;
    const detalhe = document.createElement("small");
    detalhe.textContent = `${item.status} · ${formatarData(item.ocorridoEm)}`;
    linha.append(tipo, obra, detalhe);
    lista.append(linha);
  });
  if (!historico.itens.length) {
    const vazio = document.createElement("p");
    vazio.className = "history-empty";
    vazio.textContent = "Nenhum empréstimo ou reserva registrado nesta unidade.";
    lista.append(vazio);
  }
  painel.replaceChildren(cabecalho, lista);
}

async function alternarHistorico(usuario, botao) {
  const painel = document.getElementById(`user-history-${usuario.id}`);
  if (!painel.hidden) {
    painel.hidden = true;
    botao.textContent = "Ver histórico";
    return;
  }
  painel.hidden = false;
  botao.disabled = true;
  painel.textContent = "Carregando histórico…";
  try {
    const resposta = await fetch(`${endpoint}/${usuario.id}/historico`, {
      headers: { Accept: "application/json" },
    });
    renderizarHistorico(
      painel,
      await lerRespostaHttp(resposta, { redirecionarParaLogin: true }),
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

function renderizar() {
  const filtrados = filtrarUsuarios(usuarios, {
    busca: elementos.busca.value,
    perfil: elementos.perfil.value,
    status: elementos.status.value,
  });
  elementos.lista.replaceChildren(...filtrados.map(criarLinha));
  elementos.contador.textContent = `${filtrados.length} ${filtrados.length === 1 ? "resultado" : "resultados"}`;
  elementos.resumo.textContent = usuarios.length
    ? `${usuarios.length} pessoas vinculadas à unidade atual.`
    : "Nenhum vínculo institucional foi encontrado.";
  elementos.vazio.hidden = filtrados.length !== 0 || carregando;
  atualizarMetricas();
}

function substituirUsuario(atualizado) {
  usuarios = usuarios.map((usuario) => usuario.id === atualizado.id ? atualizado : usuario);
  renderizar();
}

async function alterarPerfil(usuario, seletor) {
  const perfilAnterior = usuario.perfil;
  const novoPerfil = seletor.value;
  if (novoPerfil === perfilAnterior) return;
  if (!window.confirm(`Alterar ${usuario.nomeUsuario} para ${rotuloPerfil(novoPerfil)}?`)) {
    seletor.value = perfilAnterior;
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
    seletor.disabled = false;
    notificar("error", erro.message, { title: "Alteração não concluída" });
  }
}

async function alterarStatus(usuario, botao) {
  const proximoEstado = !usuario.vinculoAtivo;
  const acao = proximoEstado ? "reativar" : "suspender";
  if (!window.confirm(`Deseja ${acao} o acesso de ${usuario.nomeUsuario}?`)) return;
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
    elementos.resumo.textContent = "A consulta não foi concluída.";
    elementos.contador.textContent = "0 resultados";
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
  renderizar();
  elementos.busca.focus();
}

[elementos.busca, elementos.perfil, elementos.status].forEach((elemento) => {
  elemento.addEventListener(elemento === elementos.busca ? "input" : "change", renderizar);
});
elementos.atualizar.addEventListener("click", carregarUsuarios);
elementos.tentarNovamente.addEventListener("click", carregarUsuarios);
elementos.limparFiltros.addEventListener("click", limparFiltros);

carregarUsuarios();
