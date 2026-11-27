/** Valida as regras da imagem de perfil antes da interação com o editor. */
import assert from "node:assert/strict";
import test from "node:test";

import {
  dimensoesImagemPermitidas,
  limitarSelecaoAoRetangulo,
} from "../../../main/resources/static/js/usuario/regras/regras-avatar.js";

test("aceita imagens de perfil dentro dos limites de dimensão", () => {
  assert.equal(dimensoesImagemPermitidas(4000, 6000), true);
  assert.equal(dimensoesImagemPermitidas(5000, 5000), true);
  assert.equal(dimensoesImagemPermitidas(6001, 1000), false);
  assert.equal(dimensoesImagemPermitidas(5001, 5000), false);
});

test("mantém a seleção circular dentro da imagem visível", () => {
  const limites = { left: 0, top: 0, right: 390, bottom: 390 };

  assert.deepEqual(
    limitarSelecaoAoRetangulo(
      { x: -30, y: 260, width: 160, height: 160 },
      limites,
    ),
    { x: 0, y: 230, width: 160, height: 160 },
  );
});

test("reduz uma seleção maior que a área disponível", () => {
  assert.deepEqual(
    limitarSelecaoAoRetangulo(
      { x: 10, y: 20, width: 420, height: 410 },
      { left: 0, top: 0, right: 390, bottom: 390 },
    ),
    { x: 0, y: 0, width: 390, height: 390 },
  );
});

test("preserva o círculo ao limitar o recorte de uma imagem vertical", () => {
  assert.deepEqual(
    limitarSelecaoAoRetangulo(
      { x: 80, y: 30, width: 260, height: 260 },
      { left: 120, top: 0, right: 270, bottom: 390 },
    ),
    { x: 120, y: 30, width: 150, height: 150 },
  );
});
