function extrairMensagemErro(corpo) {
  if (!corpo || typeof corpo !== "object") return corpo;

  return corpo.mensagem || corpo.detail || corpo.message || corpo.error;
}

function resolverMensagemErro(
  status,
  corpo,
  mensagemPadrao,
  mensagemAcessoNegado,
) {
  const mensagemRecebida = extrairMensagemErro(corpo);
  const acessoNegadoGenerico = status === 403
    && (!mensagemRecebida
      || /^(forbidden|acesso negado)$/i.test(String(mensagemRecebida).trim()));

  if (acessoNegadoGenerico) {
    return mensagemAcessoNegado
      || "Seu acesso atual não permite realizar esta ação.";
  }

  return mensagemRecebida || mensagemPadrao;
}

async function lerRespostaHttp(resposta, opcoes = {}) {
  const {
    mensagemPadrao = `Não foi possível concluir a operação. HTTP ${resposta.status}`,
    mensagemAcessoNegado,
    redirecionarParaLogin = false,
  } = opcoes;
  const tipoConteudo = resposta.headers.get("content-type") || "";
  const texto = resposta.status === 204 ? "" : await resposta.text();
  let corpo = texto;

  if (texto && (tipoConteudo.includes("application/json") || tipoConteudo.includes("+json"))) {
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
    throw new Error(resolverMensagemErro(
      resposta.status,
      corpo,
      mensagemPadrao,
      mensagemAcessoNegado,
    ));
  }

  return corpo;
}

export { lerRespostaHttp, resolverMensagemErro };
