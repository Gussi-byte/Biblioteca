/** Alterna áreas locais; não navega, busca HTML nem altera permissões. */
import { animarEntradaPainel, cancelarEntradaPainel } from './animacao-abas.js';

export function iniciarAbasAdministracao(raiz) {
  if (!raiz) return;
  const abas = [...raiz.querySelectorAll('[data-admin-tab]')];
  const paineis = [...raiz.querySelectorAll('[data-admin-panel]')];
  if (!abas.length || !paineis.length) return;

  const indisponivel = aba => aba.getAttribute('aria-disabled') === 'true';
  const focarAba = aba => {
    abas.forEach(item => { item.tabIndex = item === aba ? 0 : -1; });
    aba.focus();
  };

  const selecionar = (nome, focar = false) => {
    const aba = abas.find(item => item.dataset.adminTab === nome);
    if (!aba || indisponivel(aba) || !paineis.some(item => item.dataset.adminPanel === nome)) return;
    abas.forEach(item => {
      const ativa = item === aba;
      item.setAttribute('aria-selected', String(ativa));
      item.tabIndex = ativa ? 0 : -1;
    });
    paineis.forEach(item => {
      const abrir = item.dataset.adminPanel === nome;
      const estavaOculto = item.hidden;
      item.hidden = !abrir;
      if (abrir && estavaOculto) animarEntradaPainel(item);
      else if (!abrir) cancelarEntradaPainel(item);
    });
    if (focar) focarAba(aba);
  };

  abas.forEach((aba, indice) => {
    aba.addEventListener('click', () => selecionar(aba.dataset.adminTab));
    aba.addEventListener('keydown', evento => {
      let destino;
      if (evento.key === 'ArrowRight') destino = (indice + 1) % abas.length;
      else if (evento.key === 'ArrowLeft') destino = (indice + abas.length - 1) % abas.length;
      else if (evento.key === 'Home') destino = 0;
      else if (evento.key === 'End') destino = abas.length - 1;
      else return;
      evento.preventDefault();
      const proxima = abas[destino];
      // Abas em preparação podem receber foco para explicar a indisponibilidade.
      if (indisponivel(proxima)) focarAba(proxima);
      else selecionar(proxima.dataset.adminTab, true);
    });
  });
  raiz.querySelectorAll('[data-admin-open]').forEach(botao => {
    botao.addEventListener('click', () => selecionar(botao.dataset.adminOpen, true));
  });
  selecionar(abas.find(item => item.getAttribute('aria-selected') === 'true' && !indisponivel(item))?.dataset.adminTab
    ?? abas.find(item => !indisponivel(item))?.dataset.adminTab);
}
