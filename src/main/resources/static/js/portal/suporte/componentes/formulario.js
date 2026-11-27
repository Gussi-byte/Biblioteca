import { enviarMensagemSuporte } from "../api/envio.js";

/** Preserva os campos em falhas e impede envio duplicado por cliques rápidos. */
export function iniciarFormularioSuporte(formulario, enviar = enviarMensagemSuporte) {
  if (!formulario || formulario.dataset.supportReady) return;
  formulario.dataset.supportReady = "true";
  const mensagem = formulario.elements.namedItem("mensagem");
  const contador = formulario.querySelector("[data-support-count]");
  const botao = formulario.querySelector('[type="submit"]');
  const rotulo = formulario.querySelector("[data-support-submit-label]");
  const retorno = formulario.querySelector("[data-support-result]");
  let enviando = false;
  botao.disabled = formulario.dataset.supportEnabled !== "true";

  function validarMensagem() {
    const tamanho = mensagem.value.trim().length;
    mensagem.setCustomValidity(tamanho > 0 && tamanho < mensagem.minLength
      ? "Escreva pelo menos " + mensagem.minLength + " caracteres, sem contar espaços nas bordas." : "");
    contador.textContent = String(tamanho);
  }
  mensagem.addEventListener("input", validarMensagem);
  formulario.addEventListener("submit", async (evento) => {
    evento.preventDefault();
    validarMensagem();
    if (enviando || formulario.dataset.supportEnabled !== "true" || !formulario.reportValidity()) return;
    const dados = Object.fromEntries(["nome", "email", "telefone", "assunto", "mensagem"]
      .map(nome => [nome, formulario.elements.namedItem(nome).value.trim()]));
    enviando = true;
    botao.disabled = true;
    formulario.setAttribute("aria-busy", "true");
    rotulo.textContent = "Enviando…";
    retorno.hidden = true;
    try {
      const resposta = await enviar(dados);
      retorno.textContent = resposta.mensagem + " Protocolo: " + resposta.protocolo;
      retorno.dataset.state = "success";
      mensagem.value = "";
      contador.textContent = "0";
    } catch (erro) {
      retorno.textContent = erro.name === "TimeoutError" || erro.name === "AbortError"
        ? "O envio demorou mais que o esperado. Sua mensagem foi mantida; não recebemos a confirmação."
        : erro.message || "Não foi possível confirmar o envio. Tente mais tarde.";
      retorno.dataset.state = "error";
    } finally {
      enviando = false;
      botao.disabled = false;
      formulario.removeAttribute("aria-busy");
      rotulo.textContent = "Enviar mensagem";
      retorno.hidden = false;
      retorno.focus();
    }
  });
}
