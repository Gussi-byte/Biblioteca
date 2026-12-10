/** Carrega sob demanda e mantém paginação/filtros locais sem recarregar o painel inteiro. */
import { consultarBibliotecas } from './api.js';
import { desenharBibliotecas } from './apresentacao.js';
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
  let pagina = 0, paginas = 1, carregou = false, consultando = false;

  async function atualizar(destino = 0) {
    if (consultando) return;
    const filtros = new FormData(formulario);
    consultando = true;
    imprimir.disabled = true;
    resumoImpressao.textContent = '';
    raiz.setAttribute('aria-busy', 'true');
    const controles = [sincronizar, anterior, proximo, ...formulario.querySelectorAll('select')];
    controles.forEach(controle => { controle.disabled = true; });
    navegacao.hidden = true;
    lista.replaceChildren();
    total.textContent = '';
    status.textContent = 'Consultando bibliotecas…';
    try {
      const dados = await consultarBibliotecas({ pagina: destino,
        visibilidade: filtros.get('visibilidade'), ativa: filtros.get('ativa') });
      // Exclusão externa pode esvaziar a página atual; a navegação permite voltar.
      pagina = dados.pagina;
      paginas = dados.paginas;
      desenharBibliotecas(lista, dados.itens);
      total.textContent = new Intl.NumberFormat('pt-BR').format(dados.total) + ' no resultado';
      status.textContent = dados.itens.length ? '' : (dados.total === 0
        ? 'Nenhuma biblioteca corresponde aos filtros.' : 'Esta página não tem mais resultados. Volte à página anterior.');
      buscar('[data-libraries-page]').textContent = pagina < paginas ? 'Página ' + (pagina + 1) + ' de ' + paginas : 'Página fora do resultado atual';
      navegacao.hidden = dados.total === 0;
      resumoImpressao.textContent = resumoRelatorio(dados, filtros);
      carregou = true;
      animarEntradaPainel(raiz);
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
  formulario.addEventListener('change', () => atualizar(0));
  sincronizar.addEventListener('click', () => atualizar(pagina));
  imprimir.addEventListener('click', () => {
    if (!carregou || consultando) return;
    try { imprimirBibliotecas(raiz); }
    catch { status.textContent = 'Não foi possível abrir a impressão. Tente novamente.'; }
  });
  anterior.addEventListener('click', () => atualizar(Math.max(0, pagina - 1)));
  proximo.addEventListener('click', () => { if (pagina + 1 < paginas) atualizar(pagina + 1); });
  const abrir = () => { if (!raiz.hidden && !carregou) atualizar(0); };
  new MutationObserver(abrir).observe(raiz, { attributes: true, attributeFilter: ['hidden'] });
  abrir();
}
