/** Presença aproximada: só aba visível, com foco e interação recente; nenhum conteúdo digitado é lido. */
import { requisicaoComCsrf } from '../../compartilhado/api/csrf.js';

export function iniciarAtividade({ documento = document, janela = window, enviar = requisicaoComCsrf,
  agora = () => performance.now(), agendar = setInterval, cancelar = clearInterval } = {}) {
  const pagina = documento.querySelector('meta[name="engajamento-pagina"]')?.content;
  const conta = documento.querySelector('meta[name="engajamento-conta"]')?.content;
  if (!pagina || !conta) return () => {};
  let interacao = agora(), enviando = false, encerrado = false, falhas = 0, tentarEm = 0;
  const sinalizar = evento => { if (evento.isTrusted) interacao = agora(); };
  const eventos = ['pointerdown', 'keydown', 'scroll', 'touchstart'];
  eventos.forEach(nome => documento.addEventListener(nome, sinalizar, { passive: true }));
  const tick = async () => {
    const instante = agora();
    if (encerrado || enviando || documento.visibilityState !== 'visible' || !documento.hasFocus()
      || instante - interacao > 60000 || instante < tentarEm) return;
    enviando = true;
    try {
      const resposta = await enviar('/api/engajamento/atividade', { method: 'POST', credentials: 'same-origin',
        headers: { 'Content-Type': 'application/json', 'X-Engajamento-Conta': conta }, body: JSON.stringify({ pagina }) });
      if ([401, 403, 409].includes(resposta.status)) { parar(); return; }
      if (!resposta.ok) throw new Error('Sinal não registrado');
      falhas = 0;
    } catch {
      falhas = Math.min(4, falhas + 1);
      tentarEm = agora() + Math.min(300000, 30000 * 2 ** falhas);
    } finally { enviando = false; }
  };
  const intervalo = agendar(tick, 30000);
  function parar() {
    encerrado = true; cancelar(intervalo);
    eventos.forEach(nome => documento.removeEventListener(nome, sinalizar));
    janela.removeEventListener('pagehide', parar);
  }
  janela.addEventListener('pagehide', parar, { once: true });
  return parar;
}
if (typeof document !== 'undefined') iniciarAtividade();
