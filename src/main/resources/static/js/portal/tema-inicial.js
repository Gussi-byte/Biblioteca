/* Bootstrap síncrono e isolado: aplica a preferência antes do primeiro desenho. */
(() => {
  const pagina = document.documentElement;
  if (!pagina.hasAttribute('data-portal')) return;
  const contexto = document.currentScript?.dataset;
  const conta = contexto?.portalThemeOwner;
  if (conta) pagina.dataset.portalThemeOwner = conta;
  let preferencia;
  if (conta) preferencia = contexto.portalThemePreference;
  else {
    try { preferencia = localStorage.getItem('portal-tema'); } catch { /* Armazenamento pode estar bloqueado. */ }
  }
  let escuro = preferencia === 'dark';
  if (preferencia !== 'dark' && preferencia !== 'light') {
    try { escuro = matchMedia('(prefers-color-scheme: dark)').matches; } catch { /* Padrão claro. */ }
  }
  pagina.dataset.portalTheme = escuro ? 'dark' : 'light';
})();
