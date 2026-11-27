import { consultarTemaPortal, salvarTemaPortal } from '../../usuario/api/tema-portal.js';
import { notificar } from '../../compartilhado/componentes/toast.js';

const CHAVE = 'portal-tema';
const instancias = new WeakMap();
const preferenciaValida = valor => valor === 'dark' || valor === 'light' ? valor : null;

/** Conta autenticada no servidor; visitante mantém preferência somente no navegador. */
export function iniciarTemaPortal(raiz, ambiente, api = {
  consultar: consultarTemaPortal, salvar: salvarTemaPortal,
  avisar: () => notificar('warning', 'Tema aplicado nesta página, mas não foi salvo na conta. Atualize a página e tente novamente.'),
}) {
  const pagina = raiz?.documentElement;
  if (!pagina?.hasAttribute('data-portal') || instancias.has(raiz)) return;
  let preferencia = null;
  let sistema;
  const contexto = raiz.querySelector?.('[data-portal-theme-bootstrap]')?.dataset;
  const conta = contexto?.portalThemeOwner || null;
  const chave = conta ? `${CHAVE}:conta:${conta}` : CHAVE;
  if (conta) preferencia = preferenciaValida(contexto.portalThemePreference);
  else {
    try { preferencia = preferenciaValida(ambiente.localStorage.getItem(chave)); } catch { /* Funciona sem persistência. */ }
  }
  let fila = Promise.resolve();
  let gravacoes = 0;
  let revisao = 0;
  let consultando = false;
  try { sistema = ambiente.matchMedia('(prefers-color-scheme: dark)'); } catch { /* Navegador sem suporte. */ }
  const botoes = [...raiz.querySelectorAll('[data-portal-theme-toggle]')];

  const aplicar = () => {
    const tema = preferencia ?? (sistema?.matches ? 'dark' : 'light');
    pagina.dataset.portalTheme = tema;
    for (const botao of botoes) {
      botao.setAttribute('aria-pressed', String(tema === 'dark'));
      botao.setAttribute('data-portal-theme-hint', tema === 'dark' ? 'Ativar modo claro' : 'Ativar modo escuro');
      botao.hidden = false;
      botao.inert = false;
    }
  };

  const armazenar = tema => {
    try { ambiente.localStorage.setItem(chave, tema); } catch { /* A conta continua salva no servidor. */ }
  };

  const sincronizarConta = async () => {
    if (!conta || consultando || gravacoes || raiz.visibilityState === 'hidden') return;
    consultando = true;
    const versao = revisao;
    try {
      const dados = await api.consultar();
      if (String(dados.contaId) !== conta || revisao !== versao || gravacoes) return;
      preferencia = preferenciaValida(dados.tema);
      aplicar();
      if (preferencia) armazenar(preferencia);
    } catch { /* Falha de atualização em segundo plano não muda a navegação. */ }
    finally { consultando = false; }
  };

  const sincronizarPreferencia = () => {
    if (conta) return sincronizarConta();
    if (raiz.visibilityState === 'hidden') return;
    // O histórico pode restaurar um documento antigo sem executar o bootstrap novamente.
    try {
      preferencia = preferenciaValida(ambiente.localStorage.getItem(chave));
      aplicar();
    } catch { /* Mantém a escolha desta página se o armazenamento estiver bloqueado. */ }
  };

  for (const botao of botoes) {
    botao.addEventListener('click', () => {
      preferencia = pagina.dataset.portalTheme === 'dark' ? 'light' : 'dark';
      revisao += 1;
      aplicar();
      if (!conta) { armazenar(preferencia); return; }
      const temaEscolhido = preferencia;
      gravacoes += 1;
      // Mantém a ordem dos cliques sem bloquear a resposta visual do botão.
      fila = fila.then(async () => {
        const dados = await api.salvar(temaEscolhido, conta);
        if (String(dados.contaId) !== conta || dados.tema !== temaEscolhido) throw new Error('Conta alterada.');
        armazenar(temaEscolhido);
      }).catch(() => api.avisar?.()).finally(() => { gravacoes -= 1; });
    });
  }
  const mudancaSistema = () => { if (!preferencia) aplicar(); };
  if (sistema?.addEventListener) sistema.addEventListener('change', mudancaSistema);
  else sistema?.addListener?.(mudancaSistema);
  ambiente.addEventListener?.('storage', evento => {
    if (evento.key !== chave && evento.key !== null) return;
    if (conta && !preferenciaValida(evento.newValue)) { void sincronizarConta(); return; }
    if (gravacoes) return;
    revisao += 1;
    preferencia = preferenciaValida(evento.newValue);
    aplicar();
  });
  ambiente.addEventListener?.('focus', sincronizarPreferencia);
  ambiente.addEventListener?.('pageshow', evento => { if (evento.persisted) void sincronizarPreferencia(); });
  raiz.addEventListener?.('visibilitychange', sincronizarPreferencia);
  instancias.set(raiz, true);
  aplicar();
}

if (typeof document !== 'undefined' && typeof window !== 'undefined') {
  const iniciar = () => iniciarTemaPortal(document, window);
  if (document.readyState === 'loading') document.addEventListener('DOMContentLoaded', iniciar, { once: true });
  else iniciar();
}
