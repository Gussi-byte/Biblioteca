import assert from "node:assert/strict";
import test, { beforeEach, afterEach } from "node:test";
import { criarListaObrasAcervo } from "../../../main/resources/static/js/acervo/componentes/catalogo/lista-obras-acervo.js";
let original;
beforeEach(() => { original = Object.getOwnPropertyDescriptor(globalThis, "requestAnimationFrame"); globalThis.requestAnimationFrame = () => 0; });
afterEach(() => { if (original) Object.defineProperty(globalThis, "requestAnimationFrame", original); else delete globalThis.requestAnimationFrame; });

function painel() {
  const eventos = new Map(), chamadas = [];
  let html = "";
  const lista = {
    get innerHTML() { return html; }, set innerHTML(valor) { html = valor; },
    insertAdjacentHTML: (_, valor) => { html += valor; },
    querySelectorAll: () => [], addEventListener: (nome, callback) => eventos.set(nome, callback),
  };
  const painel = criarListaObrasAcervo({ elementoLista: lista, elementoContador: {},
    aoReservar: id => chamadas.push(["reservar", id]), aoCancelar: id => chamadas.push(["cancelar", id]) });
  return { painel, lista, eventos, chamadas };
}
const base = { id: 10, titulo: "Livro", autor: "Autora", capa: "/img/livro.png", status: "DISPONIVEL", tipo: "Livro", categorias: [] };

test("card mostra cancelamento pessoal antes de reservar e mantém Detalhes", () => {
  const t = painel();
  t.painel.renderizar([{ ...base, reservadaPeloUsuario: true, reservaDoUsuario: { id: 21, status: "PENDENTE", podeCancelar: true } }]);
  assert.match(t.lista.innerHTML, /button-cancel-reservation/);
  assert.match(t.lista.innerHTML, /Cancelar reserva/);
  assert.match(t.lista.innerHTML, /button-details/);
  assert.doesNotMatch(t.lista.innerHTML, /class="button-reserve"/);
});

test("negação e estado desconhecido não recebem botão destrutivo ativo", () => {
  const t = painel();
  t.painel.renderizar([{ ...base, reservasConhecidas: false }]);
  assert.match(t.lista.innerHTML, /Verificar reserva/);
  assert.match(t.lista.innerHTML, /disabled aria-disabled="true"/);
  assert.doesNotMatch(t.lista.innerHTML, /button-cancel-reservation/);
});

test("texto de obra é escapado e o evento de cancelamento identifica somente a obra", async () => {
  const t = painel();
  t.painel.renderizar([{ ...base, titulo: '<img src=x onerror=alert(1)>', descricao: '<script>teste</script>' }]);
  assert.doesNotMatch(t.lista.innerHTML, /<script>|<img src=x/);
  assert.match(t.lista.innerHTML, /&lt;img/);
  const botao = { disabled: false, dataset: { obraId: "10" } };
  await t.eventos.get("click")({ target: { closest: seletor => seletor === ".button-cancel-reservation" ? botao : null } });
  assert.deepEqual(t.chamadas, [["cancelar", "10"]]);
  botao.disabled = true;
  await t.eventos.get("click")({ target: { closest: seletor => seletor === ".button-cancel-reservation" ? botao : null } });
  assert.equal(t.chamadas.length, 1);
});

test("pagina remota usa total global, numeração e navegação sem recortar os itens novamente", () => {
  const eventos = {}, mudancas = [];
  const elemento = nome => ({ disabled: false, value: "12", innerHTML: "", textContent: "",
    addEventListener: (evento, callback) => { eventos[nome + evento] = callback; },
    insertAdjacentHTML: () => {} });
  const lista = elemento("lista"), contador = elemento("contador");
  const anterior = elemento("anterior"), proximo = elemento("proximo"), paginas = elemento("paginas"), seletor = elemento("seletor");
  lista.querySelectorAll = () => [];
  lista.insertAdjacentHTML = (_, html) => { lista.innerHTML += html; };
  const controle = criarListaObrasAcervo({
    elementoLista: lista, elementoContador: contador, seletorItensPorPagina: seletor,
    paginacao: elemento("nav"), paginas, botaoAnterior: anterior, botaoProximo: proximo, resumoPaginacao: elemento("resumo"),
    aoMudarPagina: pagina => mudancas.push(["pagina", pagina]), aoMudarTamanho: valor => mudancas.push(["tamanho", valor]),
  });
  controle.renderizar([{ ...base }, { ...base, id: 11 }], { pagina: 2, tamanho: 12, totalItens: 100, totalPaginas: 9 });
  assert.equal((lista.innerHTML.match(/class="book-card"/g) || []).length, 2);
  assert.match(lista.innerHTML, /result-number">25/);
  assert.match(lista.innerHTML, /result-number">26/);
  assert.match(contador.textContent, /^100 resultados/);
  eventos.proximoclick();
  eventos.anteriorclick();
  assert.deepEqual(mudancas, [["pagina", 3], ["pagina", 1]]);
  controle.definirCarregando(true);
  eventos.proximoclick();
  assert.equal(mudancas.length, 2);
  seletor.value = "24"; eventos.seletorchange();
  assert.deepEqual(mudancas.at(-1), ["tamanho", 24]);
});
