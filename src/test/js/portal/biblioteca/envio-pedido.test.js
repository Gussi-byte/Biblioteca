import assert from 'node:assert/strict';
import test from 'node:test';
import { iniciarEnvioPedido } from '../../../../main/resources/static/js/portal/biblioteca/componentes/envio-pedido.js';

class Elemento extends EventTarget {
  disabled = false; hidden = false; dataset = {}; textContent = '';
  open = false; recebeuFoco = false;
  style = {setProperty() {}};
  classList = {add() {}, remove() {}};
  setAttribute() {}
  append() {}
  appendChild() {}
  querySelectorAll() { return []; }
  showModal() { this.open = true; }
  close() { this.open = false; this.dispatchEvent(new Event('close')); }
  focus() { this.recebeuFoco = true; }
}
const aguardar = () => new Promise(resolve => setImmediate(resolve));
const pendente = () => ({id:'d30b2e24-86e3-4cfa-9bc5-9b8132471939',chaveEnvio:'cd5e431e-9125-4c51-b3c6-412f4573ceff',
  estado:'PENDENTE',criadoEm:'2026-12-15T12:00:00Z',expiraEm:'2026-12-22T12:00:00Z',nome:'Pedido privado',
  visibilidade:'PRIVADA',pais:'Brasil',cidade:'Recife',horarios:[],temImagem:false});

function ambiente(t, dados) {
  const anteriores = Object.fromEntries(['document','window','fetch','FormData'].map(nome => [nome,Object.getOwnPropertyDescriptor(globalThis,nome)]));
  t.after(() => { for (const [nome,anterior] of Object.entries(anteriores)) {
    if (anterior) Object.defineProperty(globalThis,nome,anterior); else delete globalThis[nome];
  }});
  const criados = [];
  t.after(() => { janela.dispatchEvent(new Event('pagehide')); criados.forEach(e => clearTimeout(e._toastTimer)); });
  const elementos = Object.fromEntries(['form','submit-dialog','review','send','submission-status','availability',
    'check','state','cancel','cancel-dialog','cancel-status','cancel-back','submit-back','send-label','cancel-confirm','success-dialog'].map(nome => [nome,new Elemento()]));
  const a = {elementos,responder:() => new Response(JSON.stringify(dados),{headers:{'content-type':'application/json'}})};
  globalThis.document = Object.assign(new EventTarget(), {hidden:false, createElement:() => {
    const e = new Elemento(); criados.push(e); return e;
  }, getElementById:() => new Elemento(), querySelector:seletor => {
    const valor = {'meta[name="_csrf"]':'token-sintetico','meta[name="_csrf_header"]':'X-CSRF-TOKEN',
      'meta[name="_contexto_navegacao"]':'contexto-sintetico'}[seletor];
    return valor ? {getAttribute:() => valor} : null;
  }});
  const janela = globalThis.window = Object.assign(new EventTarget(),{location:{origin:'http://localhost'}});
  globalThis.fetch = async (url,opcoes) => a.responder(url,opcoes);
  a.controle = iniciarEnvioPedido({dataset:{authenticated:'true'},querySelector:s => elementos[s.slice(13,-1)]},
    {horarios:() => [],obterImagem:() => null});
  a.consultar = async () => { janela.dispatchEvent(new Event('focus')); await aguardar(); };
  return a;
}

test('formulário disponível não mostra painel de acompanhamento ou cota de aprovadas', async t => {
  const a = ambiente(t,{podeSolicitar:true,pedido:null}); await aguardar();
  assert.equal(a.elementos.availability.hidden,true);
  assert.equal(a.elementos['submission-status'].textContent,'');
  assert.equal(a.elementos.review.disabled,false);
  assert.equal(a.controle.podeRevisar(),true);
});

test('pedido pendente mostra somente impedimento de novo envio e permite cancelar', async t => {
  const a = ambiente(t,{podeSolicitar:false,pedido:pendente()}); await aguardar();
  assert.equal(a.elementos.availability.hidden,false);
  assert.equal(a.elementos.cancel.hidden,false);
  assert.equal(a.elementos.check.hidden,true);
  assert.equal(a.elementos.state.hidden,false);
  assert.equal(a.elementos.review.disabled,true);
  assert.equal(a.controle.podeRevisar(),false);
  assert.match(a.elementos['submission-status'].textContent,/um pedido em análise/);
  assert.equal(a.elementos['submission-status'].textContent.includes(pendente().id),false);
});

test('encerramento do pedido libera o formulário e esconde o aviso', async t => {
  const a = ambiente(t,{podeSolicitar:false,pedido:pendente()}); await aguardar();
  a.responder = () => new Response(JSON.stringify({podeSolicitar:true,pedido:null}),{headers:{'content-type':'application/json'}});
  await a.consultar();
  assert.equal(a.elementos.availability.hidden,true);
  assert.equal(a.elementos.cancel.hidden,true);
  assert.equal(a.elementos.review.disabled,false);
});

test('consulta indisponível não habilita envio e oferece nova verificação', async t => {
  const a = ambiente(t,{podeSolicitar:false,pedido:null}); await aguardar();
  a.responder = () => new Response('{"detail":"Consulta indisponível."}',{status:503,headers:{'content-type':'application/problem+json'}});
  await a.consultar();
  assert.equal(a.elementos.availability.hidden,false);
  assert.equal(a.elementos.review.disabled,true);
  assert.equal(a.elementos.check.disabled,false);
  assert.match(a.elementos['submission-status'].textContent,/indisponível/);
});

