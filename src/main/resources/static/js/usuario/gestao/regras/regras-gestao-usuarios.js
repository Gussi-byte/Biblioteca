function rotuloPerfil(perfil) {
  return {
    LEITOR: "Leitor",
    BIBLIOTECARIO: "Bibliotecário",
    ADMINISTRADOR: "Administrador",
    GESTOR: "Gestor",
  }[perfil] ?? perfil;
}

export { rotuloPerfil };
