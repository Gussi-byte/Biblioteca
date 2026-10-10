import { lerRespostaHttp } from "../../compartilhado/api/http.js";
import { requisicaoComCsrf } from "../../compartilhado/api/csrf.js";

const ENDPOINT_OBRAS = "/api/obras";

async function buscarObra(id) {
  const resposta = await fetch(`${ENDPOINT_OBRAS}/${id}`, {
    headers: { Accept: "application/json" },
  });

  return lerRespostaHttp(resposta, {
    mensagemPadrao: `Falha ao buscar obra. Código: ${resposta.status}`,
  });
}

async function atualizarObra(id, dados) {
  const resposta = await requisicaoComCsrf(`${ENDPOINT_OBRAS}/${id}`, {
    method: "PUT",
    body: dados,
  });

  return lerRespostaHttp(resposta, {
    mensagemPadrao: `Falha ao atualizar obra. Código: ${resposta.status}`,
  });
}

async function excluirObra(id) {
  const resposta = await requisicaoComCsrf(`${ENDPOINT_OBRAS}/${id}`, {
    method: "DELETE",
  });

  return lerRespostaHttp(resposta, {
    mensagemPadrao: `Falha ao excluir obra. Código: ${resposta.status}`,
  });
}

export { atualizarObra, buscarObra, excluirObra };
