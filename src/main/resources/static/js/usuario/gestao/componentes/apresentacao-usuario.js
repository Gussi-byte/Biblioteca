function obterIniciais(nome) {
  return String(nome ?? "U")
    .trim()
    .split(/\s+/)
    .slice(0, 2)
    .map((parte) => parte[0]?.toUpperCase())
    .join("") || "U";
}

function preencherAvatar(elemento, usuario) {
  elemento.replaceChildren();
  if (!usuario.fotoPerfilUrl) {
    elemento.textContent = obterIniciais(usuario.nomeUsuario);
    return;
  }
  const imagem = document.createElement("img");
  imagem.src = usuario.fotoPerfilUrl;
  imagem.alt = "";
  imagem.addEventListener("error", () => {
    elemento.replaceChildren(document.createTextNode(obterIniciais(usuario.nomeUsuario)));
  }, { once: true });
  elemento.append(imagem);
}

function criarAvatar(usuario) {
  const avatar = document.createElement("span");
  avatar.className = "user-avatar";
  preencherAvatar(avatar, usuario);
  return avatar;
}

function classeIconePerfil(perfil) {
  if (perfil === "ADMINISTRADOR") return "fa-solid fa-crown";
  if (perfil === "BIBLIOTECARIO") return "fa-solid fa-book-open-reader";
  return "fa-solid fa-glasses";
}

function atualizarIconePerfil(icone, perfil) {
  icone.className = classeIconePerfil(perfil);
}

function formatarData(valor) {
  if (!valor) return "Data não informada";
  const data = new Date(valor);
  return Number.isNaN(data.getTime())
    ? "Data não informada"
    : new Intl.DateTimeFormat("pt-BR").format(data);
}

export {
  atualizarIconePerfil,
  criarAvatar,
  formatarData,
  obterIniciais,
  preencherAvatar,
};
