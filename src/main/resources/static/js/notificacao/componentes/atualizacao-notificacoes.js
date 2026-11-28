// Um timer por painel, pausado fora da página e retomado inclusive pelo histórico do navegador.
export function iniciarAtualizacaoNotificacoes(atualizar, intervaloMs) {
  let timer = null;
  let paginaAfastada = false;

  function parar() {
    if (timer !== null) window.clearInterval(timer);
    timer = null;
  }

  function iniciar(consultar = false) {
    if (document.hidden || paginaAfastada) {
      parar();
      return;
    }
    if (timer !== null) return;
    timer = window.setInterval(atualizar, intervaloMs);
    if (consultar) atualizar();
  }

  document.addEventListener("visibilitychange", () => iniciar(true));
  window.addEventListener("pagehide", () => {
    paginaAfastada = true;
    parar();
  });
  window.addEventListener("pageshow", () => {
    paginaAfastada = false;
    iniciar(true);
  });

  iniciar();
}
