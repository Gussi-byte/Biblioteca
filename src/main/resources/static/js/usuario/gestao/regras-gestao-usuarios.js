function normalizarTexto(valor) {
  return String(valor ?? "")
    .normalize("NFD")
    .replace(/[\u0300-\u036f]/g, "")
    .toLocaleLowerCase("pt-BR")
    .trim();
}

function filtrarUsuarios(usuarios, filtros = {}) {
  const busca = normalizarTexto(filtros.busca);
  return usuarios.filter((usuario) => {
    const correspondeBusca = !busca || normalizarTexto([
      usuario.nomeUsuario,
      usuario.email,
      usuario.telefone,
    ].filter(Boolean).join(" ")).includes(busca);
    const correspondePerfil = !filtros.perfil
      || usuario.perfil === filtros.perfil;
    const correspondeStatus = !filtros.status
      || (filtros.status === "ativo" ? usuario.ativo : !usuario.ativo);
    return correspondeBusca && correspondePerfil && correspondeStatus;
  });
}

function calcularMetricas(usuarios) {
  return {
    total: usuarios.length,
    ativos: usuarios.filter((usuario) => usuario.ativo).length,
    equipe: usuarios.filter((usuario) =>
      ["BIBLIOTECARIO", "ADMINISTRADOR"].includes(usuario.perfil),
    ).length,
    suspensos: usuarios.filter((usuario) => !usuario.ativo).length,
  };
}

function paginarUsuarios(usuarios, paginaSolicitada = 1, porPagina = 10) {
  const tamanhoPagina = Number.isInteger(porPagina) && porPagina > 0
    ? porPagina
    : 10;
  const total = usuarios.length;
  const totalPaginas = Math.max(1, Math.ceil(total / tamanhoPagina));
  const paginaNumerica = Number.isFinite(Number(paginaSolicitada))
    ? Math.trunc(Number(paginaSolicitada))
    : 1;
  const pagina = Math.min(Math.max(1, paginaNumerica), totalPaginas);
  const inicio = (pagina - 1) * tamanhoPagina;
  const itens = usuarios.slice(inicio, inicio + tamanhoPagina);
  return {
    itens,
    pagina,
    total,
    totalPaginas,
    quantidadeVisivel: itens.length,
  };
}

function rotuloPerfil(perfil) {
  return {
    LEITOR: "Leitor",
    BIBLIOTECARIO: "Bibliotecário",
    ADMINISTRADOR: "Administrador",
  }[perfil] ?? perfil;
}

export {
  calcularMetricas,
  filtrarUsuarios,
  normalizarTexto,
  paginarUsuarios,
  rotuloPerfil,
};
