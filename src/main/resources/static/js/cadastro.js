document.addEventListener("DOMContentLoaded", () => {
  const formulario = document.querySelector("#registerForm");

  if (!formulario) {
    console.error("Formulário #registerForm não encontrado.");
    return;
  }

  formulario.addEventListener("submit", cadastrarUsuario);

  configurarBotoesDeSenha();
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

  if (!nomeUsuario || !email || !telefone || !senha || !confirmarSenha) {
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

  const dados = {
    nomeUsuario,
    email,
    telefone,
    senha,
  };

  let cadastroConcluido = false;

  try {
    alterarEstadoBotao(botao, true);

    const csrfToken = document
      .querySelector('meta[name="_csrf"]')
      ?.getAttribute("content");

    const csrfHeader = document
      .querySelector('meta[name="_csrf_header"]')
      ?.getAttribute("content");

    const headers = {
      "Content-Type": "application/json",
      Accept: "application/json",
    };

    if (csrfToken && csrfHeader) {
      headers[csrfHeader] = csrfToken;
    }

    const resposta = await fetch("/api/usuarios", {
      method: "POST",
      headers,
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

    exibirMensagem("Conta criada com sucesso.", "sucesso");

    setTimeout(() => {
      window.location.href = "/login";
    }, 1000);
  } catch (erro) {
    console.error("Erro ao cadastrar usuário:", erro);

    exibirMensagem(
      erro.message || "Ocorreu um erro ao cadastrar o usuário.",
      "erro",
    );
  } finally {
    if (!cadastroConcluido) {
      alterarEstadoBotao(botao, false);
    }
  }
}

function configurarBotoesDeSenha() {
  const botoes = document.querySelectorAll(".password-toggle");

  botoes.forEach((botao) => {
    botao.addEventListener("click", () => {
      const targetId = botao.dataset.target;
      const campo = document.querySelector(`#${targetId}`);
      const icone = botao.querySelector("i");

      if (!campo || !icone) {
        return;
      }

      const estaVisivel = campo.type === "text";

      campo.type = estaVisivel ? "password" : "text";

      icone.classList.toggle("fa-eye", estaVisivel);
      icone.classList.toggle("fa-eye-slash", !estaVisivel);

      botao.setAttribute(
        "aria-label",
        estaVisivel ? "Mostrar senha" : "Ocultar senha",
      );
    });
  });
}

function configurarMascaraTelefone() {
  const campoTelefone = document.querySelector("#phone");

  if (!campoTelefone) {
    return;
  }

  campoTelefone.addEventListener("input", () => {
    let valor = campoTelefone.value.replace(/\D/g, "").slice(0, 11);

    if (valor.length > 2) {
      valor = "(" + valor.substring(0, 2) + ") " + valor.substring(2);
    }

    if (valor.length > 10) {
      valor = valor.substring(0, 10) + "-" + valor.substring(10);
    }

    campoTelefone.value = valor;
  });
}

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
