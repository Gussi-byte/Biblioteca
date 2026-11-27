/** Simula foto carregada, falha e interação para conferir o avatar e suas iniciais. */
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import test from "node:test";
import {
  atualizarAvatar,
  configurarAvatares,
} from "../../../main/resources/static/js/compartilhado/componentes/avatar.js";
import { iniciarPerfilPortal } from "../../../main/resources/static/js/portal/componentes/perfil-portal.js";

function avatarDeTeste({
  src = null,
  complete = false,
  naturalWidth = 0,
} = {}) {
  const eventos = {};
  const registros = {};
  const imagem = {
    hidden: false,
    complete,
    naturalWidth,
    getAttribute: () => src,
    setAttribute: (nome, valor) => {
      if (nome === "src") src = valor;
    },
    removeAttribute: (nome) => {
      if (nome === "src") src = null;
    },
    addEventListener: (nome, acao) => {
      eventos[nome] = acao;
      registros[nome] = (registros[nome] || 0) + 1;
    },
  };
  const iniciais = { hidden: true, textContent: "" };
  const avatar = {
    dataset: { avatarName: "Ana Silva" },
    querySelector: (seletor) =>
      seletor === "[data-avatar-image]" ? imagem : iniciais,
  };
  return {
    avatar,
    imagem,
    iniciais,
    eventos,
    registros,
    raiz: { querySelectorAll: () => [avatar] },
  };
}

test("edição e remoção da foto reutilizam listeners e atualizam as iniciais", () => {
  const estado = avatarDeTeste();
  let falhas = 0;
  configurarAvatares(estado.raiz, () => {
    falhas += 1;
  });
  atualizarAvatar(estado.avatar, "/nova-foto.jpg", "Maria Costa");
  assert.equal(estado.imagem.getAttribute("src"), "/nova-foto.jpg");
  assert.equal(estado.iniciais.textContent, "MC");
  estado.eventos.load();
  assert.equal(estado.imagem.hidden, false);
  estado.eventos.error();
  assert.equal(falhas, 1);
  assert.equal(estado.iniciais.hidden, false);
  atualizarAvatar(estado.avatar, null, "Maria Costa");
  configurarAvatares(estado.raiz);
  assert.equal(estado.imagem.getAttribute("src"), null);
  assert.equal(estado.imagem.hidden, true);
  assert.equal(estado.iniciais.textContent, "MC");
  assert.deepEqual(estado.registros, { load: 1, error: 1 });
});

test("avatar sem foto usa duas iniciais sem informar falha", () => {
  const estado = avatarDeTeste();
  configurarAvatares(estado.raiz, () =>
    assert.fail("Não houve tentativa de carregar foto"),
  );
  assert.equal(estado.iniciais.textContent, "AS");
  assert.equal(estado.iniciais.hidden, false);
  assert.equal(estado.imagem.hidden, true);
});

test("avatar com foto carregada e falha posterior alterna o fallback", () => {
  const estado = avatarDeTeste({
    src: "/foto.jpg",
    complete: true,
    naturalWidth: 80,
  });
  let falhas = 0;
  configurarAvatares(estado.raiz, () => {
    falhas += 1;
  });
  assert.equal(estado.imagem.hidden, false);
  assert.equal(estado.iniciais.hidden, true);
  estado.eventos.error();
  assert.equal(estado.imagem.hidden, true);
  assert.equal(estado.iniciais.hidden, false);
  assert.equal(falhas, 1);
  estado.eventos.load();
  assert.equal(estado.iniciais.hidden, true);
});

test("avatar quebrado em cache também usa iniciais", () => {
  const estado = avatarDeTeste({ src: "/inexistente.jpg", complete: true });
  configurarAvatares(estado.raiz);
  assert.equal(estado.imagem.hidden, true);
  assert.equal(estado.iniciais.hidden, false);
});

test("perfil fecha com Escape, clique externo e saída de foco", () => {
  const eventos = {};
  const eventosPerfil = {};
  let focado = false;
  const interno = {};
  const perfil = {
    open: true,
    querySelectorAll: () => [],
    querySelector: () => ({
      focus: () => {
        focado = true;
      },
    }),
    contains: (alvo) => alvo === interno,
    addEventListener: (nome, acao) => {
      eventosPerfil[nome] = acao;
    },
  };
  iniciarPerfilPortal({
    querySelector: () => perfil,
    addEventListener: (nome, acao) => {
      eventos[nome] = acao;
    },
  });
  eventos.click({ target: interno });
  assert.equal(perfil.open, true);
  eventos.click({ target: { closest: () => ({}) } });
  assert.equal(perfil.open, true);
  eventos.keydown({ key: "Escape" });
  assert.equal(perfil.open, false);
  assert.equal(focado, true);
  perfil.open = true;
  eventos.click({ target: {} });
  assert.equal(perfil.open, false);
  perfil.open = true;
  eventosPerfil.focusout({ relatedTarget: interno });
  assert.equal(perfil.open, true);
  eventosPerfil.focusout({ relatedTarget: null });
  assert.equal(perfil.open, false);
});

const headerAccountCss = readFileSync(
  new URL(
    "../../../main/resources/static/css/components/header/account.css",
    import.meta.url,
  ),
  "utf8",
);
const perfilIdentityCss = readFileSync(
  new URL(
    "../../../main/resources/static/css/pages/perfil/identity.css",
    import.meta.url,
  ),
  "utf8",
);

test("oculta a imagem quebrada no avatar do cabeçalho", () => {
  assert.match(
    headerAccountCss,
    /\.profile-avatar\s*>\s*\[data-avatar-image\]\[hidden\],\s*\.profile-avatar\s*>\s*\[data-avatar-initials\]\[hidden\]\s*\{\s*display:\s*none\s*!important;\s*\}/,
  );
});

test("oculta a imagem quebrada no avatar principal do perfil", () => {
  assert.match(
    perfilIdentityCss,
    /\.user-profile-avatar\s*>\s*\[data-avatar-image\]\[hidden\],\s*\.user-profile-avatar\s*>\s*\[data-avatar-initials\]\[hidden\]\s*\{\s*display:\s*none\s*!important;\s*\}/,
  );
});
