import assert from "node:assert/strict";
import test from "node:test";

import {
  formatarTipoObra,
  listarDetalhesEdicao,
  montarIdentificadorEdicao,
} from "../../main/resources/static/js/acervo/regras/regras-exibicao-acervo.js";

test("traduz os tipos do domínio para português", () => {
  assert.equal(formatarTipoObra("LIVRO"), "Livro");
  assert.equal(formatarTipoObra("revista"), "Revista");
});

test("identifica edição e volume sem inventar dados ausentes", () => {
  assert.equal(
    montarIdentificadorEdicao({ edicao: "7ª", volume: "2" }),
    "Edição: 7ª · Volume: 2",
  );
  assert.equal(montarIdentificadorEdicao({}), "");
});

test("oculta a caixa de edição quando todos os dados opcionais faltam", () => {
  assert.deepEqual(listarDetalhesEdicao({}), []);
  assert.deepEqual(
    listarDetalhesEdicao({ idioma: "Português", quantidadePaginas: 256 }),
    [
      { campo: "idioma", valor: "Português" },
      { campo: "paginas", valor: "256" },
    ],
  );
});
