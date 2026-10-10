/*
 * Comportamento compartilhado dos controles de exibição de senha.
 * Cada botão informa o campo pelo atributo data-target; quando ele não existe,
 * o campo imediatamente associado pode ser fornecido de forma explícita.
 */
function configurarBotaoSenha(botao, campoInformado = null) {
  if (!botao) return;

  const idCampo = botao.dataset.target;
  const campo = campoInformado
    ?? (idCampo ? document.getElementById(idCampo) : null);
  const icone = botao.querySelector("i");

  if (!campo || !icone) return;

  botao.addEventListener("click", () => {
    const estavaOculto = campo.type === "password";

    campo.type = estavaOculto ? "text" : "password";
    icone.classList.toggle("fa-eye", !estavaOculto);
    icone.classList.toggle("fa-eye-slash", estavaOculto);
    botao.setAttribute(
      "aria-label",
      estavaOculto ? "Ocultar senha" : "Mostrar senha",
    );
  });
}

function configurarBotoesSenha(raiz = document) {
  raiz.querySelectorAll(".password-toggle").forEach((botao) => {
    configurarBotaoSenha(botao);
  });
}

export { configurarBotaoSenha, configurarBotoesSenha };
