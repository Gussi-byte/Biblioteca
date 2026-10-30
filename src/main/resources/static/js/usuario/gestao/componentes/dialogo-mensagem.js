import { notificar } from "../../../compartilhado/componentes/toast.js";
import { enviarMensagemUsuario } from "../api/api-gestao-usuarios.js";
import { preencherAvatar } from "./apresentacao-usuario.js";

function criarDialogoMensagem({
  dialogo,
  formulario,
  fechar,
  cancelar,
  enviar,
  texto,
  contador,
  nome,
  email,
  avatar,
}) {
  let destinatario = null;

  function atualizarContador() {
    contador.textContent = `${texto.value.length}/240`;
  }

  function encerrar() {
    if (dialogo.open) dialogo.close();
  }

  function abrir(usuario) {
    destinatario = usuario;
    nome.textContent = usuario.nomeUsuario;
    email.textContent = usuario.email;
    preencherAvatar(avatar, usuario);
    formulario.reset();
    atualizarContador();
    dialogo.showModal();
    texto.focus();
  }

  async function submeter(evento) {
    evento.preventDefault();
    if (!destinatario) return;
    const mensagem = texto.value.trim();
    if (!mensagem) {
      notificar("warning", "Escreva uma mensagem antes de enviar.", {
        title: "Mensagem vazia",
      });
      texto.focus();
      return;
    }

    enviar.disabled = true;
    try {
      await enviarMensagemUsuario(destinatario.id, mensagem);
      encerrar();
      notificar("success", "A mensagem já está na central de notificações do usuário.", {
        title: "Mensagem enviada",
      });
    } catch (erro) {
      notificar("error", erro.message, { title: "Mensagem não enviada" });
    } finally {
      enviar.disabled = false;
    }
  }

  fechar.addEventListener("click", encerrar);
  cancelar.addEventListener("click", encerrar);
  texto.addEventListener("input", atualizarContador);
  formulario.addEventListener("submit", submeter);
  dialogo.addEventListener("close", () => {
    destinatario = null;
    formulario.reset();
    atualizarContador();
  });

  return Object.freeze({ abrir });
}

export { criarDialogoMensagem };
