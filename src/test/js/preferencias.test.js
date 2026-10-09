import assert from "node:assert/strict";
import test from "node:test";

import {
  calcularTamanhoPrevia,
  calcularTamanhoSaida,
} from "../../main/resources/static/js/funcionalidades/preferencias/editor-recorte.js";
import {
  clonarImagem,
  criarAtribuicoesVazias,
  criarConfiguracaoIdentidade,
  formatarDestinos,
  normalizarTema,
} from "../../main/resources/static/js/funcionalidades/preferencias/regras-identidade-visual.js";

test("normaliza temas desconhecidos para o tema padrão", () => {
  assert.equal(normalizarTema("azul"), "azul");
  assert.equal(normalizarTema("tema-inexistente"), "verde");
  assert.equal(normalizarTema(null), "verde");
});

test("cria atribuições independentes para todas as áreas visuais", () => {
  const atribuicoes = criarAtribuicoesVazias();

  assert.deepEqual(Object.keys(atribuicoes), [
    "publicHeader",
    "adminSidebar",
    "authPages",
    "footer",
  ]);
  atribuicoes.publicHeader.enabled = true;
  assert.equal(atribuicoes.adminSidebar.enabled, false);
});

test("clona a imagem e suas atribuições sem preservar URLs temporárias", () => {
  const original = {
    id: "logo",
    originalObjectUrl: "blob:original",
    croppedObjectUrl: "blob:recorte",
    assignments: criarAtribuicoesVazias(),
  };
  const copia = clonarImagem(original);

  copia.assignments.publicHeader.enabled = true;
  assert.equal(original.assignments.publicHeader.enabled, false);
  assert.equal(copia.originalObjectUrl, null);
  assert.equal(copia.croppedObjectUrl, null);
});

test("monta o contrato da API somente com destinos habilitados", () => {
  const assignments = criarAtribuicoesVazias();
  assignments.publicHeader = { enabled: true, size: "large" };
  const configuracao = criarConfiguracaoIdentidade("azul", [
    {
      id: "logo",
      name: "Logo principal",
      alt: "Marca da biblioteca",
      effect: "none",
      cropShape: "horizontal",
      metadata: "1200 × 400 px",
      defaultResource: null,
      assignments,
    },
  ]);

  assert.equal(configuracao.tema, "azul");
  assert.equal(configuracao.imagens[0].cabecalhoPublicoTamanho, "large");
  assert.equal(configuracao.imagens[0].menuAdministrativoTamanho, null);
  assert.equal(formatarDestinos({ assignments }), "Cabeçalho");
});

test("limita a prévia sem distorcer a proporção", () => {
  assert.deepEqual(calcularTamanhoPrevia({ width: 300, height: 100 }, "horizontal"), {
    width: 162,
    height: 54,
  });
  assert.deepEqual(calcularTamanhoPrevia({ width: 100, height: 100 }, "circle"), {
    width: 72,
    height: 72,
  });
});

test("limita a saída pela imagem original e pelo formato", () => {
  assert.deepEqual(
    calcularTamanhoSaida(
      { width: 300, height: 100 },
      "horizontal",
      { width: 2400, height: 800 },
    ),
    { width: 1200, height: 400 },
  );
  assert.deepEqual(
    calcularTamanhoSaida(
      { width: 100, height: 100 },
      "circle",
      { width: 1200, height: 1200 },
    ),
    { width: 900, height: 900 },
  );
});
