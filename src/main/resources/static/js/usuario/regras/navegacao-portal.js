const PADRAO_SLUG = /^[a-z0-9]+(?:-[a-z0-9]+)*$/;

/** Preserva somente a biblioteca validada ao avançar do cadastro para o login. */
export function destinoLoginDepoisDoCadastro(pesquisaAtual = "") {
  const atuais = new URLSearchParams(pesquisaAtual);
  const destino = new URLSearchParams({ cadastro: "sucesso" });
  const biblioteca = atuais.get("biblioteca")?.trim();

  if (biblioteca && PADRAO_SLUG.test(biblioteca)) {
    destino.set("biblioteca", biblioteca);
  }

  return `/login?${destino.toString()}`;
}
