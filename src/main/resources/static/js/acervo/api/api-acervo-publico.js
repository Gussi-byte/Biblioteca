import { lerRespostaHttp } from "../../compartilhado/api/http.js";

const ENDPOINT_ACERVO = "/api/acervo";

async function listarObrasDoAcervo() {
  const resposta = await fetch(ENDPOINT_ACERVO, {
    headers: { Accept: "application/json" },
  });

  return lerRespostaHttp(resposta, {
    mensagemPadrao: "Não foi possível carregar o acervo.",
  });
}

async function buscarObraDoAcervo(id) {
  const resposta = await fetch(`${ENDPOINT_ACERVO}/${id}`, {
    headers: { Accept: "application/json" },
  });

  return lerRespostaHttp(resposta, {
    mensagemPadrao:
      resposta.status === 404
        ? "Obra não encontrada."
        : "Não foi possível carregar os detalhes da obra.",
  });
}

export { buscarObraDoAcervo, listarObrasDoAcervo };
