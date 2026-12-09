import { requisicaoComCsrf } from "../../compartilhado/api/csrf.js";
import { lerRespostaHttp } from "../../compartilhado/api/http.js";

/** Confirma a criação pela resposta da API; não repete automaticamente um envio ambíguo. */
export async function cadastrarConta(dados) {
  const sinal = AbortSignal.timeout(20000);
  try {
    const resposta = await requisicaoComCsrf("/api/usuarios", {
      method: "POST",
      headers: { "Content-Type": "application/json", Accept: "application/json" },
      signal: sinal,
      body: JSON.stringify(dados),
    });
    const conta = await lerRespostaHttp(resposta, {
      exigirJson: true,
      mensagemPadrao: "Não foi possível concluir o cadastro. Tente novamente mais tarde.",
    });
    if (resposta.status !== 201 || !Number.isSafeInteger(conta?.id) || conta.id <= 0) {
      throw new Error("O servidor não confirmou a criação da conta. Atualize a página e tente novamente.");
    }
    return conta;
  } catch (erro) {
    if (sinal.aborted || erro?.name === "TimeoutError") {
      throw new Error("Não foi possível confirmar o cadastro a tempo. Verifique se consegue entrar antes de tentar novamente.");
    }
    throw erro;
  }
}
