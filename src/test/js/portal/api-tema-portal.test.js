/** Simula respostas HTTP para conferir a preferência de tema e a conta usada na gravação. */
import assert from 'node:assert/strict';
import test from 'node:test';
import { consultarTemaPortal, salvarTemaPortal } from '../../../main/resources/static/js/usuario/api/tema-portal.js';

test('consulta a própria preferência sem cache, credenciais externas ou redirecionamento automático', async t => {
  const original = globalThis.fetch;t.after(() => {globalThis.fetch=original;});
  globalThis.fetch = async (url, opcoes) => {
    assert.equal(url,'/api/usuarios/me/tema-portal');assert.equal(opcoes.cache,'no-store');
    assert.equal(opcoes.credentials,'same-origin');assert.equal(opcoes.redirect,'error');
    return Response.json({contaId:7,tema:'dark'});
  };
  assert.deepEqual(await consultarTemaPortal(),{contaId:7,tema:'dark'});
});

test('gravação envia CSRF e conta esperada, sem permitir escolher outro usuário no corpo', async t => {
  const fetchAnterior=globalThis.fetch, documentoAnterior=globalThis.document;
  t.after(()=>{globalThis.fetch=fetchAnterior;if(documentoAnterior===undefined)delete globalThis.document;else globalThis.document=documentoAnterior;});
  globalThis.document={querySelector:selector=>selector==='meta[name="_csrf"]'?{getAttribute:()=> 'token-de-teste'}:selector==='meta[name="_csrf_header"]'?{getAttribute:()=> 'X-CSRF-TOKEN'}:null};
  globalThis.fetch=async(url,opcoes)=>{
    assert.equal(opcoes.method,'PUT');assert.equal(opcoes.headers.get('X-CSRF-TOKEN'),'token-de-teste');
    assert.equal(opcoes.headers.get('X-Portal-Conta'),'7');assert.deepEqual(JSON.parse(opcoes.body),{tema:'light'});
    return Response.json({contaId:7,tema:'light'});
  };
  assert.deepEqual(await salvarTemaPortal('light','7'),{contaId:7,tema:'light'});
});

test('HTML de sessão expirada e resposta inválida não viram uma preferência salva', async t => {
  const original=globalThis.fetch;t.after(()=>{globalThis.fetch=original;});
  globalThis.fetch=async()=>new Response('<html>Login</html>',{headers:{'Content-Type':'text/html'}});
  await assert.rejects(consultarTemaPortal(),/Atualize a página/);
  globalThis.fetch=async()=>Response.json({contaId:7,tema:'valor-invalido'});
  await assert.rejects(consultarTemaPortal(),/preferência/);
});
