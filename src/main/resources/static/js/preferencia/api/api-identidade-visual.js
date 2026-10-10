import { lerRespostaHttp } from "../../compartilhado/api/http.js";
import { requisicaoComCsrf } from "../../compartilhado/api/csrf.js";
import { criarConfiguracaoIdentidade } from "../regras/regras-identidade-visual.js";

const ENDPOINT_IDENTIDADE_VISUAL = "/api/preferencias/identidade";

async function obterArquivoRecortado(imagem) {
  const resposta = await fetch(imagem.src);
  if (!resposta.ok) {
    throw new Error("Não foi possível preparar uma imagem");
  }

  return resposta.blob();
}

async function salvarIdentidadeVisual(tema, imagens) {
  const dados = new FormData();
  const configuracao = criarConfiguracaoIdentidade(tema, imagens);

  dados.append(
    "configuracao",
    new Blob([JSON.stringify(configuracao)], { type: "application/json" }),
  );

  for (const imagem of imagens) {
    if (!imagem.croppedObjectUrl) continue;
    const arquivo = await obterArquivoRecortado(imagem);
    dados.append(`arquivo_${imagem.id}`, arquivo, `${imagem.id}.png`);
  }

  const resposta = await requisicaoComCsrf(ENDPOINT_IDENTIDADE_VISUAL, {
    method: "PUT",
    body: dados,
  });

  return lerRespostaHttp(resposta, {
    mensagemPadrao: "Não foi possível salvar a identidade visual",
  });
}

export { salvarIdentidadeVisual };