test('confirmação do servidor abre o modal de sucesso sem tirar seu foco na releitura', async t => {
  const a = ambiente(t,{podeSolicitar:true,pedido:null}); await aguardar();
  globalThis.FormData = class { get(campo) { return {nome:'Biblioteca',visibilidade:'PUBLICA',pais:'Brasil',cidade:'Recife'}[campo] ?? ''; } };
  let recebido;
  a.responder = (url,opcoes) => {
    if (opcoes.method === 'POST') recebido = {...pendente(),chaveEnvio:JSON.parse(opcoes.body).chaveEnvio};
    return new Response(JSON.stringify(opcoes.method === 'POST' ? recebido : {podeSolicitar:false,pedido:recebido}),
      {headers:{'content-type':'application/json'}});
  };
  a.elementos['submit-dialog'].showModal();
  a.elementos.send.dispatchEvent(new Event('click')); await aguardar();
  assert.equal(a.elementos['submit-dialog'].open,false);
  assert.equal(a.elementos['success-dialog'].open,true);
  assert.equal(a.elementos.check.recebeuFoco,false);
  assert.equal(a.elementos.review.disabled,true);
  a.elementos['success-dialog'].close();
  assert.equal(a.elementos.cancel.recebeuFoco,true);
});

test('cancelamento confirmado remove o aviso antes da releitura e libera o formulário após confirmação', async t => {
  const a = ambiente(t,{podeSolicitar:false,pedido:pendente()}); await aguardar();
  let concluirConsulta, comandos = 0;
  a.responder = (url, opcoes) => {
    if (opcoes.method === 'POST') {
      comandos++;
      return new Response(JSON.stringify({...pendente(),estado:'CANCELADA'}), {headers:{'content-type':'application/json'}});
    }
    return new Promise(resolve => { concluirConsulta = () => resolve(new Response(JSON.stringify({podeSolicitar:true,pedido:null}),
      {headers:{'content-type':'application/json'}})); });
  };
  a.elementos.cancel.dispatchEvent(new Event('click'));
  assert.equal(a.elementos['cancel-dialog'].open,true);
  a.elementos['cancel-confirm'].dispatchEvent(new Event('click')); await aguardar();
  assert.equal(a.elementos.availability.hidden,true);
  assert.equal(a.elementos['submission-status'].textContent,'');
  assert.equal(a.elementos['cancel-dialog'].open,false);
  assert.equal(a.elementos.review.disabled,true);
  concluirConsulta(); await aguardar();
  assert.equal(a.elementos.review.disabled,false);
  assert.equal(a.elementos.review.recebeuFoco,true);
  assert.equal(comandos,1);
});

test('falha conhecida de cancelamento mantém o modal e apresenta a mensagem dentro dele', async t => {
  const a = ambiente(t,{podeSolicitar:false,pedido:pendente()}); await aguardar();
  a.responder = (url, opcoes) => opcoes.method === 'POST'
    ? new Response('{"detail":"Cancelamento recusado."}', {status:409,headers:{'content-type':'application/problem+json'}})
    : new Response(JSON.stringify({podeSolicitar:false,pedido:pendente()}), {headers:{'content-type':'application/json'}});
  a.elementos.cancel.dispatchEvent(new Event('click'));
  a.elementos['cancel-confirm'].dispatchEvent(new Event('click')); await aguardar();
  assert.equal(a.elementos['cancel-dialog'].open,true);
  assert.match(a.elementos['cancel-status'].textContent,/Cancelamento recusado/);
  assert.equal(a.elementos.availability.hidden,false);
});

test('atualização automática remove aviso após aprovação sem depender de botão', async t => {
  t.mock.timers.enable({apis:['setTimeout']});
  const a = ambiente(t,{podeSolicitar:false,pedido:pendente()}); await aguardar();
  let consultas = 0;
  a.responder = () => { consultas++; return new Response(JSON.stringify({podeSolicitar:true,pedido:null}),
    {headers:{'content-type':'application/json'}}); };
  t.mock.timers.tick(30000); await aguardar();
  assert.equal(consultas,1);
  assert.equal(a.elementos.availability.hidden,true);
  assert.equal(a.elementos.cancel.hidden,true);
  assert.equal(a.elementos.state.hidden,true);
  assert.equal(a.elementos.review.disabled,false);
  t.mock.timers.tick(60000); await aguardar();
  assert.equal(consultas,1);
});

test('aba oculta não faz consultas periódicas e a volta à aba atualiza o pedido encerrado', async t => {
  t.mock.timers.enable({apis:['setTimeout']});
  const a = ambiente(t,{podeSolicitar:false,pedido:pendente()}); await aguardar();
  let consultas = 0;
  a.responder = () => { consultas++; return new Response(JSON.stringify({podeSolicitar:true,pedido:null}),
    {headers:{'content-type':'application/json'}}); };
  document.hidden = true; t.mock.timers.tick(30000); await aguardar();
  assert.equal(consultas,0);
  document.hidden = false; document.dispatchEvent(new Event('visibilitychange')); await aguardar();
  assert.equal(consultas,1);
  assert.equal(a.elementos.availability.hidden,true);
});
