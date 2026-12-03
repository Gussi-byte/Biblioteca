/** A semana do cadastro acompanha a referência dos dados, de domingo a sábado. */
import test from 'node:test';
import assert from 'node:assert/strict';
import { semanaCivil } from '../../../../main/resources/static/js/portal/administracao/engajamento/periodos.js';

test('quarta-feira pertence à semana que cruza novembro e dezembro', () => {
  assert.deepEqual(semanaCivil('2026-12-02'), { inicio: '2026-11-29', fim: '2026-12-05', descricao: 'Domingo, 29/11/2026 a sábado, 05/12/2026' });
});

test('domingo e sábado permanecem na mesma semana, sem deslocar para a seguinte', () => {
  assert.deepEqual(semanaCivil('2026-11-29'), semanaCivil('2026-12-05'));
  assert.equal(semanaCivil('2026-12-06').inicio, '2026-12-06');
});

test('a semana acompanha a mudança de ano e o fevereiro bissexto', () => {
  assert.equal(semanaCivil('2027-01-01').inicio, '2026-12-27');
  assert.equal(semanaCivil('2027-01-01').fim, '2027-01-02');
  assert.equal(semanaCivil('2028-02-29').inicio, '2028-02-27');
  assert.equal(semanaCivil('2028-02-29').fim, '2028-03-04');
});

test('uma referência inválida não gera datas enganosas', () => {
  for (const valor of ['2026-02-30', '2026-13-01', '02/12/2026', '']) assert.throws(() => semanaCivil(valor), TypeError);
});
