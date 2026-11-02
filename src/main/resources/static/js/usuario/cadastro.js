/*
 * Cadastro local de usuários.
 * Valida o formulário no cliente, envia os dados com proteção CSRF, apresenta
 * o retorno da API e configura os controles auxiliares de senha e telefone.
 */
import { configurarBotoesSenha } from "../compartilhado/componentes/campo-senha.js";
import { requisicaoComCsrf } from "../compartilhado/api/csrf.js";
import { notificar } from "../compartilhado/componentes/toast.js";
import { destinoLoginDepoisDoCadastro } from "./regras/navegacao-portal.js";

document.addEventListener("DOMContentLoaded", () => {
  const formulario = document.querySelector("#registerForm");

  if (!formulario) {
    console.error("Formulário #registerForm não encontrado.");
    return;
  }

  formulario.addEventListener("submit", cadastrarUsuario);

  configurarBotoesSenha(formulario);
  configurarMascaraTelefone();
});

async function cadastrarUsuario(evento) {
  evento.preventDefault();

  const formulario = evento.currentTarget;
  const botao = formulario.querySelector(".submit-button");

  const nomeUsuario = document.querySelector("#name")?.value.trim();
  const email = document.querySelector("#email")?.value.trim();
  const telefone = document.querySelector("#phone")?.value.trim();
  const senha = document.querySelector("#password")?.value;
  const confirmarSenha = document.querySelector("#confirmPassword")?.value;

  if (!nomeUsuario || !email || !senha || !confirmarSenha) {
    exibirMensagem("Preencha todos os campos obrigatórios.", "erro");

    return;
  }

  if (senha.length < 8) {
    exibirMensagem("A senha deve possuir pelo menos 8 caracteres.", "erro");

    return;
  }

  if (senha !== confirmarSenha) {
    exibirMensagem("As senhas não coincidem.", "erro");

    return;
  }

  limparMensagemFormulario();

  const dados = {
    nomeUsuario,
    email,
    telefone: telefone || null,
    senha,
  };

  let cadastroConcluido = false;

  try {
    alterarEstadoBotao(botao, true);

    const resposta = await requisicaoComCsrf("/api/usuarios", {
      method: "POST",

      headers: {
        "Content-Type": "application/json",
        Accept: "application/json",
      },

      body: JSON.stringify(dados),
    });

    const corpo = await resposta.json().catch(() => null);

    if (!resposta.ok) {
      throw new Error(
        corpo?.mensagem ||
          `Não foi possível concluir o cadastro. Status: ${resposta.status}`,
      );
    }

    cadastroConcluido = true;

    notificar(
      "success",
      "Sua conta foi criada com sucesso. Você já pode fazer login.",
      {
        title: "Cadastro concluído",
        duration: 1800,
      },
    );

    setTimeout(() => {
      window.location.href = destinoLoginDepoisDoCadastro(
        window.location.search,
      );
    }, 1900);
  } catch (erro) {
    console.error("Erro ao cadastrar usuário:", erro);

    notificar(
      "error",
      erro.message || "Ocorreu um erro ao cadastrar o usuário.",
      {
        title: "Erro no cadastro",
        duration: 6000,
      },
    );
  } finally {

    if (!cadastroConcluido) {
      alterarEstadoBotao(botao, false);
    }
  }
}

/* =====================================================
   MÁSCARA DE TELEFONE
===================================================== */

function configurarMascaraTelefone() {
  const campoTelefone = document.querySelector("#phone");

  if (!campoTelefone) {
    return;
  }

  campoTelefone.addEventListener("input", () => {
    let valor = campoTelefone.value.replace(/\D/g, "");
    if (valor.length >= 12 && valor.startsWith("55")) {
      valor = valor.slice(2);
    }
    valor = valor.slice(0, 11);

    if (valor.length > 2) {
      valor = "(" + valor.substring(0, 2) + ") " + valor.substring(2);
    }

    if (valor.length > 10) {
      valor = valor.substring(0, 10) + "-" + valor.substring(10);
    }

    campoTelefone.value = valor;
  });
}

/* =====================================================
   ESTADO DO BOTÃO
===================================================== */

function alterarEstadoBotao(botao, carregando) {
  if (!botao) {
    return;
  }

  botao.disabled = carregando;

  botao.innerHTML = carregando
    ? `
        <span>Criando conta...</span>
        <i class="fa-solid fa-spinner fa-spin"></i>
      `
    : `
        <span>Criar conta</span>
        <i class="fa-solid fa-arrow-right"></i>
      `;
}

/* =====================================================
   MENSAGENS DE VALIDAÇÃO DO FORMULÁRIO
===================================================== */

function exibirMensagem(texto, tipo) {
  let mensagem = document.querySelector(".form-message");

  if (!mensagem) {
    mensagem = document.createElement("div");

    mensagem.classList.add("form-message");

    const formulario = document.querySelector("#registerForm");

    formulario?.prepend(mensagem);
  }

  mensagem.textContent = texto;

  mensagem.classList.remove("sucesso", "erro");

  mensagem.classList.add(tipo);
}

function limparMensagemFormulario() {
  const mensagem = document.querySelector(".form-message");

  mensagem?.remove();
}
