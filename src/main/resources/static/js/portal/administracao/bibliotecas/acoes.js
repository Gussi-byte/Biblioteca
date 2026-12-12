/** Disclosure nativo: teclado, um menu por vez e fechamento fora do card. */
export function iniciarAcoesBiblioteca(lista) {
  const documento = lista.ownerDocument;
  const seletor = '.admin-libraries__menu';
  const fechar = (devolverFoco = false) => {
    const abertos = [...lista.querySelectorAll(seletor + '[open]')];
    for (const menu of abertos) {
      menu.open = false;
      if (devolverFoco) menu.querySelector('summary').focus();
    }
    return abertos.length > 0;
  };
  lista.addEventListener('click', evento => {
    const botao = evento.target.closest?.('.admin-libraries__menu-trigger');
    if (!botao) return;
    const atual = botao.closest(seletor);
    for (const outro of lista.querySelectorAll(seletor + '[open]')) if (outro !== atual) outro.open = false;
  });
  documento.addEventListener('scroll', evento => {
    if (!evento.target.closest?.('.admin-libraries__menu-panel')) fechar();
  }, true);
  documento.defaultView.addEventListener('resize', () => fechar());
  lista.addEventListener('toggle', evento => {
    const menu = evento.target;
    if (!menu.matches?.(seletor) || !menu.open) return;
    for (const outro of lista.querySelectorAll(seletor + '[open]')) if (outro !== menu) outro.open = false;
    const painel = menu.querySelector('.admin-libraries__menu-panel');
    const botao = menu.querySelector('summary').getBoundingClientRect();
    const janela = documento.defaultView;
    painel.style.maxHeight = '';
    const abaixo = Math.max(0, janela.innerHeight - botao.bottom - 12);
    const acima = Math.max(0, botao.top - 12);
    const subir = abaixo < painel.scrollHeight && acima > abaixo;
    menu.dataset.placement = subir ? 'top' : 'bottom';
    painel.style.maxHeight = Math.max(1, subir ? acima : abaixo) + 'px';
  }, true);
  documento.addEventListener('click', evento => {
    if (!lista.contains(evento.target) || !evento.target.closest?.(seletor)) fechar();
  });
  documento.addEventListener('keydown', evento => {
    if (evento.key === 'Escape' && fechar(true)) evento.preventDefault();
  });
  lista.addEventListener('focusout', evento => {
    const menu = evento.target.closest?.(seletor);
    if (menu && !menu.contains(evento.relatedTarget)) menu.open = false;
  });
  return { fechar };
}
