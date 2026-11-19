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
  const tamanho = svg.getBoundingClientRect?.();
  const largura = Math.max(200, Math.round(tamanho?.width || 640));
  const altura = Math.max(180, Math.round(tamanho?.height || 240));
  const compacto = largura < 420;
  const esquerda = compacto ? 30 : 34;
  const direita = largura - 12;
  const topo = compacto ? 12 : 20;
  const base = altura - (compacto ? 34 : 44);
  svg.setAttribute('viewBox', `0 0 ${largura} ${altura}`);
  const { maximo, marcas } = escalaGrafico(serie);
  const duracao = Math.max(1, janela.ate - janela.de);
  const intervalo = Math.ceil(duracao / Math.max(1, serie.length));
  const x = instante => esquerda + Math.min(1, Math.max(0, (instante - janela.de) / duracao)) * (direita - esquerda);
  const y = valor => base - Math.max(0, Number(valor) || 0) / maximo * (base - topo);
  svg.replaceChildren();
  marcas.forEach(valor => {
    svg.append(criar('line', { x1: esquerda, x2: direita, y1: y(valor), y2: y(valor), class: 'ops-logs__grid-line' }),
      criar('text', { x: esquerda - 8, y: y(valor) + 4, 'text-anchor': 'end', class: 'ops-logs__axis' }, formatarNumero(valor)));
  });
  const divisoes = compacto ? 4 : 8;
  for (let indice = 0; indice <= divisoes; indice++) {
    const instante = janela.de + duracao * indice / divisoes;
    svg.append(criar('line', { x1: x(instante), x2: x(instante), y1: topo, y2: base, class: 'ops-logs__grid-line' }));
    if (indice % 2 === 0) svg.append(criar('text', {
      x: x(instante), y: base + 25, 'text-anchor': indice === 0 ? 'start' : indice === divisoes ? 'end' : 'middle', class: 'ops-logs__axis',
    }, horario(instante)));
  }
  for (const [campo, classe] of [['requisicoes', ''], ['erros', ' ops-logs__line--error']]) {
    const pontos = serie.map(ponto => ({
      x: x(new Date(ponto.instante).getTime() + intervalo / 2), y: y(ponto[campo]), ponto,
    }));
    svg.append(criar('polyline', { points: pontos.map(ponto => `${ponto.x},${ponto.y}`).join(' '), class: `ops-logs__line${classe}` }));
    pontos.forEach(({ x: cx, y: cy, ponto }) => {
      // A linha preserva os zeros; marcadores só destacam ocorrências reais.
      if (!Number(ponto[campo])) return;
      const marcador = criar('circle', { cx, cy, r: compacto ? 2.5 : 3, class: `ops-logs__point${classe}` });
      marcador.append(criar('title', {}, `${horario(ponto.instante)}: ${formatarNumero(ponto[campo])} ${campo === 'erros' ? 'falhas 5xx' : 'requisições'}`));
      svg.append(marcador);
    });
  }
  svg.setAttribute('aria-label', `Requisições e falhas 5xx de ${completo(janela.de)} até ${completo(janela.ate)}. Escala de zero a ${maximo} requisições por intervalo.`);
}

function exibirPeriodo(no, janela) {
  const documento = no.ownerDocument;
  const instante = valor => {
    const data = new Date(valor);
    const tempo = documento.createElement('time');
    tempo.dateTime = data.toISOString();
    const dia = documento.createElement('span');
    dia.textContent = data.toLocaleDateString('pt-BR');
    const hora = documento.createElement('strong');
    hora.textContent = data.toLocaleTimeString('pt-BR');
    tempo.append(dia, ' ', hora);
    return tempo;
  };
  const separador = documento.createElement('span');
  separador.className = 'ops-logs__period-separator';
  separador.setAttribute('aria-hidden', 'true');
  separador.textContent = '—';
  no.setAttribute('aria-label', `De ${completo(janela.de)} até ${completo(janela.ate)}`);
  no.replaceChildren(instante(janela.de), separador, instante(janela.ate));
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
  let tamanhoAnterior = '';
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
    exibirPeriodo(buscar('[data-ops-chart-period]'), janelaExibida);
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
    const tamanho = `${largura}:${Math.round(entrada.contentRect.height)}`;
    if (largura > 0 && tamanho !== tamanhoAnterior) {
      tamanhoAnterior = tamanho;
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
