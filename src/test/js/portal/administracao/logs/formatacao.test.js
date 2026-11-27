/** Valida datas, filtros e rótulos com horários conhecidos e entradas inválidas. */
import assert from 'node:assert/strict';
import test from 'node:test';
import { inicioDoDia, rotuloPeriodo, parametrosConsulta, renovarFimConsulta, dataLocal } from '../../../../../main/resources/static/js/portal/administracao/logs/formatacao.js';

test('filtros preservam texto como dado e convertem datas para UTC', () => {
  const formulario = new Map([['de', '2026-11-13T10:00'], ['busca', '<script>&token=teste'], ['nivel', 'WARN']]);
  const consulta = parametrosConsulta(formulario, 2);
  assert.equal(consulta.get('de'), new Date('2026-11-13T10:00').toISOString());
  assert.equal(consulta.get('busca'), '<script>&token=teste');
  assert.equal(consulta.get('pagina'), '2');
  assert.equal(consulta.get('nivel'), 'WARN');
});

test('sincronização renova o fim ao vivo com precisão e preserva datas históricas manuais', () => {
  const formulario = { elements: { ate: { value: '2026-11-10T12:00:00' } } };
  const agora = new Date('2026-11-13T15:30:00.750Z');
  assert.equal(renovarFimConsulta(formulario, false, agora), null);
  assert.equal(formulario.elements.ate.value, '2026-11-10T12:00:00');
  assert.equal(renovarFimConsulta(formulario, true, agora), agora.toISOString());
  assert.equal(new Date(formulario.elements.ate.value).getTime(), agora.getTime() - 750);
});

test('tag Do dia acompanha o calendário local e não rotula outros períodos como hoje', () => {
  const agora = new Date(2026, 10, 13, 12, 30);
  const inicio = inicioDoDia(agora);
  assert.equal(inicio, '2026-11-13T00:00:00');
  assert.equal(rotuloPeriodo(inicio, dataLocal(agora), agora), 'Do dia');
  assert.equal(rotuloPeriodo('2026-11-12T00:00:00', dataLocal(agora), agora), 'Período selecionado');
  assert.equal(rotuloPeriodo('2026-11-13T10:00:00', dataLocal(agora), agora), 'Período selecionado');
  assert.equal(rotuloPeriodo('inválida', dataLocal(agora), agora), 'Período selecionado');
});
