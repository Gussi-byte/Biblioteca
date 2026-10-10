import assert from "node:assert/strict";
import test from "node:test";

import {
  escaparHtml,
  normalizarTexto,
  obterIniciais,
} from "../../main/resources/static/js/compartilhado/utilitarios/textos.js";
import { formatarData } from "../../main/resources/static/js/compartilhado/utilitarios/datas.js";
import { obterUrlCapa } from "../../main/resources/static/js/compartilhado/utilitarios/recursos.js";
import { lerRespostaHttp } from "../../main/resources/static/js/compartilhado/api/http.js";

test("normaliza texto para buscas sem acentos", () => {
  assert.equal(normalizarTexto("  Memórias PÓSTUMAS  "), "memorias postumas");
});

test("escapa conteúdo antes da interpolação em HTML", () => {
  assert.equal(
    escaparHtml('<img src="x" onerror="alert(1)">'),
    "&lt;img src=&quot;x&quot; onerror=&quot;alert(1)&quot;&gt;",
  );
});

test("monta URL segura para capas enviadas", () => {
  assert.equal(
    obterUrlCapa("Memórias Póstumas.png"),
    "/uploads/Mem%C3%B3rias%20P%C3%B3stumas.png",
  );
  assert.equal(obterUrlCapa(null), "/img/vazio.gif");
});

test("formata datas sem deslocamento de fuso", () => {
  assert.equal(formatarData("2026-10-09"), "09/10/2026");
});

test("obtém até duas iniciais de um nome", () => {
  assert.equal(obterIniciais("Machado de Assis"), "MD");
  assert.equal(obterIniciais(""), "?");
});

test("lê respostas JSON e preserva mensagens de erro da API", async () => {
  const sucesso = new Response(JSON.stringify({ id: 7 }), {
    status: 200,
    headers: { "Content-Type": "application/json" },
  });
  const falha = new Response(JSON.stringify({ mensagem: "Obra indisponível" }), {
    status: 409,
    headers: { "Content-Type": "application/json" },
  });

  assert.deepEqual(await lerRespostaHttp(sucesso), { id: 7 });
  await assert.rejects(
    () => lerRespostaHttp(falha),
    /Obra indisponível/,
  );
});
