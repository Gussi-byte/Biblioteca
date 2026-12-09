import { notificar } from "../../../compartilhado/componentes/toast.js";
import { enviarMensagemUsuario } from "../api/api-gestao-usuarios.js";
import { preencherAvatar } from "./apresentacao-usuario.js";

/** Coordena o diálogo e o estado do envio; o transporte continua na API da feature. */
function criarDialogoMensagem({
  dialogo, formulario, fechar, cancelar, enviar, texto, contador, nome, email, avatar, aviso,
}) {
  let destinatario = null;
  let enviando = false;
  let revisao = 0;
  function atualizarContador() { contador.textContent = texto.value.length + "/240"; }
  function limparAviso() { aviso.textContent = ""; aviso.hidden = true; }
  function mostrarErro(mensagem) {
    // O diálogo está na camada superior do navegador; o erro precisa ficar dentro dele.
    aviso.textContent = mensagem;
    aviso.hidden = false;
  }
  function encerrar() { if (dialogo.open) dialogo.close(); }
  function abrir(usuario) {
    revisao++;
    destinatario = usuario;
    nome.textContent = usuario.nomeUsuario;
    email.textContent = usuario.email;
    preencherAvatar(avatar, usuario);
    formulario.reset();
    limparAviso();
    atualizarContador();
    enviar.disabled = enviando;
    dialogo.showModal();
    texto.focus();
  }
  async function submeter(evento) {
    evento.preventDefault();
    if (!destinatario || enviando) return;
    const mensagem = texto.value.trim();
    if (!mensagem || mensagem.length > 240) {
      mostrarErro(!mensagem ? "Escreva uma mensagem antes de enviar."
        : "A mensagem deve ter no máximo 240 caracteres.");
      texto.focus();
      return;
    }
    const abertura = revisao;
    const alvo = destinatario;
    enviando = true;
    enviar.disabled = true;
    enviar.setAttribute("aria-busy", "true");
    limparAviso();
    try {
      await enviarMensagemUsuario(alvo.id, mensagem);
      // Uma resposta antiga não pode fechar nem limpar uma janela aberta depois.
      if (!dialogo.open || abertura !== revisao) return;
      encerrar();
      notificar("success", "A mensagem já está na central de notificações do usuário.", {
        title: "Mensagem enviada",
      });
    } catch (erro) {
      if (!dialogo.open || abertura !== revisao) return;
      mostrarErro(erro.name === "TimeoutError"
        ? "O servidor demorou para responder. Não foi possível confirmar o envio; não há reenvio automático."
        : erro.message || "Não foi possível confirmar o envio. Tente novamente mais tarde.");
    } finally {
      enviando = false;
      enviar.disabled = false;
      enviar.removeAttribute("aria-busy");
    }
  }
  fechar.addEventListener("click", encerrar);
  cancelar.addEventListener("click", encerrar);
  texto.addEventListener("input", atualizarContador);
  formulario.addEventListener("submit", submeter);
  dialogo.addEventListener("close", () => {
    if (dialogo.open) return;
    revisao++;
    destinatario = null;
    formulario.reset();
    limparAviso();
    atualizarContador();
  });
  return Object.freeze({ abrir });
}
export { criarDialogoMensagem };
