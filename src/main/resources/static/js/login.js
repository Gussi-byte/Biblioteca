"use strict";

/*
 * Comportamento da tela de login.
 * Controla a visibilidade da senha, traduz parâmetros de retorno em feedback
 * para o usuário e bloqueia o botão enquanto o Spring processa o formulário.
 */

document.addEventListener("DOMContentLoaded", () => {
  const formulario = document.querySelector(".login-form");

  const passwordInput = document.getElementById("password");

  const passwordToggle = document.getElementById("passwordToggle");

  const botaoEntrar = formulario?.querySelector(".submit-button");

  configurarVisualizacaoSenha(passwordInput, passwordToggle);

  exibirFeedbackLogin();

  formulario?.addEventListener("submit", () => {
    alterarEstadoBotaoLogin(botaoEntrar, true);
  });
});

/* =====================================================
   MOSTRAR / OCULTAR SENHA
===================================================== */

function configurarVisualizacaoSenha(passwordInput, passwordToggle) {
  if (!passwordInput || !passwordToggle) {
    return;
  }

  const passwordIcon = passwordToggle.querySelector("i");

  if (!passwordIcon) {
    return;
  }

  passwordToggle.addEventListener("click", () => {
    const isHidden = passwordInput.type === "password";

    passwordInput.type = isHidden ? "text" : "password";

    passwordIcon.classList.toggle("fa-eye", !isHidden);

    passwordIcon.classList.toggle("fa-eye-slash", isHidden);

    passwordToggle.setAttribute(
      "aria-label",
      isHidden ? "Ocultar senha" : "Mostrar senha",
    );
  });
}

/* =====================================================
   FEEDBACK DO LOGIN
===================================================== */

function exibirFeedbackLogin() {
  const parametros = new URLSearchParams(window.location.search);

  let urlFoiAlterada = false;
  
  if (parametros.get("erro") === "true") {
    notificarLogin(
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

  if (parametros.get("cadastro") === "sucesso") {
    notificarLogin(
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
   TOAST
===================================================== */

function notificarLogin(tipo, mensagem, opcoes = {}) {
  if (window.toast && typeof window.toast[tipo] === "function") {
    window.toast[tipo](mensagem, opcoes);

    return;
  }

  console.warn(`[login] Toast "${tipo}" não disponível:`, mensagem);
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
