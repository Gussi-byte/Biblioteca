/** Prévia em colunas: períodos independentes, tooltip acessível e distinção entre zero e ausência. */
import { colunasFrequencia, formatarTempo } from './frequencia.js';
const numero = valor => new Intl.NumberFormat('pt-BR').format(valor);

export function desenharColunas(raiz, amostra, modo = 'dia') {
  const { maximo, colunas } = colunasFrequencia(amostra, modo);
  const documento = raiz.ownerDocument;
  const criar = (tag, texto) => { const no = documento.createElement(tag); no.textContent = texto; return no; };
  raiz.querySelector('[data-engagement-y]').replaceChildren(...Array.from({ length: 5 }, (_, i) => {
    const marco = criar('span', numero(maximo * (4 - i) / 4));
    marco.style.top = (i * 25) + '%'; return marco;
  }));
  const eixo = raiz.querySelector('[data-engagement-x]');
  // Dias e horas usam o mesmo centro de cada coluna; o limite final fica na tag do período.
  const marcas = colunas.map((c, i) => ({ rotulo: c.rotulo, posicao: (i + .5) / colunas.length * 100 }));
  eixo.replaceChildren(...marcas.map(p => {
    const marco = criar('span', p.rotulo); marco.style.left = p.posicao + '%'; return marco;
  }));
  const tooltip = raiz.querySelector('#engagement-chart-tooltip');
  const area = tooltip.parentElement;
  const grupo = raiz.querySelector('[data-engagement-columns]');
  grupo.style.setProperty('--column-count', Math.max(1, colunas.length));
  let ativo;
  const ocultar = () => { tooltip.hidden = true; ativo?.classList.remove('is-active'); };
  ocultar();
  const botoes = colunas.map((coluna, indice) => {
    const valor = coluna.estado === 'sem-sessoes' ? 'Sem sessões no intervalo'
      : coluna.estado === 'sem-medicao' ? 'Sem medição válida' : formatarTempo(coluna.minutos) + ' por sessão · ' + numero(coluna.sessoes) + ' sessões';
    const botao = criar('button', '');
    botao.type = 'button'; botao.tabIndex = indice === 0 ? 0 : -1;
    botao.className = 'engagement__column engagement__column--' + coluna.estado;
    botao.style.setProperty('--column-height', coluna.altura + '%');
    botao.setAttribute('aria-label', coluna.detalhe + '. ' + valor + '.');
    const barra = criar('span', ''); barra.className = 'engagement__column-fill'; barra.setAttribute('aria-hidden', 'true'); botao.append(barra);
    const mostrar = () => {
      ocultar(); ativo = botao; botao.classList.add('is-active');
      tooltip.querySelector('[data-chart-tooltip-label]').textContent = coluna.detalhe;
      tooltip.querySelector('[data-chart-tooltip-value]').textContent = valor;
      tooltip.hidden = false;
      const x = area.clientWidth * (indice + .5) / colunas.length;
      const y = area.clientHeight * (1 - coluna.altura / 100);
      tooltip.style.left = Math.max(8, Math.min(area.clientWidth - tooltip.offsetWidth - 8, x - tooltip.offsetWidth / 2)) + 'px';
      tooltip.style.top = Math.max(8, Math.min(area.clientHeight - tooltip.offsetHeight - 8, y - tooltip.offsetHeight - 12)) + 'px';
    };
    botao.addEventListener('pointerenter', mostrar); botao.addEventListener('pointerleave', ocultar);
    botao.addEventListener('focus', mostrar); botao.addEventListener('blur', ocultar); botao.addEventListener('click', mostrar);
    botao.addEventListener('keydown', evento => {
      if (evento.key === 'Escape') { ocultar(); return; }
      const alvo = evento.key === 'Home' ? 0 : evento.key === 'End' ? colunas.length - 1
        : evento.key === 'ArrowRight' ? Math.min(indice + 1, colunas.length - 1) : evento.key === 'ArrowLeft' ? Math.max(indice - 1, 0) : null;
      if (alvo == null) return;
      evento.preventDefault(); botoes.forEach((b, i) => { b.tabIndex = i === alvo ? 0 : -1; }); botoes[alvo].focus({ preventScroll: true });
    });
    return botao;
  });
  grupo.replaceChildren(...botoes);
  const semSessoes = colunas.some(c => c.estado === 'sem-sessoes');
  const semMedicao = colunas.some(c => c.estado === 'sem-medicao');
  const vazio = raiz.querySelector('[data-engagement-chart-empty]');
  vazio.hidden = colunas.some(c => c.minutos != null);
  vazio.textContent = semSessoes && !semMedicao ? 'Sem sessões no intervalo' : 'Sem medições no intervalo';
  const legenda = ['Média das sessões iniciadas ' + (modo === 'hora' ? 'em cada hora.' : 'em cada dia.') + ' Consulte as colunas.'];
  if (semSessoes) legenda.push('Traço na base: sem sessões.');
  if (semMedicao) legenda.push('Traço na base: sem medição válida.');
  const legendaCurta = ['Média por ' + (modo === 'hora' ? 'hora.' : 'dia.') + ' Toque nas colunas.'];
  if (semSessoes || semMedicao) legendaCurta.push('Traço: sem medição.');
  const completo = criar('span', legenda.join(' ')); completo.className = 'engagement__copy-full';
  const compacto = criar('span', legendaCurta.join(' ')); compacto.className = 'engagement__copy-compact';
  raiz.querySelector('[data-engagement-chart-caption]').replaceChildren(completo, compacto);
}
