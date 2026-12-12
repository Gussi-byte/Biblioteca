/** Detalhes usam dados autorizados da página como texto e devolvem foco ao acionador. */
import assert from 'node:assert/strict';
import test from 'node:test';
import { iniciarDetalhesBiblioteca } from '../../../../main/resources/static/js/portal/administracao/bibliotecas/detalhes.js';
import { formatarDataHora } from '../../../../main/resources/static/js/compartilhado/utilitarios/datas.js';
test('abre detalhes sem HTML arbitrário, com fallbacks e fechamento', () => {
  const campos = new Map();
  let fechou, foco = 0;
  const dialogo = { open: false, addEventListener: (_, callback) => { fechou = callback; },
    querySelector(seletor) { if (!campos.has(seletor)) campos.set(seletor, {}); return campos.get(seletor); },
    showModal() { this.open = true; }, close() { this.open = false; fechou(); } };
  const detalhes = iniciarDetalhesBiblioteca(dialogo);
  detalhes.abrir({ nome: '<img src=x>', descricao: '<script>teste</script>', visibilidade: 'PRIVADA',
    ativa: false, cidade: null, pais: null, atualizadoEm: '2026-12-10T13:45:20' }, { focus() { foco++; } });
  assert.equal(campos.get('[data-library-detail="nome"]').textContent, '<img src=x>');
  assert.equal(campos.get('[data-library-detail="descricao"]').textContent, '<script>teste</script>');
  assert.equal(campos.get('[data-library-detail="localizacao"]').textContent, 'Não informado');
  assert.equal(campos.get('[data-library-detail="ativa"]').textContent, 'Inativa');
  assert.equal(campos.get('[data-library-detail="atualizadoEm"]').textContent, '10/12/2026, 13:45');
  assert.ok(dialogo.open);
  detalhes.fechar();
  assert.equal(foco, 1);
  assert.equal(dialogo.open, false);
});
test('data local não muda de dia por conversão de fuso e ausência é explícita', () => {
  assert.equal(formatarDataHora('2026-12-10T00:15:00'), '10/12/2026, 00:15');
  assert.equal(formatarDataHora(null, 'Não informada'), 'Não informada');
  assert.equal(formatarDataHora('<script>', 'Não informada'), 'Não informada');
});
