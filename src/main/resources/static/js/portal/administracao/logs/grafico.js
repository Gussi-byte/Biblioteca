import { lerRespostaHttp } from '../../../compartilhado/api/http.js';
import { formatarNumero } from './formatacao.js';
import { deslocarJanela, escalaGrafico, janelaGrafico } from './intervalo-grafico.js';

const horario = instante => new Date(instante).toLocaleTimeString('pt-BR', { hour: '2-digit', minute: '2-digit' });
const completo = instante => new Date(instante).toLocaleString('pt-BR');
function vetor(documento, tag, atributos, texto) {
  const no = documento.createElementNS('http://www.w3.org/2000/svg', tag);
  Object.entries(atributos).forEach(([chave, valor]) => no.setAttribute(chave, String(valor)));
  if (texto != null) no.textContent = texto;
  return no;
}

function desenhar(svg, serie, janela) {
  const criar = (tag, atributos, texto) => vetor(svg.ownerDocument, tag, atributos, texto);
  const largura = Math.max(200, Math.round(svg.getBoundingClientRect?.().width || 640));
  const esquerda = 34;
  const direita = largura - 12;
  svg.setAttribute('viewBox', `0 0 ${largura} 240`);
  const { maximo, marcas } = escalaGrafico(serie);
  const duracao = Math.max(1, janela.ate - janela.de);
  const intervalo = Math.ceil(duracao / Math.max(1, serie.length));
  const x = instante => esquerda + Math.min(1, Math.max(0, (instante - janela.de) / duracao)) * (direita - esquerda);
  const y = valor => 196 - Math.max(0, Number(valor) || 0) / maximo * 176;
  svg.replaceChildren();
  marcas.forEach(valor => {
    svg.append(criar('line', { x1: esquerda, x2: direita, y1: y(valor), y2: y(valor), class: 'ops-logs__grid-line' }),
      criar('text', { x: esquerda - 8, y: y(valor) + 4, 'text-anchor': 'end', class: 'ops-logs__axis' }, formatarNumero(valor)));
  });
  for (let indice = 0; indice <= 8; indice++) {
    const instante = janela.de + duracao * indice / 8;
    svg.append(criar('line', { x1: x(instante), x2: x(instante), y1: 20, y2: 196, class: 'ops-logs__grid-line' }));
    if (indice % (largura < 420 ? 4 : 2) === 0) svg.append(criar('text', {
      x: x(instante), y: 222, 'text-anchor': indice === 0 ? 'start' : indice === 8 ? 'end' : 'middle', class: 'ops-logs__axis',
    }, horario(instante)));
  }
  for (const [campo, classe] of [['requisicoes', ''], ['erros', ' ops-logs__line--error']]) {
    const pontos = serie.map(ponto => ({
      x: x(new Date(ponto.instante).getTime() + intervalo / 2), y: y(ponto[campo]), ponto,
    }));
    svg.append(criar('polyline', { points: pontos.map(ponto => `${ponto.x},${ponto.y}`).join(' '), class: `ops-logs__line${classe}` }));
    pontos.forEach(({ x: cx, y: cy, ponto }) => {
      const marcador = criar('circle', { cx, cy, r: 3, class: `ops-logs__point${classe}` });
      marcador.append(criar('title', {}, `${horario(ponto.instante)}: ${formatarNumero(ponto[campo])} ${campo === 'erros' ? 'falhas 5xx' : 'requisições'}`));
      svg.append(marcador);
    });
  }
  svg.setAttribute('aria-label', `Requisições e falhas 5xx de ${completo(janela.de)} até ${completo(janela.ate)}. Escala de zero a ${maximo} requisições por intervalo.`);
}

