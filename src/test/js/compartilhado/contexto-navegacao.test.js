/** Confere o contexto enviado nas requisições e a reação a uma página institucional desatualizada. */
import assert from "node:assert/strict";
import test from "node:test";
import { readFileSync } from "node:fs";
import { runInNewContext } from "node:vm";
import { requisicaoComCsrf } from "../../../main/resources/static/js/compartilhado/api/csrf.js";

const codigo = readFileSync(
  new URL(
    "../../../main/resources/static/js/compartilhado/componentes/contexto-navegacao.js",
    import.meta.url,
  ),
  "utf8",
);
function pagina() {
  let enviar;
  let marcador = "pagina-a";
  class Formulario {
    method = "post";
    action = "http://localhost/acao";
    campos = [];
    querySelector() {
      return this.campos.find((c) => c.name === "_contexto_navegacao");
    }
    append(campo) {
      this.campos.push(campo);
    }
  }
  const document = {
    addEventListener(nome, callback, captura) {
      assert.equal(nome, "submit");
      assert.equal(captura, true);
      enviar = callback;
    },
    querySelector() {
      return marcador ? { content: marcador } : null;
    },
    createElement() {
      return {};
    },
  };
  runInNewContext(codigo, {
    document,
    HTMLFormElement: Formulario,
    URL,
    location: { origin: "http://localhost", href: "http://localhost/portal" },
  });
  return {
    Formulario,
    enviar: (alvo) => enviar({ target: alvo }),
    marcador: (valor) => {
      marcador = valor;
    },
  };
}

test("formulário inclui marcador da página sem duplicar campo a cada envio", () => {
  const p = pagina();
  const form = new p.Formulario();
  p.enviar(form);
  p.enviar(form);
  assert.equal(form.campos.length, 1);
  assert.equal(form.campos[0].type, "hidden");
  assert.equal(form.campos[0].value, "pagina-a");
});

test("leituras, formulário externo e visitante não recebem marcador", () => {
  const p = pagina();
  const get = new p.Formulario();
  get.method = "get";
  p.enviar(get);
  const externo = new p.Formulario();
  externo.action = "https://outro.test/acao";
  p.enviar(externo);
  p.marcador(null);
  const visitante = new p.Formulario();
  p.enviar(visitante);
  assert.equal(
    get.campos.length + externo.campos.length + visitante.campos.length,
    0,
  );
});

test("API envia o contexto junto ao CSRF e preserva outros headers", async (t) => {
  const antigo = { document: globalThis.document, fetch: globalThis.fetch };
  t.after(() => {
    globalThis.document = antigo.document;
    globalThis.fetch = antigo.fetch;
  });
  const metas = {
    _csrf: "csrf-sintetico",
    _csrf_header: "X-CSRF-TOKEN",
    _contexto_navegacao: "pagina-a",
  };
  globalThis.document = {
    querySelector: (seletor) => {
      const nome = seletor.match(/meta\[name="([^"]+)"\]/)?.[1];
      return nome && metas[nome] ? { getAttribute: () => metas[nome] } : null;
    },
  };
  globalThis.fetch = async (url, opcoes) => {
    assert.equal(opcoes.headers.get("X-Contexto-Navegacao"), "pagina-a");
    assert.equal(opcoes.headers.get("X-CSRF-TOKEN"), "csrf-sintetico");
    assert.equal(opcoes.headers.get("Content-Type"), "application/json");
    return new Response(null, { status: 204 });
  };
  await requisicaoComCsrf("/api/reservas", {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: "{}",
  });
});
