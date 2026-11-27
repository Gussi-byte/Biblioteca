/** Controla respostas assíncronas para conferir paginação, cancelamento e pesquisa sem dados antigos. */
import assert from "node:assert/strict";
import test from "node:test";

import { criarConsultaUsuarios } from "../../../../main/resources/static/js/usuario/gestao/api/consulta-usuarios.js";
import { listarUsuarios } from "../../../../main/resources/static/js/usuario/gestao/api/api-gestao-usuarios.js";

function pendente() {
  let resolver;
  let rejeitar;
  const promessa = new Promise((resolve, reject) => {
    resolver = resolve;
    rejeitar = reject;
  });
  return { promessa, resolver, rejeitar };
}

function preparar(consultar) {
  const sucessos = [];
  const erros = [];
  let finalizados = 0;
  const controle = criarConsultaUsuarios({
    consultar,
    aoIniciar() {},
    aoSucesso: (dados) => sucessos.push(dados),
    aoErro: (erro) => erros.push(erro.message),
    aoFinalizar() {
      finalizados++;
    },
  });
  return { controle, sucessos, erros, finalizados: () => finalizados };
}

test("somente o resultado mais recente atualiza a página, mesmo sem suporte ao aborto", async () => {
  const antiga = pendente();
  const nova = pendente();
  const sinais = [];
  const estado = preparar((filtro, { signal }) => {
    sinais.push(signal);
    return filtro.pagina === 0 ? antiga.promessa : nova.promessa;
  });
  const primeira = estado.controle.executar({ pagina: 0 });
  const segunda = estado.controle.executar({ pagina: 1 });
  assert.equal(sinais[0].aborted, true);
  nova.resolver({ pagina: 1, totalItens: 23, itens: [{ id: 11 }] });
  await segunda;
  antiga.resolver({ pagina: 0, itens: [{ id: 1 }] });
  await primeira;
  assert.deepEqual(estado.sucessos, [
    { pagina: 1, totalItens: 23, itens: [{ id: 11 }] },
  ]);
  assert.equal(estado.finalizados(), 1);
});

test("erro antigo não apaga um resultado mais novo", async () => {
  const antiga = pendente();
  const estado = preparar((filtro) =>
    filtro.busca ? Promise.resolve({ itens: [] }) : antiga.promessa,
  );
  const primeira = estado.controle.executar({});
  await estado.controle.executar({ busca: "novo" });
  antiga.rejeitar(new Error("resposta antiga"));
  await primeira;
  assert.deepEqual(estado.erros, []);
  assert.equal(estado.sucessos.length, 1);
});

test("cancelar uma busca impede publicação e libera o estado de carga", async () => {
  const resposta = pendente();
  const estado = preparar(() => resposta.promessa);
  const requisicao = estado.controle.executar({ pagina: 0 });
  estado.controle.cancelar();
  resposta.resolver({ itens: [{ id: 1 }] });
  await requisicao;
  assert.deepEqual(estado.sucessos, []);
  assert.deepEqual(estado.erros, []);
  assert.equal(estado.finalizados(), 1);
});

test("erro atual é informado e uma nova consulta continua funcionando", async () => {
  const estado = preparar((filtro) =>
    filtro.falhar
      ? Promise.reject(new Error("Sem conexão"))
      : Promise.resolve({ itens: [] }),
  );
  await estado.controle.executar({ falhar: true });
  await estado.controle.executar({});
  assert.deepEqual(estado.erros, ["Sem conexão"]);
  assert.deepEqual(estado.sucessos, [{ itens: [] }]);
  assert.equal(estado.finalizados(), 2);
});

test("a API envia página e filtros codificados, preservando metadados e sinal de cancelamento", async (t) => {
  let chamada;
  const dados = {
    pagina: 2,
    totalItens: 23,
    itens: [{ id: 21 }],
    resumo: { total: 30 },
  };
  t.mock.method(globalThis, "fetch", async (url, opcoes) => {
    chamada = { url, opcoes };
    return Response.json(dados);
  });
  const signal = new AbortController().signal;
  assert.deepEqual(
    await listarUsuarios(
      {
        pagina: 2,
        tamanho: 10,
        busca: "Álvaro %_&",
        perfil: "LEITOR",
        status: "ativo",
      },
      { signal },
    ),
    dados,
  );
  const url = new URL(chamada.url, "http://localhost");
  assert.equal(url.pathname, "/api/gestao/usuarios");
  assert.equal(url.searchParams.get("busca"), "Álvaro %_&");
  assert.equal(url.searchParams.get("pagina"), "2");
  assert.equal(url.searchParams.get("tamanho"), "10");
  assert.equal(url.searchParams.get("perfil"), "LEITOR");
  assert.equal(url.searchParams.get("status"), "ativo");
  assert.equal(chamada.opcoes.signal, signal);
});
