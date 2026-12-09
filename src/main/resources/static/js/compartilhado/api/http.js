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
    exigirJson = false,
  } = opcoes;
  const tipoConteudo = resposta.headers.get("content-type") || "";
  const texto = resposta.status === 204 ? "" : await resposta.text();
  let corpo = texto;
  const ehJson = tipoConteudo.includes("application/json") || tipoConteudo.includes("+json");
  let jsonValido = false;

  if (texto && ehJson) {
    try {
      corpo = JSON.parse(texto);
      jsonValido = true;
    } catch {
      corpo = texto;
    }
  }

  const redirecionadoParaLogin = resposta.redirected
    && new URL(resposta.url, window.location.origin).pathname === "/login";

  if (
    redirecionadoParaLogin || (redirecionarParaLogin && resposta.status === 401)
  ) {
    if (redirecionarParaLogin) window.location.assign("/login");
    throw new Error("Sessão expirada.");
  }

  if (!resposta.ok) {
    // No modo estrito, texto bruto e JSON fora do contrato não viram mensagens de erro.
    const objetoJson = jsonValido && corpo && typeof corpo === "object" && !Array.isArray(corpo);
    throw new Error(resolverMensagemErro(
      resposta.status,
      exigirJson && !objetoJson ? null : corpo,
      mensagemPadrao,
      mensagemAcessoNegado,
    ));
  }

  if (exigirJson && (!ehJson || !jsonValido)) {
    throw new Error("O servidor retornou uma resposta inesperada. Atualize a página e tente novamente.");
  }
  return corpo;
}

export { lerRespostaHttp, resolverMensagemErro };
