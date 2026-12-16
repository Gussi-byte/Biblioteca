import assert from 'node:assert/strict';
import test from 'node:test';
import { enviarPedido, consultarSituacao, consultarPendentes, decidirPedido } from '../../../../main/resources/static/js/portal/biblioteca/api/solicitacoes.js';

const ID = 'd30b2e24-86e3-4cfa-9bc5-9b8132471939';
const CHAVE = 'cd5e431e-9125-4c51-b3c6-412f4573ceff';
const pedido = () => ({ id: ID, chaveEnvio: CHAVE, estado:'PENDENTE', criadoEm:'2026-12-15T12:00:00Z',
  expiraEm:'2026-12-22T12:00:00Z', nome:'Biblioteca <b>literal</b>', visibilidade:'PRIVADA', pais:'Brasil', cidade:'Recife', horarios:[], temImagem:false, bibliotecaSlug:null });
function ambiente(t) {
  const anteriores = Object.fromEntries(['document','fetch','window'].map(nome => [nome, Object.getOwnPropertyDescriptor(globalThis, nome)]));
  t.after(() => { for (const [nome, anterior] of Object.entries(anteriores)) {
    if (anterior) Object.defineProperty(globalThis, nome, anterior); else delete globalThis[nome];
  } });
  const a = { chamadas:[], responder: () => new Response(JSON.stringify(pedido()), {headers:{'content-type':'application/json'}}) };
  globalThis.document = { querySelector: seletor => {
    const valor = { 'meta[name="_csrf"]':'token-sintetico', 'meta[name="_csrf_header"]':'X-CSRF-TOKEN',
      'meta[name="_contexto_navegacao"]':'contexto-sintetico' }[seletor];
    return valor ? {getAttribute: () => valor} : null;
  } };
  globalThis.window = { location:{origin:'http://localhost'} };
  globalThis.fetch = async (url, opcoes) => { a.chamadas.push({url, opcoes}); return a.responder(); };
  return a;
}
test('envio usa o cliente CSRF/contexto e confirma somente protocolo válido', async t => {
  const a = ambiente(t);
  const r = await enviarPedido({chaveEnvio:CHAVE,nome:'Biblioteca'});
  assert.equal(r.id, ID); assert.equal(a.chamadas.length,1);
  const {url,opcoes}=a.chamadas[0];
  assert.equal(url,'/api/portal/bibliotecas/solicitacoes');
  assert.equal(opcoes.method,'POST'); assert.equal(opcoes.credentials,'same-origin');
  assert.equal(opcoes.headers.get('X-CSRF-TOKEN'),'token-sintetico');
  assert.equal(opcoes.headers.get('X-Contexto-Navegacao'),'contexto-sintetico');
  assert.equal(JSON.parse(opcoes.body).chaveEnvio,CHAVE);
});
test('HTML ou JSON inválido após POST exigem releitura e não outro envio', async t => {
  const a = ambiente(t);
  for (const responder of [
    () => new Response('<html>login</html>',{headers:{'content-type':'text/html'}}),
    () => new Response('{"estado":"PENDENTE"}',{headers:{'content-type':'application/json'}}),
    () => { throw new TypeError('rede interrompida'); },
  ]) {
    a.responder = responder; a.chamadas.length=0;
    await assert.rejects(enviarPedido({chaveEnvio:CHAVE}), e => e.resultadoIncerto === true);
    assert.equal(a.chamadas.length,1);
  }
});
test('conflito conhecido preserva o aviso do servidor sem fabricar confirmação', async t => {
  const a = ambiente(t);
  a.responder=()=>new Response('{"detail":"Sua conta já possui um pedido."}',{status:409,headers:{'content-type':'application/problem+json'}});
  await assert.rejects(enviarPedido({chaveEnvio:CHAVE}),e=>e.message.includes('já possui')&&!e.resultadoIncerto);
  assert.equal(a.chamadas.length,1);
});
test('falha na lista administrativa não é convertida em uma fila vazia', async t => {
  const a=ambiente(t);
  a.responder=()=>new Response('{"detail":"Acesso não autorizado."}',{status:403,headers:{'content-type':'application/problem+json'}});
  await assert.rejects(consultarPendentes(),/autorizado/);
});

test('decisão aceita a categoria Outro e exige releitura de categoria desconhecida na resposta', async t => {
  const a = ambiente(t);
  const decisao = { aprovar:false, categoriaRecusa:'OUTRO', motivo:'Justificativa complementar.' };
  const resultado = { ...pedido(), estado:'RECUSADA', categoriaRecusa:'OUTRO', motivo:decisao.motivo };
  a.responder = () => new Response(JSON.stringify(resultado), {headers:{'content-type':'application/json'}});
  assert.equal((await decidirPedido(ID, decisao)).categoriaRecusa, 'OUTRO');
  assert.deepEqual(JSON.parse(a.chamadas[0].opcoes.body), decisao);
  a.responder = () => new Response(JSON.stringify({...resultado, categoriaRecusa:'INVALIDA'}), {headers:{'content-type':'application/json'}});
  await assert.rejects(decidirPedido(ID, decisao), erro => erro.resultadoIncerto === true);
});
test('disponibilidade valida o pedido pendente sem cota acumulada de bibliotecas', async t => {
  const a=ambiente(t);
  a.responder=()=>new Response(JSON.stringify({podeSolicitar:false,pedido:pedido()}),{headers:{'content-type':'application/json'}});
  assert.equal((await consultarSituacao()).pedido.id,ID);
  a.responder=()=>new Response(JSON.stringify({podeSolicitar:true,pedido:null}),{headers:{'content-type':'application/json'}});
  assert.equal((await consultarSituacao()).podeSolicitar,true);
  for (const dados of [{podeSolicitar:true}, {podeSolicitar:'sim',pedido:null},
    {podeSolicitar:true,pedido:pedido()}, {podeSolicitar:false,pedido:{...pedido(),estado:'APROVADA'}}]) {
    a.responder=()=>new Response(JSON.stringify(dados),{headers:{'content-type':'application/json'}});
    await assert.rejects(consultarSituacao(),/disponibilidade/);
  }
});
test('horários e datas inválidos não são apresentados como confirmação de envio', async t => {
  const a = ambiente(t);
  for (const alteracao of [
    { expiraEm: 'inválida' }, { motivo: {} }, { bibliotecaId: -1 },
    { horarios: [{ dia: 0, inicio: '25:00', fim: '26:00' }] },
    { horarios: [{ dia: 0, inicio: '10:00', fim: '09:00' }] },
    { horarios: [{ dia: 1, inicio: '08:00', fim: '09:00' }, { dia: 1, inicio: '10:00', fim: '11:00' }] },
  ]) {
    a.responder = () => new Response(JSON.stringify({ ...pedido(), ...alteracao }), { headers: { 'content-type': 'application/json' } });
    await assert.rejects(enviarPedido({ chaveEnvio: CHAVE }), e => e.resultadoIncerto === true);
  }
});

test('decisão recusa protocolo adulterado antes de acessar a rede', async t => {
  const a=ambiente(t);
  assert.throws(()=>decidirPedido('../outro',{aprovar:true}),/Protocolo/);
  assert.equal(a.chamadas.length,0);
  await decidirPedido(ID,{aprovar:true,classificacao:'ESCOLAR'});
  assert.equal(a.chamadas[0].url,'/portal/administracao/bibliotecas/solicitacoes/'+ID+'/decisao');
  assert.equal(a.chamadas[0].opcoes.method,'POST');
});
