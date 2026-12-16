import assert from 'node:assert/strict';
import test from 'node:test';
import { resumirAtividade } from '../../../../main/resources/static/js/portal/administracao/bibliotecas/atividade-horarios.js';

const horario = (inicio, fim, dia = 1) => ({ dia, inicio, fim });

test('combina turnos de dias diferentes sem repetições e soma somente os intervalos informados', () => {
  assert.deepEqual(resumirAtividade([horario('09:00', '18:00'), horario('13:00', '22:00', 2)]),
    { turnos: ['Matutino', 'Vespertino', 'Noturno'], dias: 2, duracao: '18 h' });
});

test('fechar na fronteira de um turno não indica atividade no turno seguinte', () => {
  for (const [inicio, fim, turno] of [['00:00', '06:00', 'Madrugada'], ['06:00', '12:00', 'Matutino'],
    ['12:00', '18:00', 'Vespertino'], ['18:00', '23:59', 'Noturno'], ['11:59', '12:00', 'Matutino']]) {
    assert.deepEqual(resumirAtividade([horario(inicio, fim)]).turnos, [turno]);
  }
});

test('intervalos que atravessam as fronteiras cobrem ambos os turnos', () => {
  assert.deepEqual(resumirAtividade([horario('17:59', '18:01')]),
    { turnos: ['Vespertino', 'Noturno'], dias: 1, duracao: '2 min' });
  assert.deepEqual(resumirAtividade([horario('05:30', '06:30')]).turnos, ['Madrugada', 'Matutino']);
});

test('duração preserva minutos e totais semanais superiores a 24 horas', () => {
  assert.equal(resumirAtividade([horario('09:00:00', '09:30:00'), horario('14:00', '14:45', 2)]).duracao, '1 h 15 min');
  const semana = Array.from({ length: 7 }, (_, dia) => horario('09:00', '18:00', dia));
  assert.equal(resumirAtividade(semana).duracao, '63 h');
  assert.equal(resumirAtividade(semana).dias, 7);
});

test('horários ausentes permanecem desconhecidos, sem inferir fechamento ou duração zero', () => {
  assert.deepEqual(resumirAtividade([]), { turnos: [], dias: 0, duracao: null });
});
