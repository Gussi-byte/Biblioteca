/** Verifica quais links devem iniciar o carregamento, preservando ações locais da página. */
import assert from "node:assert/strict";
import test from "node:test";

import { deveExibirLoaderParaLink } from "../../../main/resources/static/js/compartilhado/regras/regras-navegacao-loader.js";

const atual = "http://localhost:8080/usuarios?pagina=1";

test("ignora links vazios e placeholders sem navegação", () => {
  assert.equal(deveExibirLoaderParaLink("#", atual), false);
  assert.equal(deveExibirLoaderParaLink("", atual), false);
  assert.equal(deveExibirLoaderParaLink("#historico", atual), false);
});

test("exibe loader apenas para navegação interna real", () => {
  assert.equal(deveExibirLoaderParaLink("/perfil", atual), true);
  assert.equal(deveExibirLoaderParaLink("https://example.com", atual), false);
  assert.equal(
    deveExibirLoaderParaLink("/usuarios?pagina=1#historico", atual),
    false,
  );
});
