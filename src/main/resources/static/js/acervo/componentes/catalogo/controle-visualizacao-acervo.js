import { normalizarModoVisualizacao } from "../../regras/regras-exibicao-acervo.js";

const CHAVE_VISUALIZACAO_ACERVO = "acervo:visualizacao";

function criarControleVisualizacaoAcervo({
  lista,
  botoes,
  aoAlterar = () => {},
  armazenamento = globalThis.localStorage,
}) {
  const controles = Array.from(botoes ?? []);

  function lerModoSalvo() {
    try {
      return normalizarModoVisualizacao(
        armazenamento?.getItem(CHAVE_VISUALIZACAO_ACERVO),
      );
    } catch {
      return "lista";
    }
  }

  function aplicar(modo, { persistir = true } = {}) {
    const modoSeguro = normalizarModoVisualizacao(modo);

    if (lista) lista.dataset.visualizacao = modoSeguro;

    controles.forEach((botao) => {
      const ativo = botao.dataset.visualizacao === modoSeguro;
      botao.classList.toggle("active", ativo);
      botao.setAttribute("aria-pressed", String(ativo));
    });

    if (persistir) {
      try {
        armazenamento?.setItem(CHAVE_VISUALIZACAO_ACERVO, modoSeguro);
      } catch {
        // Alguns navegadores bloqueiam o armazenamento em modo privado.
      }
    }

    aoAlterar(modoSeguro);
  }

  controles.forEach((botao) => {
    botao.addEventListener("click", () => aplicar(botao.dataset.visualizacao));
  });

  aplicar(lerModoSalvo(), { persistir: false });

  return { aplicar };
}

export { criarControleVisualizacaoAcervo };
