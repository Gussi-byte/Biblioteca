function contarNaoLidas(notificacoes) {
  return notificacoes.filter((notificacao) => !notificacao.lida).length;
}

function destinoSeguro(link, alternativa = "/perfil") {
  // O parser de URL normaliza barras invertidas e ignora alguns controles.
  if (
    typeof link !== "string"
    || !link.startsWith("/")
    || link.startsWith("//")
    || /[\\\u0000-\u001F\u007F]/.test(link)
  ) {
    return alternativa;
  }

  return link;
}

function marcarTodasComoLidas(notificacoes) {
  return notificacoes.map((notificacao) => ({
    ...notificacao,
    lida: true,
  }));
}

export { contarNaoLidas, destinoSeguro, marcarTodasComoLidas };
