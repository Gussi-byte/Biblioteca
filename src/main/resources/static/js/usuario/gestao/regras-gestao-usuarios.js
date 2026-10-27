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

function rotuloPerfil(perfil) {
  return {
    LEITOR: "Leitor",
    BIBLIOTECARIO: "Bibliotecário",
    ADMINISTRADOR: "Administrador",
  }[perfil] ?? perfil;
}

export { calcularMetricas, filtrarUsuarios, normalizarTexto, rotuloPerfil };
