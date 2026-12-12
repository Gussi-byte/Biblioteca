import assert from "node:assert/strict";
import test from "node:test";
import { criarConsultaPaginadaAcervo } from "../../../main/resources/static/js/acervo/componentes/catalogo/consulta-paginada-acervo.js";

const pagina = (id, numero = 0) => ({ itens: [{ id, status: "DISPONIVEL" }], pagina: numero, tamanho: 12, totalItens: 30, totalPaginas: 3 });
function pendente() { let resolver; const promessa = new Promise(resolve => { resolver = resolve; }); return { promessa, resolver }; }

test("resposta antiga não substitui filtro ou página mais recente", async () => {
  const a = pendente(), b = pendente(), recebidas = [], sinais = [];
  let chamadas = 0;
  const controle = criarConsultaPaginadaAcervo({
    converter: item => ({ ...item }), aoResultado: p => recebidas.push(p),
    consultar: opcoes => { sinais.push(opcoes.signal); return chamadas++ === 0 ? a.promessa : b.promessa; },
  });
  const primeira = controle.carregar({ pagina: 0 });
  const segunda = controle.carregar({ pagina: 1 });
  assert.equal(sinais[0].aborted, true);
  b.resolver(pagina(2, 1)); await segunda;
  a.resolver(pagina(1)); await primeira;
  assert.deepEqual(recebidas.map(p => p.itens[0].id), [2]);
});

test("reservas são solicitadas apenas para os IDs da página e preservam cancelamento", async () => {
  let ids, resultado;
  const controle = criarConsultaPaginadaAcervo({
    autenticado: true, converter: item => ({ ...item }), aoResultado: p => { resultado = p; },
    consultar: async () => pagina(12),
    reservas: async obras => { ids = obras; return [{ id: 77, obra: { id: 12 }, status: "PENDENTE", podeCancelar: true }]; },
  });
  await controle.carregar({ pagina: 0 });
  assert.deepEqual(ids, [12]);
  assert.equal(resultado.itens[0].reservaDoUsuario.id, 77);
});

test("falha de leitura bloqueia ações antigas e não fabrica disponibilidade", async () => {
  let falhar = false, resultado;
  const controle = criarConsultaPaginadaAcervo({
    converter: item => ({ ...item }), aoResultado: p => { resultado = p; },
    consultar: async () => { if (falhar) throw new Error("falha"); return pagina(1); },
  });
  await controle.carregar({});
  assert.equal(resultado.itens[0].reservasConhecidas, true);
  falhar = true;
  await assert.rejects(controle.carregar({}), /falha/);
  assert.equal(resultado.itens[0].reservasConhecidas, false);
  assert.equal(resultado.desatualizado, true);
});

test("falha de reservas mantém detalhes da página nova sem permitir comando", async () => {
  let resultado;
  const controle = criarConsultaPaginadaAcervo({
    autenticado: true, converter: item => ({ ...item }), aoResultado: p => { resultado = p; },
    consultar: async () => pagina(3), reservas: async () => { throw new Error("falha"); },
  });
  await assert.rejects(controle.carregar({}), /verificar suas reservas/);
  assert.equal(resultado.itens[0].id, 3);
  assert.equal(resultado.itens[0].reservasConhecidas, false);
});

test("visitante e página vazia não consultam o histórico pessoal", async () => {
  let chamadas = 0;
  const controle = criarConsultaPaginadaAcervo({
    autenticado: false, converter: item => item, consultar: async () => pagina(1),
    aoResultado: () => {}, reservas: async () => { chamadas++; return []; },
  });
  await controle.carregar({});
  assert.equal(chamadas, 0);
});
