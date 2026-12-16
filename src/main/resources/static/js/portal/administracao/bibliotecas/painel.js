/** Consulta sob demanda; filtros são enviados ao banco sem recarregar o painel inteiro. */
import { consultarBibliotecas } from './api.js';
import { desenharBibliotecas } from './apresentacao.js';
import { iniciarDetalhesBiblioteca } from './detalhes.js';
import { iniciarAcoesBiblioteca } from './acoes.js';
import { iniciarSolicitacoesBiblioteca } from './solicitacoes.js';
import { resumoRelatorio, imprimirBibliotecas } from './relatorio.js';
import { animarEntradaPainel } from '../../componentes/animacao-abas.js';
const iniciados = new WeakSet();

export function iniciarBibliotecas(raiz) {
  if (!raiz || iniciados.has(raiz)) return;
  iniciados.add(raiz);
  const buscar = seletor => raiz.querySelector(seletor);
  const formulario = buscar('[data-libraries-filters]');
  const lista = buscar('[data-libraries-list]');
  const status = buscar('[data-libraries-status]');
  const navegacao = buscar('[data-libraries-pagination]');
  const anterior = buscar('[data-libraries-prev]');
  const proximo = buscar('[data-libraries-next]');
  const sincronizar = buscar('[data-libraries-refresh]');
  const total = buscar('[data-libraries-total]');
  const imprimir = buscar('[data-libraries-print]');
  const resumoImpressao = buscar('[data-libraries-print-summary]');
  const detalhes = iniciarDetalhesBiblioteca(buscar('[data-libraries-dialog]'));
  const acoes = iniciarAcoesBiblioteca(lista);
  const metricas = [...raiz.querySelectorAll('[data-libraries-metric]')];
  let pagina = 0, paginas = 1, carregou = false, consultando = false;
  let itens = new Map();
  const solicitacoes = iniciarSolicitacoesBiblioteca(raiz, () => atualizar(pagina));

  async function atualizar(destino = 0, animar = false) {
    if (consultando) return;
    const filtros = new FormData(formulario);
    consultando = true;
    imprimir.disabled = true;
    resumoImpressao.textContent = '';
    acoes.fechar();
    detalhes.fechar();
    itens.clear();
    raiz.setAttribute('aria-busy', 'true');
    const controles = [sincronizar, anterior, proximo, ...formulario.querySelectorAll('input, select, button:not([disabled])')];
    controles.forEach(controle => { controle.disabled = true; });
    navegacao.hidden = true;
    lista.replaceChildren();
    metricas.forEach(campo => { campo.textContent = '—'; });
    total.textContent = '';
    status.textContent = 'Consultando bibliotecas…';
    try {
      const dados = await consultarBibliotecas({ pagina: destino, busca: filtros.get('busca') || '',
        ordem: filtros.get('ordem'), visibilidade: filtros.get('visibilidade'), ativa: filtros.get('ativa') });
      pagina = dados.pagina;
      paginas = dados.paginas;
      itens = new Map(dados.itens.map(item => [String(item.id), item]));
      desenharBibliotecas(lista, dados.itens);
      const numero = valor => new Intl.NumberFormat('pt-BR').format(valor);
      metricas.forEach(campo => { campo.textContent = numero(dados.resumo[campo.dataset.librariesMetric]); });
      total.textContent = numero(dados.total) + (dados.total === 1 ? ' biblioteca encontrada' : ' bibliotecas encontradas');
      status.textContent = dados.itens.length ? '' : (dados.total === 0
        ? 'Nenhuma biblioteca corresponde à busca e aos filtros.' : 'Esta página não tem mais resultados. Volte à página anterior.');
      buscar('[data-libraries-page]').textContent = pagina < paginas ? 'Página ' + (pagina + 1) + ' de ' + paginas : 'Página fora do resultado atual';
      navegacao.hidden = dados.total === 0;
      resumoImpressao.textContent = resumoRelatorio(dados, filtros);
      carregou = true;
      void solicitacoes.atualizarContagem();
      if (animar && !raiz.hidden) animarEntradaPainel(raiz);
    } catch (erro) {
      status.textContent = erro.message || 'Não foi possível consultar as bibliotecas. Tente sincronizar novamente.';
      carregou = false;
    } finally {
      consultando = false;
      imprimir.disabled = !carregou;
      raiz.setAttribute('aria-busy', 'false');
      controles.forEach(controle => { controle.disabled = false; });
      anterior.disabled = pagina <= 0;
      proximo.disabled = pagina + 1 >= paginas;
    }
  }
  formulario.addEventListener('submit', evento => { evento.preventDefault(); atualizar(0); });
  formulario.addEventListener('change', evento => { if (evento.target.matches('select')) atualizar(0); });
  sincronizar.addEventListener('click', () => atualizar(pagina, true));
  lista.addEventListener('click', evento => {
    const botao = evento.target.closest('[data-library-details]');
    const item = botao && itens.get(botao.getAttribute('data-library-details'));
    if (item && !consultando) {
      const origem = botao.closest('details').querySelector('summary');
      acoes.fechar();
      detalhes.abrir(item, origem);
    }
  });
  imprimir.addEventListener('click', () => {
    if (!carregou || consultando) return;
    acoes.fechar();
    detalhes.fechar();
    solicitacoes.fechar();
    try { imprimirBibliotecas(raiz); }
    catch { status.textContent = 'Não foi possível abrir a impressão. Tente novamente.'; }
  });
  anterior.addEventListener('click', () => atualizar(Math.max(0, pagina - 1)));
  proximo.addEventListener('click', () => { if (pagina + 1 < paginas) atualizar(pagina + 1); });
  const abrir = () => {
    if (raiz.hidden) { acoes.fechar(); detalhes.fechar(); }
    else if (!carregou) atualizar(0, true);
  };
  new MutationObserver(abrir).observe(raiz, { attributes: true, attributeFilter: ['hidden'] });
  abrir();
}
