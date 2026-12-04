/** Confere que período, horários, valores e limites se movem juntos sem inventar medições. */
import assert from 'node:assert/strict';
import test from 'node:test';
import { AMOSTRAS } from './fixtures/amostras.js';
import { criarHorasDemonstrativas } from './fixtures/amostras-tempo.js';
import { criarJanelaHoras, moverIntervalo, amostraDoIntervalo, rotuloJanela } from '../../../../main/resources/static/js/portal/administracao/engajamento/navegacao-tempo.js';
import { resumirTempoUso, pontosFrequencia, colunasFrequencia } from '../../../../main/resources/static/js/portal/administracao/engajamento/frequencia.js';
const amostra = AMOSTRAS.semana;
const HORA = 3_600_000;

test('abre as últimas seis horas e limita o avanço aos dados disponíveis', () => {
  const ultima = criarJanelaHoras(amostra);
  assert.equal(new Date(ultima.de).toISOString(), '2026-12-02T18:00:00.000Z');
  assert.equal(ultima.ate - ultima.de, 6 * HORA);
  assert.deepEqual(moverIntervalo(ultima, 1), ultima);
  let primeira = ultima;
  for (let i = 0; i < 40; i++) primeira = moverIntervalo(primeira, -1);
  assert.equal(new Date(primeira.de).toISOString(), '2026-11-26T00:00:00.000Z');
  assert.deepEqual(moverIntervalo(primeira, -1), primeira);
  assert.deepEqual(moverIntervalo(moverIntervalo(ultima, -1), 1), ultima);
});

test('um clique altera período, eixo e série; voltar recupera os mesmos valores', () => {
  const ultima = criarJanelaHoras(amostra), anterior = moverIntervalo(ultima, -1);
  const consulta = amostraDoIntervalo(amostra, ultima), antes = amostraDoIntervalo(amostra, anterior);
  assert.equal(rotuloJanela(amostra, 'hora', ultima), '02/12/2026 · 18:00–24:00');
  assert.equal(rotuloJanela(amostra, 'hora', anterior), '02/12/2026 · 12:00–18:00');
  assert.deepEqual(colunasFrequencia(consulta, 'hora').colunas.map(p=>p.rotulo), ['18:00','19:00','20:00','21:00','22:00','23:00']);
  assert.deepEqual(colunasFrequencia(antes, 'hora').colunas.map(p=>p.rotulo), ['12:00','13:00','14:00','15:00','16:00','17:00']);
  assert.notDeepEqual(pontosFrequencia(consulta, 'hora'), pontosFrequencia(antes, 'hora'));
  assert.notEqual(resumirTempoUso(consulta).minutos, resumirTempoUso(antes).minutos);
  assert.deepEqual(amostraDoIntervalo(amostra, moverIntervalo(anterior, 1)), consulta);
});

test('atravessa a meia-noite sem repetir nem perder horários', () => {
  const madrugada = criarJanelaHoras(amostra, Date.parse('2026-12-02T06:00:00Z'));
  const noite = moverIntervalo(madrugada, -1);
  assert.equal(rotuloJanela(amostra, 'hora', madrugada), '02/12/2026 · 00:00–06:00');
  assert.equal(rotuloJanela(amostra, 'hora', noite), '01/12/2026 · 18:00–24:00');
  const pontos = pontosFrequencia(amostraDoIntervalo(amostra, noite), 'hora');
  assert.equal(pontos.at(-1).detalhe, '01/12/2026 · Horário: 23:00–23:59');
  assert.equal(pontos.length, 6, '24:00 é um limite, não uma sétima medição.');
});

test('percorrer os 28 intervalos conserva todas as 168 horas e os totais da semana', () => {
  let janela = criarJanelaHoras(amostra), sessoes = 0, segundos = 0;
  const instantes = new Set();
  for (let i = 0; i < 28; i++) {
    const consulta = amostraDoIntervalo(amostra, janela);
    const resumo = resumirTempoUso(consulta);
    sessoes += resumo.sessoes; segundos += resumo.segundos;
    for (const intervalo of consulta.tempoUso.intervalos) {
      assert.ok(intervalo.instante >= janela.de && intervalo.instante < janela.ate);
      assert.ok(!instantes.has(intervalo.instante)); instantes.add(intervalo.instante);
    }
    janela = moverIntervalo(janela, -1);
  }
  assert.equal(instantes.size, 168);
  assert.equal(sessoes, 240); assert.equal(segundos, 93180);
});

test('ausência de medição mantém o horário, sem linha falsa ou duração inventada', () => {
  const madrugada = criarJanelaHoras(amostra, Date.parse('2026-11-28T06:00:00Z'));
  const consulta = amostraDoIntervalo(amostra, madrugada);
  const pontos = pontosFrequencia(consulta, 'hora');
  assert.equal(pontos.length, 6);
  assert.ok(pontos.every(p=>p.minutos === null && p.sessoes === 0));
  assert.equal(resumirTempoUso(consulta).minutos, null);
  assert.equal(colunasFrequencia(consulta, 'hora').colunas[0].rotulo, '00:00');
  assert.equal(colunasFrequencia(consulta, 'hora').colunas.at(-1).rotulo, '05:00');
});

test('sincronizar preserva o intervalo e o modo diário conserva a visão semanal', () => {
  const janela = moverIntervalo(criarJanelaHoras(amostra), -1);
  assert.deepEqual(criarJanelaHoras(amostra, janela.ate), janela);
  assert.equal(rotuloJanela(amostra, 'dia', janela), '26/11/2026 — 02/12/2026');
  assert.equal(pontosFrequencia(amostra).length, 7);
});

test('sem datas válidas não cria uma janela nem preenche o gráfico com zeros', () => {
  assert.equal(criarJanelaHoras({}), null);
  assert.equal(criarJanelaHoras({tempoUso:{dias:[['inválida',1,60]]}}), null);
  assert.equal(rotuloJanela({}, 'dia', null), 'Sem período disponível');
  assert.deepEqual(amostraDoIntervalo({}, null), { tempoUso: { intervalos: [] } });
});

test('geração demonstrativa conserva totais pequenos e não produz sessões negativas', () => {
  for (const sessoes of [0, 1, 18, 24, 44, 100]) {
    const segundos = sessoes * 123;
    const horas = criarHorasDemonstrativas(sessoes, segundos);
    assert.equal(horas.length, 24);
    assert.equal(horas.reduce((soma, hora) => soma + hora[0], 0), sessoes);
    assert.equal(horas.reduce((soma, hora) => soma + hora[1], 0), segundos);
    assert.ok(horas.every(([n, s]) => Number.isInteger(n) && Number.isInteger(s) && n >= 0 && s >= 0 && (n > 0 || s === 0)));
  }
  assert.throws(() => criarHorasDemonstrativas(-1, 0));
  assert.throws(() => criarHorasDemonstrativas(0, 60));
});
