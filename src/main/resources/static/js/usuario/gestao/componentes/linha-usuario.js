import { rotuloPerfil } from "../regras/regras-gestao-usuarios.js";
import {
  atualizarIconePerfil,
  criarAvatar,
  formatarData,
} from "./apresentacao-usuario.js";

function fecharOutrosMenus(menuAtual = null) {
  document.querySelectorAll(".user-actions-menu[open]").forEach((menu) => {
    if (menu !== menuAtual) menu.open = false;
  });
}

function criarRenderizadorUsuario({
  aoAlterarPerfil,
  aoAlterarStatus,
  aoExcluir,
  aoEnviarMensagem,
  aoAlternarHistorico,
  criarPainelHistorico,
}) {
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
    const textoOrigem = document.createElement("span");
    textoOrigem.textContent = usuario.googleVinculado ? "Google vinculado" : "Conta local";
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
      aoAlterarPerfil(usuario, seletor, icone);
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
    detalhe.className = `status-detail${usuario.ativo && usuario.contaAtiva ? " status-detail--available" : ""}`;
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
      acesso.title = ["GESTOR", "ADMINISTRADOR"].includes(usuario.perfil)
        ? "Contas administrativas têm o acesso protegido."
        : "Seu perfil não permite alterar este acesso.";
    }
    acesso.addEventListener("click", () => {
      acoes.open = false;
      aoAlterarStatus(usuario, acesso);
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
      aoEnviarMensagem(usuario);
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
      aoAlternarHistorico(usuario, historico);
    });

    menu.append(acesso, mensagem, historico);
    if (usuario.podeExcluir || ["GESTOR", "ADMINISTRADOR"].includes(usuario.perfil)) {
      const separador = document.createElement("span");
      separador.className = "action-menu-divider";
      separador.setAttribute("role", "separator");
      const excluir = document.createElement("button");
      excluir.className = "action-menu-item action-menu-item--delete";
      excluir.type = "button";
      excluir.setAttribute("role", "menuitem");
      excluir.textContent = "Remover vínculo";
      excluir.disabled = !usuario.podeExcluir;
      if (!usuario.podeExcluir) {
        excluir.setAttribute("aria-disabled", "true");
        excluir.title = "O gestor está protegido; administradores só podem ser gerenciados por ele.";
      }
      excluir.addEventListener("click", () => {
        acoes.open = false;
        aoExcluir(usuario, excluir);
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

  function criarLinha(usuario) {
    const linha = document.createElement("article");
    linha.className = `user-row${usuario.ativo ? "" : " user-row--suspended"}`;
    linha.dataset.userId = usuario.id;
    // Identidade e ações formam o cabeçalho; os três dados usam a mesma faixa.
    const cabecalho = document.createElement("div");
    cabecalho.className = "user-row__header";
    cabecalho.append(criarIdentidade(usuario), criarAcao(usuario));
    const dados = document.createElement("div");
    dados.className = "user-row__details";
    dados.append(criarPerfil(usuario), criarStatus(usuario), criarDataCriacao(usuario));
    linha.append(cabecalho, dados, criarPainelHistorico(usuario));
    return linha;
  }

  return Object.freeze({ criarLinha, fecharOutrosMenus });
}

export { criarRenderizadorUsuario };
