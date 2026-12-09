/** Consulta totais reais e preserva a navegação do gráfico durante a sincronização. */
import { imprimirSecao } from '../../componentes/impressao-secao.js';
import { animarEntradaPainel } from '../../componentes/animacao-abas.js';
import { consultarEngajamento } from './api.js';
import { semanaCivil } from './periodos.js';
import { resumirTempoUso, formatarTempo } from './frequencia.js';
import { criarJanelaHoras, moverIntervalo, amostraDoIntervalo, rotuloJanela } from './navegacao-tempo.js';
import { resumir, resumirFluxo, rotulosRetorno } from './indicadores.js';
import { desenharColunas } from './colunas.js';
import { desenharFunil, desenharCalor, desenharPaginas } from './graficos.js';
const iniciados = new WeakSet();
const numero = new Intl.NumberFormat('pt-BR');
const totalPaginas = new Intl.NumberFormat('pt-BR', { useGrouping: false, maximumFractionDigits: 0 });
const dataCurta = data => new Date(data + 'T12:00:00Z').toLocaleDateString('pt-BR', { day: '2-digit', month: '2-digit', timeZone: 'UTC' });
const percentual = valor => valor == null ? '—' : `${new Intl.NumberFormat('pt-BR', { maximumFractionDigits: 1 }).format(valor)}%`;

