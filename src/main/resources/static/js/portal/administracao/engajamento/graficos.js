/** Desenha gráficos locais com SVG e DOM seguro, sem bibliotecas ou rastreadores. */
import { linhasCalor, percentual } from './indicadores.js';
import { listarPaginas } from './paginas.js';
const numero = valor => new Intl.NumberFormat('pt-BR').format(valor);
const taxa = valor => valor == null ? '—' : `${new Intl.NumberFormat('pt-BR', { maximumFractionDigits: 1 }).format(valor)}%`;

function elemento(raiz, tag, classe, texto) {
  const no = raiz.ownerDocument.createElement(tag);
  if (classe) no.className = classe;
  if (texto != null) no.textContent = texto;
  return no;
}

export function desenharFunil(raiz, etapas) {
  const lista = raiz.querySelector('[data-engagement-funnel]');
  lista.replaceChildren(...etapas.map((etapa, indice) => {
    const item = elemento(raiz, 'li', 'engagement__funnel-step');
    const cabecalho = elemento(raiz, 'div', 'engagement__funnel-heading');
    cabecalho.append(elemento(raiz, 'span', '', `${String(indice + 1).padStart(2, '0')} · ${etapa.nome}`), elemento(raiz, 'strong', '', numero(etapa.quantidade)));
    const trilho = elemento(raiz, 'div', 'engagement__track');
    trilho.setAttribute('aria-hidden', 'true');
    const barra = elemento(raiz, 'span');
    barra.style.width = `${percentual(etapa.quantidade, etapas[0].quantidade) ?? 0}%`;
    trilho.append(barra);
    item.append(cabecalho, trilho, elemento(raiz, 'small', '', `${taxa(percentual(etapa.quantidade, etapas[0].quantidade))} das visitas autenticadas`));
    return item;
  }));
}

export function desenharCalor(raiz, amostra) {
  // Zero é apenas a apresentação padrão; ausência de coleta continua nula nos dados.
  const linhas = linhasCalor({ picosSimultaneos: amostra.picosSimultaneos?.length
    ? amostra.picosSimultaneos
    : (amostra.serie ?? []).map(([data]) => ({ data, valores: Array(6).fill(null) })) });
  const maximo = Math.max(1, ...linhas.flatMap(linha => linha.valores).filter(Number.isFinite));
  const faixas = ['00–04h', '04–08h', '08–12h', '12–16h', '16–20h', '20–24h'];
  const corpo = raiz.querySelector('[data-engagement-heat]');
  if (!linhas.length) {
    const linha = elemento(raiz, 'tr'), vazio = elemento(raiz, 'td', '', 'Sem medições de acessos simultâneos no período.');
    vazio.colSpan = 7; linha.append(vazio); corpo.replaceChildren(linha); return;
  }
  corpo.replaceChildren(...linhas.map(({ dia, valores }) => {
    const tr = elemento(raiz, 'tr');
    const nome = elemento(raiz, 'th');
    nome.scope = 'row';
    const [semana, data] = dia.split(' · ');
    const rotulo = elemento(raiz, 'span', 'engagement__heat-day');
    rotulo.append(elemento(raiz, 'span', 'engagement__heat-weekday', semana), elemento(raiz, 'span', 'engagement__heat-separator', ' · '), elemento(raiz, 'span', 'engagement__heat-date', data));
    nome.append(rotulo);
    tr.append(nome, ...valores.map((valor, i) => {
      const nivel = valor == null ? 0 : valor === 0 ? 0 : Math.min(4, Math.ceil(valor / maximo * 4));
      const celula = elemento(raiz, 'td', `engagement__heat-cell engagement__heat-cell--${nivel}`, numero(valor ?? 0));
      const detalhe = `${dia}, ${faixas[i]}: ${valor == null ? 'sem medição registrada; zero exibido como padrão' : numero(valor) + ' sessões simultâneas (pico)'}`;
      celula.setAttribute('aria-label', detalhe);
      celula.title = detalhe;
      return celula;
    }));
    return tr;
  }));
}

export function desenharPaginas(raiz, contagens) {
  const paginas = listarPaginas(contagens);
  const total = paginas.reduce((soma, pagina) => soma + pagina.quantidade, 0);
  raiz.querySelector('[data-engagement-value="paginas-mapeadas"]').textContent = numero(paginas.length) + ' páginas';
  raiz.querySelector('[data-engagement-pages]').replaceChildren(...paginas.map(({ nome, grupo, quantidade }, i) => {
    const item = elemento(raiz, 'li', 'engagement__page');
    const titulo = elemento(raiz, 'span', 'engagement__page-name');
    const tag = elemento(raiz, 'strong', 'engagement__page-tag', nome);
    tag.title = grupo;
    titulo.append(elemento(raiz, 'small', '', String(i + 1).padStart(2, '0')), tag);
    const valor = elemento(raiz, 'span', 'engagement__page-value');
    valor.append(elemento(raiz, 'strong', '', numero(quantidade)), elemento(raiz, 'small', '', taxa(percentual(quantidade, total))));
    item.append(titulo, valor);
    return item;
  }));
}
