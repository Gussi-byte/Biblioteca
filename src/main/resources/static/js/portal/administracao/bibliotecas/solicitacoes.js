import { consultarPendentes, consultarPedido, decidirPedido } from '../../biblioteca/api/solicitacoes.js';
import { notificar } from '../../../compartilhado/componentes/toast.js';
import { formatarDataHora } from '../../../compartilhado/utilitarios/datas.js';
import { resumirAtividade } from './atividade-horarios.js';

const DIAS = ['Domingo', 'Segunda-feira', 'Terça-feira', 'Quarta-feira', 'Quinta-feira', 'Sexta-feira', 'Sábado'];
const ROTULOS = { PENDENTE:'Em análise', APROVADA:'Aprovado', RECUSADA:'Recusado', EXPIRADA:'Expirado', CANCELADA:'Cancelado' };

export function iniciarSolicitacoesBiblioteca(raiz, aoDecidir) {
  const buscar = seletor => raiz.querySelector(seletor);
  const dialogo = buscar('[data-library-requests-dialog]');
  const abrir = buscar('[data-libraries-requests]');
  const badge = buscar('[data-libraries-request-count]');
  const lista = buscar('[data-requests-list]');
  const detalhe = buscar('[data-request-detail]');
  const status = buscar('[data-requests-status]');
  const campos = buscar('[data-request-facts]');
  const imagem = buscar('[data-request-image]');
  const acoes = buscar('[data-request-decision]');
  const aprovacao = buscar('[data-request-approval-dialog]');
  const formularioAprovacao = buscar('[data-request-approval-form]');
  const statusAprovacao = buscar('[data-request-approval-status]');
  const classificacao = buscar('[data-request-classification]');
  const motivo = buscar('[data-request-reason]');
  const recusa = buscar('[data-request-rejection-dialog]');
  const formularioRecusa = buscar('[data-request-rejection-form]');
  const statusRecusa = buscar('[data-request-rejection-status]');
  const atualizar = buscar('[data-requests-refresh]');
  const paginacao = buscar('[data-requests-pagination]');
  const visaoLista = buscar('[data-requests-overview]');
  const titulo = buscar('#library-requests-title');
  const anterior = buscar('[data-requests-previous]');
  const proximo = buscar('[data-requests-next]');
  let pagina = 0, paginas = 1, pedido, ocupado = false, versao = 0;
  function texto(tag, conteudo, classe) {
    const e = raiz.ownerDocument.createElement(tag);
    e.textContent = conteudo;
    if (classe) e.className = classe;
    return e;
  }
  function mostrarPedido(dados) {
    pedido = dados;
    lista.hidden = true;
    detalhe.hidden = false;
    atualizar.hidden = paginacao.hidden = true;
    visaoLista.hidden = true;
    titulo.textContent = 'Revisar solicitação';
    campos.replaceChildren();
    const pares = [
      ['Protocolo', dados.id], ['Situação', ROTULOS[dados.estado]],
      ['Solicitante', dados.solicitante], ['E-mail da conta', dados.emailSolicitante],
      ['Nome da biblioteca', dados.nome], ['Acesso', dados.visibilidade === 'PUBLICA' ? 'Público' : 'Privado'],
      ['País', dados.pais], ['Cidade', dados.cidade],
      ['Estado ou região', dados.regiao], ['Endereço', dados.endereco],
      ['Recebido em', formatarDataHora(dados.criadoEm)], ['Validade', formatarDataHora(dados.expiraEm)],
    ];
    for (const [nome, valor] of pares) { const par = texto('div', ''); par.append(texto('dt', nome), texto('dd', valor || 'Não informado')); campos.append(par); }
    const apresentacao = texto('div', '', 'admin-libraries__request-wide');
    const descricao = texto('dd', '');
    const conteudo = dados.descricao || 'Não informado';
    const paragrafo = texto('p', conteudo, 'admin-libraries__request-description');
    descricao.append(paragrafo);
    if (conteudo.length > 280) {
      paragrafo.textContent = conteudo.slice(0, 280).trimEnd() + '…';
      const mais = texto('button', 'Mais…', 'admin-libraries__request-more');
      mais.type = 'button';
      mais.setAttribute('aria-expanded', 'false');
      paragrafo.id = 'request-description-text';
      mais.setAttribute('aria-controls', paragrafo.id);
      mais.addEventListener('click', () => {
        const expandido = mais.getAttribute('aria-expanded') !== 'true';
        mais.setAttribute('aria-expanded', String(expandido));
        mais.textContent = expandido ? 'Menos' : 'Mais…';
        paragrafo.textContent = expandido ? conteudo : conteudo.slice(0, 280).trimEnd() + '…';
      });
      descricao.append(mais);
    }
    apresentacao.append(texto('dt', 'Apresentação'), descricao);
    campos.insertBefore(apresentacao, campos.children[6]);
    const horarios = texto('div', '', 'admin-libraries__request-wide');
    const semana = texto('dl', '', 'admin-libraries__request-hours');
    for (const dia of [1, 2, 3, 4, 5, 6, 0]) {
      const horario = dados.horarios.find(h => h.dia === dia);
      const linha = texto('div', '', horario ? '' : 'admin-libraries__request-hours-missing');
      linha.append(texto('dt', DIAS[dia]), texto('dd', horario
        ? horario.inicio.slice(0, 5) + '–' + horario.fim.slice(0, 5) : 'Não informado'));
      semana.append(linha);
    }
    const atividade = resumirAtividade(dados.horarios);
    const resumo = texto('div', '', 'admin-libraries__request-activity');
    resumo.title = 'Turnos em hora local: madrugada 00h–06h; matutino 06h–12h; vespertino 12h–18h; noturno 18h–00h.';
    const perfil = texto('dd', '');
    perfil.append(texto('strong', atividade.turnos.join(' · ') || 'Não informado'),
      texto('small', atividade.dias ? atividade.duracao + ' em ' + atividade.dias
        + (atividade.dias === 1 ? ' dia informado' : ' dias informados') : 'Sem horários cadastrados.'));
    resumo.append(texto('dt', 'Perfil de atividade'), perfil);
    semana.append(resumo);
    const quadro = texto('dd', '');
    quadro.append(semana);
    horarios.append(texto('dt', 'Horários'), quadro);
    campos.append(horarios);
    imagem.hidden = !dados.temImagem;
    if (dados.temImagem) imagem.src = '/portal/administracao/bibliotecas/solicitacoes/' + dados.id + '/imagem';
    else imagem.removeAttribute('src');
    formularioAprovacao.reset();
    statusAprovacao.textContent = '';
    formularioRecusa.reset();
    statusRecusa.textContent = '';
    acoes.hidden = dados.estado !== 'PENDENTE';
    status.textContent = dados.estado === 'PENDENTE'
      ? 'Confira os dados antes de aprovar ou recusar.'
      : 'Pedido encerrado: ' + ROTULOS[dados.estado] + '.';
    anterior.disabled = proximo.disabled = true;
  }
  async function atualizarContagem() {
    try { const dados = await consultarPendentes(0); badge.textContent = String(dados.pendentes); }
    catch { badge.textContent = '—'; }
  }
  async function carregar(destino = 0) {
    if (ocupado) return;
    const atual = ++versao;
    pedido = null;
    visaoLista.hidden = atualizar.hidden = false;
    paginacao.hidden = true;
    titulo.textContent = 'Solicitações pendentes';
    detalhe.hidden = true; lista.hidden = false; lista.replaceChildren();
    status.textContent = 'Consultando solicitações…';
    anterior.disabled = proximo.disabled = true;
    try {
      const dados = await consultarPendentes(destino);
      if (atual !== versao || !dialogo.open) return;
      pagina = dados.pagina; paginas = dados.paginas; badge.textContent = String(dados.pendentes);
      for (const item of dados.itens) {
        const b = texto('button', '', 'admin-libraries__request-item');
        b.type = 'button';
        b.append(texto('strong', item.nome), texto('span', item.solicitante || 'Solicitante'),
          texto('small', (item.visibilidade === 'PUBLICA' ? 'Pública' : 'Privada') + ' · ' + formatarDataHora(item.criadoEm)));
        b.addEventListener('click', () => abrirPedido(item.id)); lista.append(b);
      }
      status.textContent = dados.itens.length ? 'Selecione um pedido para analisar.' : 'Nenhuma solicitação pendente nesta página.';
      buscar('[data-requests-page]').textContent = 'Página ' + (pagina + 1) + ' de ' + paginas;
      anterior.disabled = pagina <= 0; proximo.disabled = pagina + 1 >= paginas;
      paginacao.hidden = paginas <= 1;
    } catch (erro) { if (atual === versao) status.textContent = erro.message; }
  }
  async function abrirPedido(id) {
    if (ocupado) return;
    const atual = ++versao;
    status.textContent = 'Consultando os dados do pedido…';
    try { const dados = await consultarPedido(id); if (atual === versao && dialogo.open) mostrarPedido(dados); }
    catch (erro) { if (atual === versao) status.textContent = erro.message; }
  }
  async function decidir(aprovar) {
    if (ocupado || pedido?.estado !== 'PENDENTE' || !(aprovar ? aprovacao.open : recusa.open)) return;
    if (!(aprovar ? formularioAprovacao : formularioRecusa).reportValidity()) return;
    if (!aprovar && !motivo.value.trim()) {
      motivo.setCustomValidity('Escreva uma justificativa para a recusa.');
      motivo.reportValidity();
      return;
    }
    const categoriaRecusa = aprovar ? null : formularioRecusa.querySelector('input[name="categoriaRecusa"]:checked').value;
    const justificativa = aprovar ? null : motivo.value.trim();
    const id = pedido.id;
    ocupado = true;
    bloquear(true);
    status.textContent = 'Registrando a decisão…';
    (aprovar ? statusAprovacao : statusRecusa).textContent = aprovar ? 'Registrando a aprovação…' : 'Registrando a recusa…';
    try {
      const dados = await decidirPedido(id, { aprovar, classificacao: aprovar ? classificacao.value : null, motivo: justificativa, categoriaRecusa });
      if (!dialogo.open) return;
      if (aprovacao.open) aprovacao.close();
      if (recusa.open) recusa.close();
      mostrarPedido(dados);
      notificar(dados.estado === 'APROVADA' ? 'success' : 'info', 'Pedido ' + ROTULOS[dados.estado].toLowerCase() + '.');
      void atualizarContagem();
      aoDecidir();
    } catch (erro) {
      const mensagem = erro.resultadoIncerto
        ? 'A decisão não foi confirmada. Reabra o pedido para consultar a situação antes de tentar novamente.'
        : erro.message;
      status.textContent = mensagem;
      (aprovar ? statusAprovacao : statusRecusa).textContent = mensagem;
      if (erro.resultadoIncerto) {
        acoes.hidden = true;
        if (aprovacao.open) aprovacao.close();
        if (recusa.open) recusa.close();
      }
    } finally {
      ocupado = false;
      bloquear(false);
      anterior.disabled = Boolean(pedido) || pagina <= 0;
      proximo.disabled = Boolean(pedido) || pagina + 1 >= paginas;
    }
  }
  function bloquear(valor) {
    for (const modal of [dialogo, aprovacao, recusa]) modal.querySelectorAll('button, select, textarea, input').forEach(e => { e.disabled = valor; });
  }
  abrir.addEventListener('click', () => { dialogo.showModal(); void carregar(0); });
  atualizar.addEventListener('click', () => carregar(pagina));
  anterior.addEventListener('click', () => carregar(pagina - 1));
  proximo.addEventListener('click', () => carregar(pagina + 1));
  const aprovar = buscar('[data-request-approve]');
  aprovar.addEventListener('click', () => {
    if (ocupado || pedido?.estado !== 'PENDENTE') return;
    statusAprovacao.textContent = '';
    aprovacao.showModal();
  });
  formularioAprovacao.addEventListener('submit', e => { e.preventDefault(); void decidir(true); });
  buscar('[data-request-approval-cancel]').addEventListener('click', () => { if (!ocupado) aprovacao.close(); });
  const recusar = buscar('[data-request-reject]');
  recusar.addEventListener('click', () => {
    if (ocupado || pedido?.estado !== 'PENDENTE') return;
    statusRecusa.textContent = '';
    recusa.showModal();
  });
  motivo.addEventListener('input', () => motivo.setCustomValidity(''));
  formularioRecusa.addEventListener('submit', e => { e.preventDefault(); void decidir(false); });
  buscar('[data-request-rejection-cancel]').addEventListener('click', () => { if (!ocupado) recusa.close(); });
  for (const [modal, acionador] of [[aprovacao, aprovar], [recusa, recusar]]) {
    modal.addEventListener('submit', e => { if (ocupado) e.preventDefault(); });
    modal.addEventListener('cancel', e => { if (ocupado) e.preventDefault(); });
    modal.addEventListener('close', () => {
      if (!modal.open && dialogo.open) (acoes.hidden ? buscar('[aria-label="Fechar solicitações"]') : acionador).focus();
    });
  }
  dialogo.addEventListener('submit', e => { if (ocupado) e.preventDefault(); });
  dialogo.addEventListener('cancel', e => { if (ocupado) e.preventDefault(); });
  function limparDetalhes() {
    versao++; pedido = null; campos.replaceChildren(); lista.replaceChildren();
    imagem.removeAttribute('src'); detalhe.hidden = true;
    formularioAprovacao.reset();
    formularioRecusa.reset(); motivo.setCustomValidity('');
    if (recusa.open) recusa.close();
    if (aprovacao.open) aprovacao.close();
  }
  dialogo.addEventListener('close', () => {
    // close é assíncrono: uma reabertura já iniciou sua própria consulta.
    if (dialogo.open) return;
    limparDetalhes(); abrir.focus();
  });
  window.addEventListener('pagehide', () => { limparDetalhes(); if (dialogo.open) dialogo.close(); });
  window.addEventListener('pageshow', evento => { if (evento.persisted) void atualizarContagem(); });
  return { atualizarContagem, fechar: () => { if (!ocupado && dialogo.open) dialogo.close(); } };
}