export function iniciarGrafico(raiz) {
  const buscar = seletor => raiz.querySelector(seletor);
  const svg = buscar('[data-ops-chart]');
  const aviso = buscar('[data-ops-chart-state]');
  const anterior = buscar('[data-ops-chart-prev]');
  const proximo = buscar('[data-ops-chart-next]');
  let janela;
  let requisicao;
  let ultimosDados;
  let janelaExibida;
  let larguraAnterior = 0;
  const cancelar = () => { requisicao?.abort(); requisicao = null; botoes(false); };
  const botoes = ocupado => {
    anterior.disabled = ocupado || !janela || janela.de <= janela.inicioPeriodo;
    proximo.disabled = ocupado || !janela || janela.ate >= janela.fimPeriodo;
    svg.setAttribute('aria-busy', String(ocupado));
  };
  function renderizar(dados, intervaloConsultado) {
    ultimosDados = dados;
    janelaExibida = intervaloConsultado;
    desenhar(svg, dados.serie, janelaExibida);
    buscar('[data-ops-chart-period]').textContent = `${completo(janelaExibida.de)} — ${completo(janelaExibida.ate)}`;
    aviso.textContent = dados.requisicoes ? '' : 'Nenhuma requisição registrada neste intervalo.';
    aviso.hidden = Boolean(dados.requisicoes);
  }
  async function consultar(dadosExistentes) {
    cancelar();
    const atual = new AbortController();
    const intervaloConsultado = janela;
    requisicao = atual;
    botoes(true);
    // Mantém desenho e dimensões enquanto consulta; o aviso ocupa uma camada interna.
    if (!ultimosDados) desenhar(svg, [], intervaloConsultado);
    aviso.hidden = false;
    aviso.textContent = 'Consultando o intervalo…';
    try {
      let dados = dadosExistentes;
      if (!dados) {
        const parametros = new URLSearchParams({ de: new Date(intervaloConsultado.de).toISOString(), ate: new Date(intervaloConsultado.ate).toISOString() });
        const resposta = await fetch(`${raiz.dataset.serieEndpoint}?${parametros}`, {
          signal: atual.signal, credentials: 'same-origin', cache: 'no-store', headers: { Accept: 'application/json' },
        });
        dados = await lerRespostaHttp(resposta, { mensagemPadrao: 'Não foi possível consultar o gráfico.', redirecionarParaLogin: true });
      }
      if (requisicao === atual) renderizar(dados, intervaloConsultado);
    } catch (erro) {
      if (erro.name !== 'AbortError' && requisicao === atual) {
        aviso.textContent = `${erro.message} Use Sincronizar dados para tentar novamente.`;
        aviso.hidden = false;
      }
    } finally {
      if (requisicao === atual) botoes(false);
    }
  }
  anterior.addEventListener('click', () => { if (!anterior.disabled) { janela = deslocarJanela(janela, -1); consultar(); } });
  proximo.addEventListener('click', () => { if (!proximo.disabled) { janela = deslocarJanela(janela, 1); consultar(); } });
  const observador = typeof ResizeObserver === 'function' ? new ResizeObserver(([entrada]) => {
    const largura = Math.round(entrada.contentRect.width);
    if (largura > 0 && largura !== larguraAnterior) {
      larguraAnterior = largura;
      if (ultimosDados && janelaExibida) desenhar(svg, ultimosDados.serie, janelaExibida);
    }
  }) : null;
  observador?.observe(svg);
  return {
    atualizar(dados, parametros, { reiniciar = false } = {}) {
      const de = new Date(parametros.get('de')).getTime();
      const ate = new Date(parametros.get('ate')).getTime();
      // Mantém a posição ao paginar/filtrar o diário; datas novas abrem o intervalo final.
      const fim = !reiniciar && janela?.inicioPeriodo === de && janela?.fimPeriodo === ate ? janela.ate : ate;
      janela = janelaGrafico(de, ate, fim);
      return consultar(janela.de === de && janela.ate === ate ? dados : null);
    },
    cancelar,
    encerrar() { cancelar(); observador?.disconnect(); },
  };
}
