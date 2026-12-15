import assert from "node:assert/strict";
import test from "node:test";
import { iniciarPainelObras } from "../../../main/resources/static/js/acervo/componentes/painel-obras.js";

function preparar() {
  const elementos = {};
  for (const id of ["formBuscaRepositorio", "campoFiltroInput", "campoBusca", "botaoCampoFiltro", "campoFiltroTexto"]) {
    elementos[id] = { value: "", eventos: {}, addEventListener(tipo, acao) { this.eventos[tipo] = acao; } };
  }
  elementos.campoFiltroInput.value = "data";
  let envios = 0, timer;
  elementos.formBuscaRepositorio.requestSubmit = () => envios++;
  iniciarPainelObras({ getElementById: id => elementos[id] }, {
    setTimeout(fn) { timer = fn; return 1; }, clearTimeout() { timer = undefined; },
  });
  return { elementos, envios: () => envios, executar: () => timer?.() };
}

test("busca faz uma navegação debounced ao servidor e não examina cards locais", () => {
  const t = preparar(), campo = t.elementos.campoBusca;
  assert.equal(t.elementos.campoFiltroTexto.textContent, "Data");
  campo.value = "2001"; campo.eventos.input(); campo.value = "2024"; campo.eventos.input();
  assert.equal(t.envios(), 0); t.executar(); assert.equal(t.envios(), 1);
});

test("troca do campo preserva o termo e a escolha usada na nova consulta", () => {
  const t = preparar(); t.elementos.campoBusca.value = "História";
  t.elementos.botaoCampoFiltro.eventos.click();
  assert.equal(t.elementos.campoFiltroInput.value, "tag");
  assert.equal(t.elementos.campoFiltroTexto.textContent, "Tag");
  assert.equal(t.envios(), 1);
});
