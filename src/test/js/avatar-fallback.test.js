import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import test from "node:test";

const headerCss = readFileSync(
  new URL("../../main/resources/static/css/components/header.css", import.meta.url),
  "utf8",
);
const perfilIdentityCss = readFileSync(
  new URL(
    "../../main/resources/static/css/pages/perfil/identity.css",
    import.meta.url,
  ),
  "utf8",
);

test("oculta a imagem quebrada no avatar do cabeçalho", () => {
  assert.match(
    headerCss,
    /\.profile-avatar\s*>\s*\[data-avatar-image\]\[hidden\],\s*\.profile-avatar\s*>\s*\[data-avatar-initials\]\[hidden\]\s*\{\s*display:\s*none\s*!important;\s*\}/,
  );
});

test("oculta a imagem quebrada no avatar principal do perfil", () => {
  assert.match(
    perfilIdentityCss,
    /\.user-profile-avatar\s*>\s*\[data-avatar-image\]\[hidden\],\s*\.user-profile-avatar\s*>\s*\[data-avatar-initials\]\[hidden\]\s*\{\s*display:\s*none\s*!important;\s*\}/,
  );
});
