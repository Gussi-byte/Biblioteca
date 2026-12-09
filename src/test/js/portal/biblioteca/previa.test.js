import assert from 'node:assert/strict';
import test from 'node:test';
import { montarPrevia, resumirHorarios, validarArquivo, LIMITE_IMAGEM } from '../../../../main/resources/static/js/portal/biblioteca/regras/previa.js';

// A prévia precisa ser legível antes do preenchimento, sem inventar endereço ou horários.
test('dados vazios possuem alternativas e valores preenchidos são aparados', () => {
  const vazia = montarPrevia({});
  assert.equal(vazia.nome, 'Nome da sua biblioteca');
  assert.equal(vazia.localizacao, 'Cidade e região');
  assert.equal(vazia.horarios, 'Horário não informado');
  const previa = montarPrevia({ nome: '  Minha Biblioteca  ', cidade: ' Pires do Rio ', regiao: ' GO ', pais: 'Brasil', visibilidade: 'PRIVADA' });
  assert.equal(previa.nome, 'Minha Biblioteca');
  assert.equal(previa.localizacao, 'Pires do Rio · GO');
  assert.equal(previa.privada, true);
  assert.equal(previa.endereco, 'Não informado');
});

test('texto permanece literal para ser apresentado com textContent', () => {
  const texto = '<img src=x onerror=alert(1)>';
  assert.equal(montarPrevia({ nome: texto }).nome, texto);
  assert.equal(montarPrevia({ visibilidade: '<script>' }).privada, false);
});

// Só resumimos períodos iguais; os horários distintos continuam disponíveis nos detalhes.
test('resume semana, dia isolado e horários diferentes sem alterar a coleção', () => {
  const semana = [1,2,3,4,5].map(dia => ({ dia, inicio: '09:00', fim: '18:00' }));
  assert.equal(resumirHorarios(semana), 'Seg–Sex · 09:00–18:00');
  assert.equal(resumirHorarios([semana[0]]), 'Segunda-feira · 09:00–18:00');
  const diferentes = [semana[0], { dia: 2, inicio: '14:00', fim: '20:00' }];
  assert.equal(resumirHorarios(diferentes), '2 dias de funcionamento');
  assert.equal(resumirHorarios([{ dia: 1, inicio: '18:00', fim: '09:00' }]), 'Confira os horários');
  assert.equal(resumirHorarios([{ dia: 1, inicio: '', fim: '09:00' }]), 'Confira os horários');
  assert.equal(semana.length, 5);
});

test('recusa arquivo vazio, acima do limite ou com formato não aceito', () => {
  assert.ok(validarArquivo({ type: 'image/jpeg', size: 0 }));
  assert.ok(validarArquivo({ type: 'image/jpeg', size: LIMITE_IMAGEM + 1 }));
  assert.ok(validarArquivo({ type: 'image/svg+xml', size: 100 }));
  assert.equal(validarArquivo({ type: 'image/jpeg', size: LIMITE_IMAGEM }), '');
});

test('confere a assinatura do arquivo, além do MIME informado pelo navegador', () => {
  assert.equal(validarArquivo({ type: 'image/jpeg', size: 20 }, new Uint8Array([255,216,255])), '');
  assert.equal(validarArquivo({ type: 'image/png', size: 20 }, new Uint8Array([137,80,78,71,13,10,26,10])), '');
  assert.equal(validarArquivo({ type: 'image/webp', size: 20 }, new Uint8Array([82,73,70,70,0,0,0,0,87,69,66,80])), '');
  assert.ok(validarArquivo({ type: 'image/png', size: 20 }, new Uint8Array([255,216,255])));
  assert.ok(validarArquivo({ type: 'image/jpeg', size: 20 }, new Uint8Array([60,115,118,103])));
});
