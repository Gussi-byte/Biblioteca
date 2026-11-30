/** Confere os avisos de perda e histórico parcial sem escrever arquivos de log. */
import assert from 'node:assert/strict';
import test from 'node:test';
import { resumirArmazenamento } from '../../../../../main/resources/static/js/portal/administracao/logs/armazenamento.js';

test('saúde normal do diário não exibe aviso, mas perdas e histórico parcial permanecem visíveis', () => {
  const saudavel = { persistenciaDisponivel: true, descartadosPersistencia: 0, falhasEscrita: 0, foraDaJanela: 0 };
  assert.equal(resumirArmazenamento(saudavel), '');
  assert.match(resumirArmazenamento({ ...saudavel, descartadosPersistencia: 2 }), /2 registros não foram encaminhados/);
  assert.match(resumirArmazenamento({ ...saudavel, foraDaJanela: 25 }), /Histórico parcial: 25 registros/);
  assert.match(resumirArmazenamento({ ...saudavel, falhasEscrita: 1 }), /gravação ou recuperação/);
  assert.match(resumirArmazenamento({ ...saudavel, persistenciaDisponivel: false }), /persistência está desativada, indisponível ou apresentou falha/);
});

// Uma falha de limpeza não pode parecer cumprimento do prazo de exclusão.
test('retencao degradada avisa que registros antigos podem permanecer no disco', () => {
  assert.match(resumirArmazenamento({ persistenciaDisponivel: true, retencaoDisponivel: false }), /limpeza por prazo está indisponível/);
  assert.equal(resumirArmazenamento({ persistenciaDisponivel: true, retencaoDisponivel: true }), '');
});