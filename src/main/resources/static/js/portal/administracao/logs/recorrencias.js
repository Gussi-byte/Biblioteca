import { formatarNumero, formatarTempo } from './formatacao.js';

/** Grupos calculados pelo servidor; textos permanecem dados, nunca HTML. */
export function renderizarRecorrencias(raiz, grupos, abrirDetalhes) {
  const criar = (tag, texto, classe) => {
    const no = raiz.ownerDocument.createElement(tag);
    if (texto != null) no.textContent = texto;
    if (classe) no.className = classe;
    return no;
  };
  const hora = instante => new Date(instante).toLocaleString('pt-BR');
  raiz.replaceChildren();
  grupos.forEach(grupo => {
    const ultimo = grupo.ultimaOcorrencia;
    const card = criar('article', null, 'ops-logs__failure');
    const cabecalho = criar('header', null, 'ops-logs__failure-heading');
    const nivel = grupo.nivel === 'ERROR' || grupo.nivel === 'WARN' ? grupo.nivel : null;
    cabecalho.append(criar('span', nivel || 'Resumo', `ops-logs__level${nivel ? ` ops-logs__level--${nivel.toLowerCase()}` : ''}`),
      criar('code', grupo.codigo), criar('span', `${formatarNumero(grupo.quantidade)} ${grupo.quantidade === 1 ? 'ocorrência' : 'ocorrências'}`, 'ops-logs__failure-count'));
    card.append(cabecalho);
    // Permite atualizar o frontend antes de reiniciar o servidor local antigo.
    if (!ultimo) {
      card.append(criar('p', 'Reinicie a aplicação para consultar os detalhes deste grupo.', 'ops-logs__failure-description'));
      raiz.append(card);
      return;
    }
    card.append(criar('p', ultimo.descricao, 'ops-logs__failure-description'));
    const dados = criar('div', null, 'ops-logs__failure-data');
    const trace = typeof ultimo.traceId === 'string' && /^[a-fA-F0-9]{32}$/.test(ultimo.traceId) ? ultimo.traceId : 'Null';
    for (const [titulo, valor, classe] of [
      ['Componente / classe', grupo.origem, 'ops-logs__failure-component'],
      ['Requisição', `${ultimo.metodo} ${ultimo.rota}`, 'ops-logs__failure-route'],
      ['Traceid', trace, 'ops-logs__failure-trace-field'],
      ['Última ocorrência', hora(ultimo.instante)],
      ['Primeira ocorrência', hora(grupo.primeiraOcorrencia)],
      ['Resposta HTTP', String(ultimo.status)],
      ['Tempo da última resposta', formatarTempo(ultimo.duracaoMs)],
    ]) {
      const campo = criar('dl', null, classe);
      campo.append(criar('dt', titulo), criar('dd', valor, titulo === 'Traceid' ? 'ops-logs__failure-trace' : null));
      dados.append(campo);
    }
    const rodape = criar('footer', null, 'ops-logs__failure-footer');
    const identificador = criar('span', `ID da última ocorrência: ${ultimo.id}`);
    const botao = criar('button', 'Ver ocorrência');
    botao.type = 'button';
    botao.addEventListener('click', () => abrirDetalhes(ultimo));
    rodape.append(identificador, botao);
    card.append(dados, rodape);
    raiz.append(card);
  });
  if (!grupos.length) {
    const vazio = criar('div', null, 'ops-logs__codes-empty');
    const icone = criar('i', null, 'fa-solid fa-clipboard-check');
    icone.setAttribute('aria-hidden', 'true');
    const texto = criar('div');
    texto.append(criar('strong', 'Nenhum erro ou aviso registrado'),
      criar('p', 'Não há ocorrências WARN ou ERROR nos registros deste período.'));
    vazio.append(icone, texto);
    raiz.append(vazio);
  }
}
