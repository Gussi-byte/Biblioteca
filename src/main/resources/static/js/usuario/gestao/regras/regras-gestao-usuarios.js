function rotuloPerfil(perfil) {
  return {
    LEITOR: "Leitor",
    BIBLIOTECARIO: "Bibliotecário",
    ADMINISTRADOR: "Administrador",
  }[perfil] ?? perfil;
}

export { rotuloPerfil };
