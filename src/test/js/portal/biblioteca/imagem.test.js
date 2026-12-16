import assert from 'node:assert/strict';
import test from 'node:test';
import { setImmediate as proximaTarefa } from 'node:timers/promises';
import { iniciarImagem } from '../../../../main/resources/static/js/portal/biblioteca/componentes/imagem.js';

const assinaturaPng = new Uint8Array([137, 80, 78, 71, 13, 10, 26, 10, 0, 0, 0, 0]);
const arquivo = nome => new File([assinaturaPng], nome, { type: 'image/png' });
const bitmap = nome => ({ nome, width: 200, height: 100, fechado: false, close() { this.fechado = true; } });

/** Simula as APIs de imagem, mantendo reais o componente, os eventos e o descarte das URLs. */
function ambiente(t) {
  const originais = Object.fromEntries(['window', 'document', 'createImageBitmap']
    .map(nome => [nome, Object.getOwnPropertyDescriptor(globalThis, nome)]));
  t.after(() => {
    for (const [nome, descritor] of Object.entries(originais)) {
      if (descritor) Object.defineProperty(globalThis, nome, descritor);
      else delete globalThis[nome];
    }
  });
  const campo = Object.assign(new EventTarget(), { files: [], value: '', validade: '',
    setCustomValidity(texto) { this.validade = texto; } });
  const remover = Object.assign(new EventTarget(), { disabled: true });
  const status = { textContent: '', dataset: {} };
  const nome = { textContent: '', title: '' };
  const janela = new EventTarget();
  const a = { campo, remover, status, nome, janela, decodificados: [], desenhados: [], urls: [],
    revogadas: [], atualizacoes: [], decodificar: async f => bitmap(f.name),
    produzirBlob: callback => callback(new Blob(['miniatura'], { type: 'image/jpeg' })) };
  globalThis.window = janela;
  globalThis.document = { createElement(tipo) {
    assert.equal(tipo, 'canvas');
    return { getContext: () => ({ fillRect() {}, drawImage: b => a.desenhados.push(b.nome) }),
      toBlob: callback => a.produzirBlob(callback) };
  } };
  globalThis.createImageBitmap = f => { a.decodificados.push(f.name); return a.decodificar(f); };
  t.mock.method(URL, 'createObjectURL', () => {
    const url = 'blob:imagem-' + (a.urls.length + 1); a.urls.push(url); return url;
  });
  t.mock.method(URL, 'revokeObjectURL', url => a.revogadas.push(url));
  const elementos = { '[data-create-image]': campo, '[data-create-image-status]': status,
    '[data-create-image-name]': nome, '[data-create-image-remove]': remover };
  a.controle = iniciarImagem({ querySelector: s => elementos[s] },
    (url, preparando) => a.atualizacoes.push({ url, preparando }));
  a.escolher = f => { campo.files = [f]; campo.dispatchEvent(new Event('change')); };
  a.retirar = () => remover.dispatchEvent(new Event('click'));
  a.sair = persisted => janela.dispatchEvent(Object.assign(new Event('pagehide'), { persisted }));
  return a;
}

test('prepara uma imagem por vez e mantém somente a última escolha pendente', async t => {
  const a = ambiente(t);
  const primeira = Promise.withResolvers();
  const antiga = bitmap('primeira.png');
  a.decodificar = f => f.name === 'primeira.png' ? primeira.promise : Promise.resolve(bitmap(f.name));
  a.escolher(arquivo('primeira.png')); await proximaTarefa();
  a.escolher(arquivo('intermediaria.png'));
  a.escolher(arquivo('ultima.png')); await proximaTarefa();
  assert.deepEqual(a.decodificados, ['primeira.png'], 'Uma troca não deve iniciar outro decoder simultaneamente.');
  primeira.resolve(antiga); await proximaTarefa();
  assert.deepEqual(a.decodificados, ['primeira.png', 'ultima.png']);
  assert.deepEqual(a.desenhados, ['ultima.png']);
  assert.equal(antiga.fechado, true);
  assert.equal(a.status.dataset.state, 'success');
  assert.equal(a.nome.textContent, 'ultima.png');
});

test('remover cancela a imagem atual e a escolha pendente sem recriar a prévia', async t => {
  const a = ambiente(t);
  const decode = Promise.withResolvers();
  const antiga = bitmap('primeira.png');
  a.decodificar = () => decode.promise;
  a.escolher(arquivo('primeira.png')); await proximaTarefa();
  a.escolher(arquivo('pendente.png')); a.retirar();
  decode.resolve(antiga); await proximaTarefa();
  assert.deepEqual(a.decodificados, ['primeira.png']);
  assert.deepEqual(a.desenhados, []);
  assert.equal(antiga.fechado, true);
  assert.deepEqual(a.urls, []);
  assert.equal(a.status.textContent, '');
  assert.equal(a.campo.validade, '');
});

test('cancelar durante a leitura da assinatura evita iniciar a decodificação', async t => {
  const a = ambiente(t);
  const leitura = Promise.withResolvers();
  a.escolher({ name: 'lenta.png', type: 'image/png', size: 12,
    slice: () => ({ arrayBuffer: () => leitura.promise }) });
  a.retirar(); leitura.resolve(assinaturaPng.buffer); await proximaTarefa();
  assert.deepEqual(a.decodificados, []);
  assert.deepEqual(a.urls, []);
});

test('uma falha antiga libera a preparação da última imagem sem trocar seu aviso', async t => {
  const a = ambiente(t);
  const decode = Promise.withResolvers();
  a.decodificar = f => f.name === 'antiga.png' ? decode.promise : Promise.resolve(bitmap(f.name));
  a.escolher(arquivo('antiga.png')); await proximaTarefa();
  a.escolher(arquivo('nova.png'));
  decode.reject(new Error('Falha da imagem antiga')); await proximaTarefa();
  assert.equal(a.status.dataset.state, 'success');
  assert.equal(a.status.textContent, 'Imagem preparada para envio.');
  assert.deepEqual(a.desenhados, ['nova.png']);
});

test('reset durante a recodificação ignora o resultado atrasado e fecha o bitmap', async t => {
  const a = ambiente(t);
  const b = bitmap('imagem.png');
  let concluir;
  a.decodificar = async () => b;
  a.produzirBlob = callback => { concluir = callback; };
  a.escolher(arquivo('imagem.png')); await proximaTarefa();
  assert.equal(typeof concluir, 'function');
  a.controle.limpar();
  concluir(new Blob(['miniatura'])); await proximaTarefa();
  assert.equal(b.fechado, true);
  assert.deepEqual(a.urls, []);
  assert.deepEqual(a.atualizacoes.at(-1), { url: null, preparando: false });
});

test('substituição e saída liberam URLs, enquanto o BFCache preserva a imagem', async t => {
  const a = ambiente(t);
  a.escolher(arquivo('primeira.png')); await proximaTarefa();
  a.escolher(arquivo('segunda.png')); await proximaTarefa();
  assert.deepEqual(a.revogadas, ['blob:imagem-1']);
  a.sair(true);
  assert.deepEqual(a.revogadas, ['blob:imagem-1']);
  a.sair(false);
  assert.deepEqual(a.revogadas, ['blob:imagem-1', 'blob:imagem-2']);
});