export function iniciarEngajamento(raiz) {
  if (!raiz || iniciados.has(raiz)) return;
  iniciados.add(raiz);
  raiz.querySelector('[data-engagement-print]').disabled = true;
  let amostra = null, consultando = false;
  let frequencia = 'dia';
  let janela = null;
  const modos = [...raiz.querySelectorAll('[data-engagement-frequency]')];
  const anterior = raiz.querySelector('[data-engagement-chart-prev]');
  const proximo = raiz.querySelector('[data-engagement-chart-next]');
  const periodo = raiz.querySelector('[data-engagement-chart-period]');
  const atualizarFrequencia = () => {
    if (!amostra) return;
    const porHora = frequencia === 'hora';
    const consulta = porHora ? amostraDoIntervalo(amostra, janela) : amostra;
    modos.forEach(botao => botao.setAttribute('aria-pressed', String(botao.dataset.engagementFrequency === frequencia)));
    anterior.hidden = proximo.hidden = !porHora;
    anterior.disabled = !porHora || !janela || janela.de <= janela.inicioPeriodo;
    proximo.disabled = !porHora || !janela || janela.ate >= janela.fimPeriodo;
    periodo.textContent = rotuloJanela(amostra, frequencia, janela);
    escrever('grafico-total', formatarTempo(resumirTempoUso(consulta).minutos));
    raiz.querySelector('[data-engagement-time-scope]').textContent = porHora ? 'de uso médio no intervalo' : 'de uso médio nos 7 dias';
    desenharColunas(raiz, consulta, frequencia);
  };
  const escrever = (campo, valor) => { raiz.querySelector(`[data-engagement-value="${campo}"]`).textContent = valor; };
  const apresentar = () => {
    janela = criarJanelaHoras(amostra, janela?.ate);
    raiz.querySelector('[data-engagement-print]').disabled = false;
    const resumo = resumir(amostra);
    const fluxo = resumirFluxo(amostra.funil);
    const semanaCadastros = semanaCivil(amostra.referencia);
    const possuiDados = resumo.visualizacoes > 0;
    escrever('visualizacoes', totalPaginas.format(resumo.visualizacoes));
    escrever('fluxo-base', numero.format(fluxo.base));
    escrever('fluxo-entradas', numero.format(fluxo.entradas));
    escrever('fluxo-reservas', numero.format(fluxo.reservas));
    const estado = raiz.querySelector('[data-engagement-flow-state]');
    estado.textContent = fluxo.estado.nome;
    estado.className = 'engagement__flow-badge engagement__flow-badge--' + fluxo.estado.chave;
    escrever('cadastros', numero.format(resumo.cadastrosSemana));
    escrever('semana-cadastros', semanaCadastros.descricao);
    escrever('semana-curta', `Dom ${dataCurta(semanaCadastros.inicio)} a sáb ${dataCurta(semanaCadastros.fim)}`);
    escrever('retorno', percentual(resumo.taxaRetorno));
    escrever('entradas', numero.format(resumo.entradas));
    const retorno = rotulosRetorno(resumo.retornos, resumo.contas);
    escrever("retornos-base", retorno.completo);
    escrever("retornos-curto", retorno.curto);
    raiz.querySelector('[data-engagement-value="retornos-base"]').parentElement.title = retorno.criterio;
    escrever('conversao', percentual(resumo.conversao));
    raiz.querySelector('[data-engagement-print-summary]').textContent = 'Relatório de engajamento. Acessos: ' + amostra.periodo + '. Cadastros: ' + semanaCadastros.descricao + '. Fuso: ' + amostra.fuso + '. Tempo estimado de atividade.';
    raiz.querySelector('[data-engagement-no-data]').hidden = possuiDados;
    raiz.querySelectorAll('[data-engagement-chart-content]').forEach(bloco => { bloco.hidden = !possuiDados; });
    atualizarFrequencia();
    desenharFunil(raiz, amostra.funil);
    desenharCalor(raiz, amostra);
    desenharPaginas(raiz, amostra.paginas);
  };
  const atualizar = async ({ sincronizar = false } = {}) => {
    if (consultando) return;
    consultando = true;
    const botao = raiz.querySelector('[data-engagement-refresh]');
    const aviso = raiz.querySelector('[data-engagement-sync-status]');
    botao.disabled = true; botao.setAttribute('aria-busy', 'true');
    // Mantém o aviso anterior durante a consulta para não mudar a altura da seção.
    if (!amostra) { aviso.hidden = false; aviso.textContent = 'Consultando os dados de engajamento…'; }
    try {
      amostra = await consultarEngajamento();
      apresentar();
      const avisos = [];
      if (!amostra.coletaHabilitada) avisos.push('Coleta desativada. Os dados de navegação não estão sendo atualizados.');
      if (amostra.limpezaAtrasada) avisos.push('Há registros expirados aguardando limpeza; verifique o processamento.');
      if (amostra.falhasColeta > 0) avisos.push('Houve falhas de coleta nesta instância; os totais podem estar incompletos.');
      aviso.textContent = avisos.join(' ');
      aviso.hidden = avisos.length === 0;
      if (sincronizar) animarEntradaPainel(raiz);
    } catch (erro) {
      aviso.hidden = false;
      if ([401, 403].includes(erro.status)) {
        amostra = null;
        raiz.querySelectorAll('[data-engagement-value]').forEach(campo => { campo.textContent = '—'; });
        raiz.querySelectorAll('[data-engagement-chart-content]').forEach(bloco => { bloco.hidden = true; });
        raiz.querySelector('[data-engagement-print]').disabled = true;
        raiz.querySelector('[data-engagement-no-data]').hidden = true;
        raiz.querySelector('[data-engagement-print-summary]').textContent = '';
        aviso.textContent = 'Acesso administrativo indisponível. Verifique sua conta antes de consultar novamente.';
        return;
      }
      const ultimaConsulta = amostra?.consultadoEm ? new Date(amostra.consultadoEm).toLocaleString('pt-BR', { timeZone: amostra.fuso }) : null;
      aviso.textContent = 'Não foi possível sincronizar. ' + (amostra
        ? 'Os valores anteriores continuam na tela' + (ultimaConsulta ? ', consultados em ' + ultimaConsulta : '') + '.'
        : 'Tente novamente em instantes.');
    } finally { consultando = false; botao.disabled = false; botao.setAttribute('aria-busy', 'false'); }
  };
  modos.forEach(botao => botao.addEventListener('click', () => {
    if (!['dia', 'hora'].includes(botao.dataset.engagementFrequency)) return;
    frequencia = botao.dataset.engagementFrequency;
    atualizarFrequencia();
  }));
  for (const [botao, direcao] of [[anterior, -1], [proximo, 1]]) botao.addEventListener('click', () => {
    if (botao.disabled || !janela) return;
    janela = moverIntervalo(janela, direcao);
    atualizarFrequencia();
    if (botao.disabled) periodo.focus({ preventScroll: true });
  });
  raiz.querySelector('[data-engagement-refresh]').addEventListener('click', () => atualizar({ sincronizar: true }));
  raiz.querySelector('[data-engagement-print]').addEventListener('click', () => imprimirSecao(raiz,
    { classePagina: 'engagement-print', classeSecao: 'engagement--printing' }));
  atualizar();
}
