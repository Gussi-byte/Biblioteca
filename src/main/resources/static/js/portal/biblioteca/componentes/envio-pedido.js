import { consultarSituacao, enviarPedido, cancelarPedido } from '../api/solicitacoes.js';
import { notificar } from '../../../compartilhado/componentes/toast.js';

/** Coordena a confirmação e a releitura; uma resposta perdida nunca dispara outro POST. */
export function iniciarEnvioPedido(raiz, { horarios, obterImagem }) {
  const buscar = seletor => raiz.querySelector(seletor);
  const form = buscar('[data-create-form]');
  const modal = buscar('[data-create-submit-dialog]');
  const sucesso = buscar('[data-create-success-dialog]');
  const revisar = buscar('[data-create-review]');
  const enviar = buscar('[data-create-send]');
  const texto = buscar('[data-create-submission-status]');
  const aviso = buscar('[data-create-availability]');
  const verificar = buscar('[data-create-check]');
  const estado = buscar('[data-create-state]');
  const cancelar = buscar('[data-create-cancel]');
  const confirmacao = buscar('[data-create-cancel-dialog]');
  const erroCancelamento = buscar('[data-create-cancel-status]');
  let chave = crypto.randomUUID(), ultimaChaveConfirmada, situacao, ocupado = false, preparando = false, consulta = 0;
  let consultando = false, suspenso = false, temporizador;
  const autenticado = raiz.dataset.authenticated === 'true';

  function botoes() {
    revisar.disabled = ocupado || preparando || consultando || (autenticado && !situacao?.podeSolicitar);
    enviar.disabled = ocupado || preparando || consultando || !situacao?.podeSolicitar;
    buscar('[data-create-submit-back]').disabled = ocupado;
    verificar.disabled = cancelar.disabled = ocupado || consultando;
    confirmacao.querySelectorAll('button').forEach(botao => { botao.disabled = ocupado; });
    buscar('[data-create-cancel-confirm]').textContent = ocupado ? 'Cancelando…' : 'Confirmar cancelamento';
    modal.setAttribute('aria-busy', String(ocupado));
    buscar('[data-create-send-label]').textContent = ocupado ? 'Enviando…' : 'Confirmar envio';
  }
  function exibir(dados) {
    situacao = dados;
    const pedido = dados.pedido;
    if (pedido) ultimaChaveConfirmada = pedido.chaveEnvio;
    // Só libera outra chave após confirmação: falha de rede não autoriza duplicar um envio.
    if (!pedido && dados.podeSolicitar && chave === ultimaChaveConfirmada) chave = crypto.randomUUID();
    aviso.hidden = !pedido && dados.podeSolicitar;
    cancelar.hidden = !pedido;
    estado.hidden = !pedido && !consultando;
    verificar.hidden = true;
    texto.textContent = pedido
      ? 'Você tem um pedido em análise. Aguarde ou cancele para enviar outro.'
      : dados.podeSolicitar ? '' : 'O recebimento de pedidos está temporariamente indisponível.';
    if (!pedido && confirmacao.open) confirmacao.close();
    botoes();
  }
  function agendar() {
    clearTimeout(temporizador);
    if (autenticado && !suspenso && (situacao?.pedido || !situacao)) temporizador = setTimeout(sincronizar, 30000);
  }
  function sincronizar() {
    if (document.hidden || modal.open || sucesso.open || confirmacao.open) { agendar(); return; }
    void atualizar({ discreto: true });
  }
  async function atualizar({ discreto = false } = {}) {
    if (!autenticado || ocupado || consultando || suspenso) return;
    clearTimeout(temporizador);
    const versao = ++consulta;
    consultando = true;
    verificar.hidden = true;
    estado.hidden = false;
    aviso.setAttribute('aria-busy', 'true');
    if (!discreto && !situacao?.pedido) { aviso.hidden = false; texto.textContent = ''; }
    botoes();
    try { const dados = await consultarSituacao(); if (versao === consulta) exibir(dados); }
    catch (erro) {
      if (versao === consulta) {
        situacao = null; aviso.hidden = false; cancelar.hidden = true;
        verificar.hidden = false; texto.textContent = erro.message;
      }
    } finally {
      if (versao === consulta) {
        consultando = false; estado.hidden = !situacao?.pedido;
        aviso.setAttribute('aria-busy', 'false'); botoes(); agendar();
      }
    }
  }
  function bloquear(valor) {
    ocupado = valor;
    [...form.querySelectorAll('input, textarea, select, button')].forEach(campo => {
      if (valor) campo.dataset.disabledBeforeSend = String(campo.disabled);
      campo.disabled = valor || campo.dataset.disabledBeforeSend === 'true';
      if (!valor) delete campo.dataset.disabledBeforeSend;
    });
    botoes();
  }
  function podeRevisar() {
    if (!autenticado) { notificar('warning', 'Entre na sua conta antes de enviar o pedido.'); return false; }
    if (!situacao?.podeSolicitar || ocupado || preparando || consultando) return false;
    return true;
  }
  function restaurarFoco() {
    if (!modal.open && !sucesso.open && !confirmacao.open) {
      (aviso.hidden ? revisar : !cancelar.hidden ? cancelar : !verificar.hidden ? verificar : texto).focus();
    }
  }
  async function conteudoImagem() {
    const blob = obterImagem();
    if (!blob) return null;
    const bytes = new Uint8Array(await blob.arrayBuffer());
    let binario = '';
    for (let i = 0; i < bytes.length; i += 8192) binario += String.fromCharCode(...bytes.subarray(i, i + 8192));
    return btoa(binario);
  }
  enviar.addEventListener('click', async () => {
    if (!podeRevisar()) return;
    const valores = new FormData(form);
    const dados = Object.fromEntries(['nome', 'visibilidade', 'descricao', 'pais', 'cidade', 'regiao', 'endereco']
      .map(campo => [campo, valores.get(campo) || '']));
    const chaveAtual = chave;
    bloquear(true);
    try {
      dados.chaveEnvio = chaveAtual;
      dados.horarios = horarios();
      dados.imagemBase64 = await conteudoImagem();
      await enviarPedido(dados);
      ultimaChaveConfirmada = chaveAtual;
      modal.close();
      sucesso.showModal();
    } catch (erro) {
      notificar('warning', erro.resultadoIncerto
        ? 'O envio não foi confirmado. Verifique a situação antes de tentar novamente.' : erro.message);
      texto.textContent = erro.message;
    } finally { bloquear(false); await atualizar(); restaurarFoco(); }
  });
  sucesso.addEventListener('close', restaurarFoco);
  sucesso.addEventListener('click', evento => {
    if (evento.target !== sucesso) return;
    const r = sucesso.getBoundingClientRect();
    if (evento.clientX < r.left || evento.clientX > r.right || evento.clientY < r.top || evento.clientY > r.bottom) sucesso.close();
  });
  modal.addEventListener('cancel', evento => { if (ocupado) evento.preventDefault(); });
  modal.addEventListener('submit', evento => { if (ocupado) evento.preventDefault(); });
  verificar.addEventListener('click', () => { void atualizar(); });
  cancelar.addEventListener('click', () => {
    if (!ocupado && !consultando && situacao?.pedido?.estado === 'PENDENTE') {
      erroCancelamento.textContent = ''; confirmacao.showModal();
    }
  });
  buscar('[data-create-cancel-confirm]').addEventListener('click', async () => {
    if (ocupado || consultando || situacao?.pedido?.estado !== 'PENDENTE') return;
    bloquear(true);
    try {
      await cancelarPedido(situacao.pedido.id);
      situacao = null; aviso.hidden = cancelar.hidden = estado.hidden = true; texto.textContent = '';
      confirmacao.close(); notificar('success', 'Pedido cancelado.');
    } catch (erro) { erroCancelamento.textContent = erro.message; }
    finally { bloquear(false); await atualizar({ discreto: true }); restaurarFoco(); }
  });
  confirmacao.addEventListener('cancel', evento => { if (ocupado) evento.preventDefault(); });
  confirmacao.addEventListener('submit', evento => { if (ocupado) evento.preventDefault(); });
  confirmacao.addEventListener('close', restaurarFoco);
  window.addEventListener('focus', sincronizar);
  document.addEventListener('visibilitychange', () => { if (!document.hidden) sincronizar(); });
  window.addEventListener('pagehide', () => { suspenso = true; consulta++; consultando = false; clearTimeout(temporizador); });
  window.addEventListener('pageshow', evento => { if (evento.persisted) { suspenso = false; void atualizar({ discreto: true }); } });
  form.addEventListener('input', () => { if (!ocupado) chave = crypto.randomUUID(); });
  form.addEventListener('reset', () => { if (!ocupado) chave = crypto.randomUUID(); });
  if (autenticado) void atualizar();
  else { aviso.hidden = false; texto.textContent = 'A prévia está disponível. Entre na sua conta para enviar um pedido.'; verificar.hidden = true; botoes(); }
  return { podeRevisar, definirImagemPreparando: valor => { preparando = valor; botoes(); } };
}
