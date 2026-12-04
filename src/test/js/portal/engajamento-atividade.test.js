/** Valida presença aproximada sem coletar conteúdo, sem tráfego em abas ocultas e sem sobreposição. */
import assert from 'node:assert/strict';
import test from 'node:test';
import { iniciarAtividade } from '../../../main/resources/static/js/portal/engajamento/atividade.js';
function ambiente(enviar = async () => ({ ok: true, status: 204 })) {
  let instante = 0, tick, chamadas = 0, cancelado = false;
  const eventos = new Map();
  const documento = { visibilityState: 'visible', foco: true, hasFocus() { return this.foco; },
    querySelector: seletor => ({ content: seletor.includes('pagina') ? 'portal-inicio' : '1' }),
    addEventListener: (nome, acao) => eventos.set(nome, acao), removeEventListener: nome => eventos.delete(nome) };
  const janela = { addEventListener() {}, removeEventListener() {} };
  const parar = iniciarAtividade({ documento, janela, agora: () => instante,
    agendar: acao => { tick = acao; return 1; }, cancelar: () => { cancelado = true; },
    enviar: async (...args) => { chamadas++; return enviar(...args); } });
  return { documento, parar, tick: () => tick(), interagir: () => eventos.get('pointerdown')?.({ isTrusted: true }),
    tempo: valor => { instante = valor; }, get chamadas() { return chamadas; }, get cancelado() { return cancelado; } };
}
test('envia apenas o código permitido e o identificador da própria conta; nunca duração do navegador', async () => {
  let pedido;
  const a = ambiente(async (...args) => { pedido = args; return { ok: true, status: 204 }; });
  a.tempo(30000); await a.tick();
  assert.equal(a.chamadas, 1); assert.equal(pedido[0], '/api/engajamento/atividade');
  assert.deepEqual(JSON.parse(pedido[1].body), { pagina: 'portal-inicio' });
  assert.equal(pedido[1].headers['X-Engajamento-Conta'], '1');
  a.parar();
});
test('não conta aba invisível, sem foco ou sem atividade recente', async () => {
  const a = ambiente(); a.documento.visibilityState = 'hidden'; await a.tick();
  a.documento.visibilityState = 'visible'; a.documento.foco = false; await a.tick();
  a.documento.foco = true; a.tempo(61000); await a.tick(); assert.equal(a.chamadas, 0);
  a.interagir(); await a.tick(); assert.equal(a.chamadas, 1); a.parar();
});
test('pedido lento não se sobrepõe e conflito de conta ou sessão encerra o temporizador', async () => {
  let resolver; const a = ambiente(() => new Promise(r => { resolver = r; }));
  const primeiro = a.tick(); await a.tick(); assert.equal(a.chamadas, 1);
  resolver({ ok: false, status: 409 }); await primeiro;
  assert.equal(a.cancelado, true); await a.tick(); assert.equal(a.chamadas, 1);
});
test('falha temporária aplica espera crescente em vez de martelar o servidor', async () => {
  const a = ambiente(async () => { throw new Error('rede'); });
  await a.tick(); a.tempo(30000); a.interagir(); await a.tick(); assert.equal(a.chamadas, 1);
  a.tempo(60000); a.interagir(); await a.tick(); assert.equal(a.chamadas, 2); a.parar();
});
