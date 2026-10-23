import assert from "node:assert/strict";
import test from "node:test";

import {
  formatarTipoObra,
  listarDadosPrincipais,
  listarDetalhesEdicao,
  montarIdentificadorEdicao,
} from "../../main/resources/static/js/acervo/regras/regras-exibicao-acervo.js";

test("traduz os tipos do domínio para português", () => {
  assert.equal(formatarTipoObra("LIVRO"), "Livro");
  assert.equal(formatarTipoObra("revista"), "Revista");
});

test("identifica edição e volume sem inventar dados ausentes", () => {
  assert.equal(
    montarIdentificadorEdicao({ edicao: "3º Edição", volume: "Vol. 4" }),
    "Edição: 3º · Vol. 4",
  );
  assert.equal(montarIdentificadorEdicao({}), "");
});

test("mantém páginas e CDU entre os dados principais", () => {
  assert.deepEqual(
    listarDadosPrincipais({
      tipo: "LIVRO",
      quantidadePaginas: 256,
      codigoCdu: "821.134.3(81)",
    }),
    [
      { campo: "tipo", valor: "Livro" },
      { campo: "paginas", valor: "256" },
      { campo: "cdu", valor: "821.134.3(81)" },
    ],
  );
});

test("oculta a caixa de edição quando os detalhes opcionais faltam", () => {
  assert.deepEqual(listarDetalhesEdicao({}), []);
  assert.deepEqual(
    listarDetalhesEdicao({ idioma: "Português", quantidadePaginas: 256 }),
    [{ campo: "idioma", valor: "Português" }],
  );
});

test("mantém a editora entre os detalhes da edição", () => {
  assert.deepEqual(
    listarDetalhesEdicao({
      editora: " Editora Nacional ",
    }),
    [{ campo: "editora", valor: "Editora Nacional" }],
  );
});
