import { lerRespostaHttp } from '../../../compartilhado/api/http.js';
import { formatarNumero, formatarTempo, inicioDoDia, parametrosConsulta, renovarFimConsulta, rotuloPeriodo } from './formatacao.js';
import { alternarMetricas, imprimirLogs, resumoImpressao } from './acoes.js';
import { iniciarGrafico } from './grafico.js';
import { iniciarDetalhesLogs } from './detalhes.js';
import { renderizarRecorrencias } from './recorrencias.js';
import { resumirArmazenamento } from './armazenamento.js';
import { animarEntradaPainel } from '../../componentes/animacao-abas.js';

const NIVEIS = ['DEBUG', 'INFO', 'WARN', 'ERROR'];
const CLASSIFICACAO = {
  DEBUG: ['Leituras concluídas', 'GET e HEAD sem erro · HTTP 200, 204 ou 3xx'],
  INFO: ['Ações concluídas', 'Outros métodos sem erro · HTTP 200, 201, 204 ou 3xx'],
  WARN: ['Avisos e recusas', 'HTTP 400, 401, 403, 404, 429 e outros 4xx; falha de login, inclusive com redirecionamento'],
  ERROR: ['Falhas do servidor', 'HTTP 500, 503 e outros 5xx · erro interno ou serviço indisponível'],
};
const hora = valor => new Date(valor).toLocaleString('pt-BR');
function elemento(tag, texto, classe) {
  const no = document.createElement(tag);
  if (texto != null) no.textContent = texto;
  if (classe) no.className = classe;
  return no;
}

