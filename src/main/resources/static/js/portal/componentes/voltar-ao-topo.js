const iniciados = new WeakSet();

/** Atalho de navegação do portal, fora dos painéis animados. */
export function iniciarVoltarAoTopo(documento = document, ambiente = documento.defaultView) {
  if (!ambiente || iniciados.has(documento)) return;
  iniciados.add(documento);
  const botao = documento.createElement('button');
  botao.type = 'button';
  botao.className = 'portal-back-top';
  botao.setAttribute('aria-label', 'Voltar ao topo da página');
  botao.title = 'Voltar ao topo';
  const icone = documento.createElement('i');
  icone.className = 'fa-solid fa-arrow-up';
  icone.setAttribute('aria-hidden', 'true');
  botao.append(icone);
  documento.body.append(botao);

  const atualizar = () => {
    const pagina = documento.scrollingElement || documento.documentElement;
    const restante = pagina.scrollHeight - ambiente.innerHeight - ambiente.scrollY;
    const visivel = ambiente.scrollY > 0 && restante <= 240;
    botao.classList.toggle('portal-back-top--visible', visivel);
    botao.tabIndex = visivel ? 0 : -1;
  };
  botao.addEventListener('click', () => {
    const destino = documento.querySelector('main h1, main h2, main');
    if (destino) {
      if (!destino.hasAttribute('tabindex')) destino.setAttribute('tabindex', '-1');
      destino.focus({ preventScroll: true });
    }
    const reduzirMovimento = ambiente.matchMedia('(prefers-reduced-motion: reduce)').matches;
    ambiente.scrollTo({ top: 0, behavior: reduzirMovimento ? 'instant' : 'smooth' });
  });
  ambiente.addEventListener('scroll', atualizar, { passive: true });
  ambiente.addEventListener('resize', atualizar, { passive: true });
  // Abas e filtros podem alterar o fim da página sem gerar um evento de rolagem.
  const observador = typeof ambiente.ResizeObserver === 'function' ? new ambiente.ResizeObserver(atualizar) : null;
  observador?.observe(documento.body);
  atualizar();
}
