function contarNaoLidas(notificacoes) {
  return notificacoes.filter((notificacao) => !notificacao.lida).length;
}

function destinoSeguro(link, alternativa = "/perfil") {
  if (typeof link !== "string" || !link.startsWith("/") || link.startsWith("//")) {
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
