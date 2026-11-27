import { requisicaoComCsrf } from "../../../compartilhado/api/csrf.js";
import { lerRespostaHttp } from "../../../compartilhado/api/http.js";

/** Sem retry automático: uma resposta perdida não deve gerar outro e-mail. */
export async function enviarMensagemSuporte(dados) {
  const resposta = await requisicaoComCsrf("/api/portal/suporte", {
    method: "POST",
    headers: { "Content-Type": "application/json", Accept: "application/json" },
    body: JSON.stringify(dados),
    signal: AbortSignal.timeout(20000),
  });
  const resultado = await lerRespostaHttp(resposta, {
    mensagemPadrao: "Não foi possível enviar sua mensagem agora.",
    mensagemAcessoNegado: "Atualize a página antes de enviar sua mensagem novamente.",
  });
  if (!resultado || typeof resultado.protocolo !== "string" || typeof resultado.mensagem !== "string") {
    throw new Error("Não foi possível confirmar o envio. Sua mensagem foi mantida no formulário.");
  }
  return resultado;
}
