const animacoes = new WeakMap();

export function cancelarEntradaPainel(painel) {
  (animacoes.get(painel) ?? []).forEach(animacao => animacao.cancel());
  animacoes.delete(painel);
}

/** Anima grupos, sem deslocar o layout nem deixar conteúdo invisível ao terminar. */
export function animarEntradaPainel(painel, ambiente = globalThis) {
  cancelarEntradaPainel(painel);
  if (painel.hidden || ambiente.document?.hidden
      || ambiente.matchMedia?.('(prefers-reduced-motion: reduce)')?.matches) return;
  let blocos = [...(painel.children ?? [])];
  if (blocos.length === 1 && blocos[0].classList?.contains('ops-logs')) {
    blocos = [...blocos[0].children];
  }
  const novas = blocos.filter(bloco => !bloco.hidden && typeof bloco.animate === 'function').map((bloco, indice) =>
    bloco.animate([
      { opacity: 0, transform: 'translateY(16px)' },
      { opacity: 1, transform: 'translateY(0)' },
    ], { duration: 380, delay: Math.min(indice, 6) * 35, easing: 'cubic-bezier(.2,.7,.2,1)', fill: 'backwards' }));
  animacoes.set(painel, novas);
}
