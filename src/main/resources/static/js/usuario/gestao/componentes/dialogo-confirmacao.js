function criarDialogoConfirmacao({
  dialogo,
  formulario,
  fechar,
  cancelar,
  executar,
  titulo,
  mensagem,
}) {
  let resolverPendente = null;

  function encerrar(confirmada) {
    if (dialogo.open) dialogo.close();
    const resolver = resolverPendente;
    resolverPendente = null;
    resolver?.(confirmada);
  }

  function abrir({
    titulo: textoTitulo,
    mensagem: textoMensagem,
    rotulo = "Confirmar",
    perigo = false,
  }) {
    if (resolverPendente) encerrar(false);
    titulo.textContent = textoTitulo;
    mensagem.textContent = textoMensagem;
    executar.textContent = rotulo;
    executar.classList.toggle("message-button--danger", perigo);
    dialogo.dataset.variant = perigo ? "danger" : "default";
    dialogo.showModal();
    executar.focus();
    return new Promise((resolve) => {
      resolverPendente = resolve;
    });
  }

  fechar.addEventListener("click", () => encerrar(false));
  cancelar.addEventListener("click", () => encerrar(false));
  formulario.addEventListener("submit", (evento) => {
    evento.preventDefault();
    encerrar(true);
  });
  dialogo.addEventListener("cancel", (evento) => {
    evento.preventDefault();
    encerrar(false);
  });

  return Object.freeze({ abrir });
}

export { criarDialogoConfirmacao };