export function iniciarLogs(raiz) {
  if (!raiz || raiz.dataset.opsIniciado) return;
  raiz.dataset.opsIniciado = 'true';
  const buscar = seletor => raiz.querySelector(seletor);
  const formulario = buscar('[data-ops-filters]');
  const painelAba = raiz.closest('[data-admin-panel]');
  const estado = buscar('[data-ops-state]');
  const dialogo = buscar('[data-ops-dialog]');
  const modalDetalhes = iniciarDetalhesLogs(dialogo);
  const grafico = iniciarGrafico(raiz);
  let pagina = 0;
  let paginas = 1;
  let iniciou = false;
  let requisicao;
  let consultaAgendada;
  let acompanharAgora = true;
  let fimPreciso;
  const visivel = () => !document.hidden && (!painelAba || !painelAba.hidden);
  const datasIniciais = () => {
    acompanharAgora = true;
    fimPreciso = renovarFimConsulta(formulario, acompanharAgora);
    formulario.elements.de.value = inicioDoDia();
  };
  datasIniciais();

  async function renderizar(dados, parametros, reiniciarGrafico) {
    paginas = dados.paginas;
    pagina = dados.pagina;
    const semAmostras = dados.requisicoes === 0;
    const metricas = { requisicoes: formatarNumero(dados.requisicoes), erros: formatarNumero(dados.erros),
      sucesso: semAmostras ? '—' : `${formatarNumero(dados.sucessoHttp)}%`,
      p95: semAmostras ? '—' : formatarTempo(dados.p95Ms) };
    Object.entries(metricas).forEach(([nome, valor]) => { buscar(`[data-ops-metric="${nome}"]`).textContent = valor; });
    buscar('[data-ops-rate]').textContent = semAmostras ? 'Sem medições no período' : `${formatarNumero(dados.taxaErros)}% das requisições · HTTP 5xx`;
    buscar('[data-ops-samples]').textContent = `${formatarNumero(dados.requisicoes)} ${dados.requisicoes === 1 ? 'medição neste período' : 'medições neste período'}`;
    const periodo = rotuloPeriodo(parametros.get('de'), parametros.get('ate'));
    raiz.querySelectorAll('[data-ops-period]').forEach(tag => { tag.textContent = periodo; });
    const armazenamento = dados.armazenamento;
    const avisoArmazenamento = resumirArmazenamento(armazenamento);
    estado.hidden = !avisoArmazenamento;
    estado.textContent = avisoArmazenamento;
    estado.classList.toggle('ops-logs__notice--warning', Boolean(avisoArmazenamento));
    buscar('[data-ops-alert]').hidden = !dados.alerta;
    buscar('[data-ops-alert]').textContent = `Atenção: ${dados.errosUltimosCincoMinutos} falhas 5xx nos últimos cinco minutos. Verifique os códigos recorrentes e os detalhes.`;
    const niveis = buscar('[data-ops-levels]');
    niveis.replaceChildren();
    NIVEIS.forEach(nivel => {
      const linha = elemento('div', null, 'ops-logs__level-row');
      const descricao = elemento('div', null, 'ops-logs__level-description');
      descricao.append(elemento('strong', CLASSIFICACAO[nivel][0]), elemento('span', CLASSIFICACAO[nivel][1]));
      const quantidade = Number(dados.niveis[nivel]) || 0;
      const participacao = dados.requisicoes ? quantidade * 100 / dados.requisicoes : 0;
      const barra = elemento('span', null, `ops-logs__level-bar ops-logs__level-bar--${nivel.toLowerCase()}`);
      barra.style.setProperty('--ops-share', `${Math.max(0, Math.min(100, participacao))}%`);
      barra.setAttribute('aria-hidden', 'true');
      const total = elemento('div', null, 'ops-logs__level-total');
      total.append(elemento('strong', formatarNumero(quantidade)), elemento('span', `${formatarNumero(participacao)}%`));
      linha.append(elemento('span', nivel, `ops-logs__level ops-logs__level--${nivel.toLowerCase()}`),
        descricao, total, barra);
      niveis.append(linha);
    });
    renderizarRecorrencias(buscar('[data-ops-recurring]'), dados.recorrencias, item => modalDetalhes.abrir(item));
    const lista = buscar('[data-ops-list]');
    lista.replaceChildren();
    dados.itens.forEach(item => {
      const linha = elemento('button', null, 'ops-logs__event');
      linha.type = 'button';
      const nivel = NIVEIS.includes(item.nivel) ? item.nivel : 'INFO';
      linha.setAttribute('aria-haspopup', 'dialog');
      linha.setAttribute('aria-label', `Abrir log ${nivel}: ${item.metodo} ${item.rota}. ${hora(item.instante)}. HTTP ${item.status}.`);
      const info = elemento('span', null, 'ops-logs__event-info');
      info.append(elemento('strong', `${item.metodo} ${item.rota}`), elemento('span', `${item.codigo} · ${item.origem}`));
      const resumo = elemento('span', null, 'ops-logs__event-meta');
      resumo.append(elemento('time', hora(item.instante)), elemento('span', `HTTP ${item.status} · ${formatarTempo(item.duracaoMs)}`));
      linha.append(elemento('span', nivel, `ops-logs__level ops-logs__level--${nivel.toLowerCase()}`), info, resumo, elemento('span', 'Ver log →'));
      linha.addEventListener('click', () => modalDetalhes.abrir(item));
      lista.append(linha);
    });
    if (!dados.itens.length) lista.append(elemento('p', 'Nenhuma ocorrência encontrada. Tente outro período ou ajuste os filtros.', 'ops-logs__empty'));
    buscar('[data-ops-count]').textContent = `${dados.total} registros encontrados`;
    buscar('[data-ops-page]').textContent = `${pagina + 1} de ${paginas}`;
    buscar('[data-ops-prev]').disabled = pagina === 0;
    buscar('[data-ops-next]').disabled = pagina + 1 >= paginas;
    buscar('[data-ops-print-summary]').textContent = resumoImpressao(dados, parametros);
    await grafico.atualizar(dados, parametros, { reiniciar: reiniciarGrafico });
  }

  async function atualizar({ sincronizar = false } = {}) {
    clearTimeout(consultaAgendada);
    requisicao?.abort();
    grafico.cancelar();
    const atual = new AbortController();
    requisicao = atual;
    buscar('[data-ops-refresh]').disabled = true;
    buscar('[data-ops-print]').disabled = true;
    buscar('[data-ops-refresh]').setAttribute('aria-busy', 'true');
    try {
      if (sincronizar && acompanharAgora) fimPreciso = renovarFimConsulta(formulario, acompanharAgora);
      const parametros = parametrosConsulta(new FormData(formulario), pagina);
      if (acompanharAgora && fimPreciso) parametros.set('ate', fimPreciso);
      const resposta = await fetch(`${raiz.dataset.endpoint}?${parametros}`, { signal: atual.signal,
        credentials: 'same-origin', cache: 'no-store', headers: { Accept: 'application/json' } });
      const dados = await lerRespostaHttp(resposta, { mensagemPadrao: 'Não foi possível consultar os logs.', redirecionarParaLogin: true });
      if (requisicao === atual) {
        await renderizar(dados, parametros, sincronizar);
        if (requisicao === atual) {
          iniciou = true;
          buscar('[data-ops-print]').disabled = false;
          if (sincronizar && visivel()) animarEntradaPainel(painelAba ?? raiz);
        }
      }
    } catch (erro) {
      if (erro.name !== 'AbortError' && requisicao === atual) {
        estado.textContent = erro.message;
        estado.hidden = false;
        estado.classList.add('ops-logs__notice--warning');
      }
    } finally {
      if (requisicao === atual) {
        buscar('[data-ops-refresh]').disabled = false;
        buscar('[data-ops-refresh]').setAttribute('aria-busy', 'false');
      }
    }
  }
  formulario.addEventListener('submit', evento => { evento.preventDefault(); pagina = 0; atualizar({ sincronizar: true }); });
  function agendarConsulta(atraso) {
    clearTimeout(consultaAgendada);
    requisicao?.abort();
    grafico.cancelar();
    pagina = 0;
    if (formulario.checkValidity()) consultaAgendada = setTimeout(atualizar, atraso);
  }
  formulario.addEventListener('input', evento => {
    if (evento.target.name === 'busca') agendarConsulta(300);
  });
  formulario.addEventListener('change', evento => {
    if (evento.target.name === 'ate') { acompanharAgora = false; fimPreciso = null; }
    if (evento.target.name !== 'busca') agendarConsulta(0);
  });
  buscar('[data-ops-toggle-metrics]').addEventListener('click', evento => {
    alternarMetricas([...raiz.querySelectorAll('[data-ops-dashboard]')], evento.currentTarget);
  });
  buscar('[data-ops-print]').addEventListener('click', () => imprimirLogs(raiz));
  buscar('[data-ops-prev]').addEventListener('click', () => { if (pagina > 0) { pagina--; atualizar(); } });
  buscar('[data-ops-next]').addEventListener('click', () => { if (pagina + 1 < paginas) { pagina++; atualizar(); } });
  buscar('[data-ops-reset]').addEventListener('click', () => { formulario.reset(); datasIniciais(); pagina = 0; atualizar(); });
  if (painelAba) new MutationObserver(() => { if (visivel() && !iniciou) atualizar(); }).observe(painelAba, { attributes: true, attributeFilter: ['hidden'] });
  window.addEventListener('pagehide', () => { clearTimeout(consultaAgendada); requisicao?.abort(); grafico.encerrar(); }, { once: true });
  if (visivel()) atualizar();
}
