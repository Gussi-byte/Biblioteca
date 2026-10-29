"use strict";

import { configurarBotaoSenha } from "../compartilhado/componentes/campo-senha.js";
import { notificar } from "../compartilhado/componentes/toast.js";

/*
 * Comportamento da tela de login.
 * Controla a visibilidade da senha, traduz parâmetros de retorno em feedback
 * para o usuário e bloqueia o botão enquanto o Spring processa o formulário.
 */

document.addEventListener("DOMContentLoaded", () => {
  const formulario = document.querySelector(".login-form");

  const campoSenha = document.getElementById("password");

  const botaoSenha = document.getElementById("passwordToggle");

  const botaoEntrar = formulario?.querySelector(".submit-button");

  configurarBotaoSenha(botaoSenha, campoSenha);

  exibirFeedbackLogin();

  formulario?.addEventListener("submit", () => {
    alterarEstadoBotaoLogin(botaoEntrar, true);
  });
});

/* =====================================================
   FEEDBACK DO LOGIN
===================================================== */

function exibirFeedbackLogin() {
  const parametros = new URLSearchParams(window.location.search);

  let urlFoiAlterada = false;
  
  if (parametros.get("erro") === "true") {
    notificar(
      "error",
      "E-mail ou senha inválidos. Verifique os dados informados e tente novamente.",
      {
        title: "Não foi possível entrar",
        duration: 6000,
      },
    );

    parametros.delete("erro");
    urlFoiAlterada = true;
  }

  if (parametros.get("limite") === "true") {
    notificar(
      "warning",
      "Muitas tentativas. Aguarde um minuto antes de tentar novamente.",
      {
        title: "Acesso temporariamente limitado",
        duration: 7000,
      },
    );

    parametros.delete("limite");
    urlFoiAlterada = true;
  }

  if (parametros.get("cadastro") === "sucesso") {
    notificar(
      "success",
      "Sua conta foi criada com sucesso. Agora você já pode entrar.",
      {
        title: "Cadastro concluído",
        duration: 5500,
      },
    );

    parametros.delete("cadastro");
    urlFoiAlterada = true;
  }

  if (urlFoiAlterada) {
    limparParametrosDaUrl(parametros);
  }
}

/* =====================================================
   LIMPEZA DA URL
===================================================== */

function limparParametrosDaUrl(parametros) {
  const query = parametros.toString();

  const novaUrl =
    window.location.pathname +
    (query ? `?${query}` : "") +
    window.location.hash;

  window.history.replaceState({}, document.title, novaUrl);
}

/* =====================================================
   ESTADO DO BOTÃO DE LOGIN
===================================================== */

function alterarEstadoBotaoLogin(botao, carregando) {
  if (!botao) {
    return;
  }

  botao.disabled = carregando;

  if (carregando) {
    botao.innerHTML = `
      <span>Entrando...</span>
      <i class="fa-solid fa-spinner fa-spin"></i>
    `;

    return;
  }

  botao.innerHTML = `
    <span>Entrar</span>
    <i class="fa-solid fa-arrow-right"></i>
  `;
}
