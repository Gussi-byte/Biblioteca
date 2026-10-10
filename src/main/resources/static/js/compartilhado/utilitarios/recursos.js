function obterUrlCapa(nomeArquivo, alternativa = "/img/vazio.gif") {
  const nome = String(nomeArquivo ?? "").trim();

  if (!nome) return alternativa;
  if (nome.startsWith("/")) return nome;

  return `/uploads/${encodeURIComponent(nome)}`;
}

export { obterUrlCapa };
