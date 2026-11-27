import { obterOrientacoesSuporte } from "../regras/orientacoes.js";

/** Atualiza somente as dicas, sem mover o foco nem deixar uma seleção antiga reaparecer. */
export function iniciarOrientacoesSuporte(raiz = document) {
  const assunto = raiz.querySelector("#support-subject");
  const conteudo = raiz.querySelector("[data-support-guidance]");
  if (!assunto || !conteudo || conteudo.dataset.ready) return;
  const introducao = conteudo.querySelector("[data-support-guidance-intro]");
  const lista = conteudo.querySelector("[data-support-guidance-list]");
  if (!introducao || !lista) return;
  conteudo.dataset.ready = "true";
  const documento = conteudo.ownerDocument;
  const janela = documento.defaultView;
  let versao = 0;
  let animacao;

  function exibir(dicas) {
    introducao.textContent = dicas.introducao;
    const itens = dicas.passos.map(([titulo, descricao], indice) => {
      const item = documento.createElement("li");
      const numero = documento.createElement("span");
      numero.textContent = String(indice + 1).padStart(2, "0");
      const texto = documento.createElement("div");
      const destaque = documento.createElement("strong");
      destaque.textContent = titulo;
      const explicacao = documento.createElement("p");
      explicacao.textContent = descricao;
      texto.append(destaque, explicacao);
      item.append(numero, texto);
      return item;
    });
    lista.replaceChildren(...itens);
  }

  async function atualizar(comAnimacao) {
    const atual = ++versao;
    animacao?.cancel();
    const dicas = obterOrientacoesSuporte(assunto.value);
    if (!dicas) return;
    const reduzirMovimento = janela?.matchMedia?.("(prefers-reduced-motion: reduce)").matches;
    if (!comAnimacao || reduzirMovimento || typeof conteudo.animate !== "function") {
      exibir(dicas);
      return;
    }
    animacao = conteudo.animate([{ opacity: 1 }, { opacity: 0 }], {
      duration: 100, easing: "ease-out", fill: "forwards"
    });
    await animacao.finished.catch(() => {});
    if (atual !== versao) return;
    animacao.cancel();
    exibir(dicas);
    animacao = conteudo.animate(
      [{ opacity: 0, transform: "translateY(4px)" }, { opacity: 1, transform: "translateY(0)" }],
      { duration: 220, easing: "ease-out" }
    );
    await animacao.finished.catch(() => {});
    if (atual === versao) animacao = undefined;
  }

  assunto.addEventListener("change", () => { void atualizar(true); });
  void atualizar(false);
}
