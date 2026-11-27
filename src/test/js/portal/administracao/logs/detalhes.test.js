/** Simula permissão de cópia e reabertura do modal para impedir confirmações incorretas. */
import assert from 'node:assert/strict';
import test from 'node:test';
import { iniciarDetalhesLogs } from '../../../../../main/resources/static/js/portal/administracao/logs/detalhes.js';

// DOM mínimo do modal: permite conferir seleção e cópia sem abrir um navegador.
function modalDeTeste() {
  const campo = { textContent: '', focus() {} };
  const botao = { disabled: false, addEventListener(nome, callback) { this[nome] = callback; } };
  const aviso = { textContent: '' };
  let selecionado;
  const documento = { defaultView: { navigator: {} },
    createRange: () => ({ selectNodeContents(no) { selecionado = no; } }),
    getSelection: () => ({ removeAllRanges() {}, addRange() {} }) };
  const dialogo = { ownerDocument: documento, open: false,
    querySelector: seletor => ({ '[data-ops-detail]': campo, '[data-ops-copy]': botao, '[data-ops-copy-status]': aviso })[seletor],
    addEventListener(nome, callback) { this[nome] = callback; },
    showModal() { this.open = true; } };
  return { dialogo, campo, botao, aviso, selecionado: () => selecionado };
}

test('copiar log envia exatamente o texto exibido e confirma somente após sucesso', async () => {
  // O aviso de sucesso só pode aparecer depois que a operação de cópia terminar.
  const modal = modalDeTeste();
  let conteudo;
  const detalhes = iniciarDetalhesLogs(modal.dialogo, { async writeText(texto) { conteudo = texto; } });
  detalhes.abrir({ id: 'teste', descricao: '<script>texto</script>' });
  const operacao = modal.botao.click();
  assert.equal(modal.aviso.textContent, '');
  assert.equal(modal.botao.disabled, true);
  await operacao;
  assert.equal(conteudo, modal.campo.textContent);
  assert.match(modal.aviso.textContent, /Log copiado/);
  assert.equal(modal.botao.disabled, false);
  assert.equal(modal.dialogo.open, true);
});

test('permissão de cópia negada seleciona o registro e orienta a cópia manual', async () => {
  // Simula uma restrição do navegador e confere a alternativa de cópia manual.
  const modal = modalDeTeste();
  iniciarDetalhesLogs(modal.dialogo, { async writeText() { throw new Error('NotAllowedError'); } }).abrir({ id: 'teste' });
  await modal.botao.click();
  assert.equal(modal.selecionado(), modal.campo);
  assert.match(modal.aviso.textContent, /Cópia automática indisponível/);
  assert.doesNotMatch(modal.aviso.textContent, /Log copiado/);
  assert.equal(modal.botao.disabled, false);
});

test('conclusão de cópia antiga não altera uma nova abertura do modal', async () => {
  // Mantém uma cópia pendente enquanto o modal é fechado e aberto com outro registro.
  const modal = modalDeTeste();
  let concluir;
  const detalhes = iniciarDetalhesLogs(modal.dialogo, { writeText: () => new Promise(resolve => { concluir = resolve; }) });
  detalhes.abrir({ id: 'anterior' });
  const operacao = modal.botao.click();
  modal.dialogo.open = false;
  modal.dialogo.close();
  detalhes.abrir({ id: 'atual' });
  concluir();
  await operacao;
  assert.equal(modal.campo.textContent, JSON.stringify({ id: 'atual' }, null, 2));
  assert.equal(modal.aviso.textContent, '');
  assert.equal(modal.botao.disabled, false);
});
