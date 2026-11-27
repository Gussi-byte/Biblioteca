import test from "node:test";
import assert from "node:assert/strict";
import { iniciarOrientacoesSuporte } from "../../../../main/resources/static/js/portal/suporte/componentes/orientacoes.js";

// DOM mínimo: verifica a troca de conteúdo; o layout e a animação real são inspecionados no navegador.
function ambiente({ assunto = "", reduzir = true } = {}) {
  let trocar;
  const animacoes = [];
  const documento = {
    defaultView: { matchMedia: () => ({ matches: reduzir }) },
    createElement: () => ({
      textContent: "", filhos: [],
      append(...filhos) { this.filhos.push(...filhos); }
    })
  };
  const intro = { textContent: "Orientações iniciais" };
  const lista = { filhos: [], replaceChildren(...filhos) { this.filhos = filhos; } };
  const campo = { value: assunto, addEventListener(_nome, funcao) { trocar = funcao; } };
  const conteudo = {
    dataset: {}, ownerDocument: documento,
    querySelector: seletor => seletor.includes("intro") ? intro : lista,
    animate() {
      let concluir, rejeitar;
      const animacao = {
        finished: new Promise((resolve, reject) => { concluir = resolve; rejeitar = reject; }),
        cancel() { rejeitar(new Error("Cancelada")); },
        concluir() { concluir(); }
      };
      animacoes.push(animacao);
      return animacao;
    }
  };
  const raiz = { querySelector: seletor => seletor === "#support-subject" ? campo : conteudo };
  return { raiz, intro, lista, animacoes, trocar(valor) { campo.value = valor; trocar(); } };
}

test("sem assunto, as orientações iniciais permanecem disponíveis", () => {
  const tela = ambiente();
  iniciarOrientacoesSuporte(tela.raiz);
  assert.equal(tela.intro.textContent, "Orientações iniciais");
  assert.equal(tela.animacoes.length, 0);
});

test("cada assunto entrega cinco dicas específicas sem animação quando há movimento reduzido", () => {
  const tela = ambiente({ assunto: "DUVIDA" });
  iniciarOrientacoesSuporte(tela.raiz);
  for (const [assunto, trecho] of [
    ["DUVIDA", "Explique sua dúvida"],
    ["PROBLEMA", "Diga o que aconteceu"],
    ["SUGESTAO", "Apresente sua ideia"],
    ["OUTRO", "Resuma o assunto"]
  ]) {
    tela.trocar(assunto);
    assert.equal(tela.lista.filhos.length, 5);
    assert.equal(tela.lista.filhos[0].filhos[1].filhos[0].textContent, trecho);
  }
  assert.equal(tela.animacoes.length, 0);
});

test("trocas rápidas não deixam uma orientação antiga substituir a seleção mais recente", async () => {
  const tela = ambiente({ reduzir: false });
  iniciarOrientacoesSuporte(tela.raiz);
  tela.trocar("PROBLEMA");
  tela.trocar("SUGESTAO");
  tela.animacoes[1].concluir();
  await new Promise(resolve => setImmediate(resolve));
  assert.equal(tela.lista.filhos[0].filhos[1].filhos[0].textContent, "Apresente sua ideia");
  tela.animacoes[2].concluir();
});
