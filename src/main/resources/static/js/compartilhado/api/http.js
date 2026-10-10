function extrairMensagemErro(corpo) {
  if (!corpo || typeof corpo !== "object") return corpo;

  return corpo.mensagem || corpo.message || corpo.error;
}

async function lerRespostaHttp(resposta, opcoes = {}) {
  const {
    mensagemPadrao = `Não foi possível concluir a operação. HTTP ${resposta.status}`,
    redirecionarParaLogin = false,
  } = opcoes;
  const tipoConteudo = resposta.headers.get("content-type") || "";
  const texto = resposta.status === 204 ? "" : await resposta.text();
  let corpo = texto;

  if (texto && tipoConteudo.includes("application/json")) {
    try {
      corpo = JSON.parse(texto);
    } catch {
      corpo = texto;
    }
  }

  const redirecionadoParaLogin = resposta.redirected
    && new URL(resposta.url, window.location.origin).pathname === "/login";

  if (
    redirecionarParaLogin
    && (resposta.status === 401 || redirecionadoParaLogin)
  ) {
    window.location.assign("/login");
    throw new Error("Sessão expirada.");
  }

  if (!resposta.ok) {
    throw new Error(extrairMensagemErro(corpo) || mensagemPadrao);
  }

  return corpo;
}

export { lerRespostaHttp };
