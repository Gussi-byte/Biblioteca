async function compartilharOuCopiar(dados, recursos = {}) {
  if (!dados?.url) {
    throw new Error("O endereço para compartilhamento não foi informado.");
  }

  if (typeof recursos.compartilhar === "function") {
    await recursos.compartilhar(dados);
    return "compartilhado";
  }

  if (typeof recursos.copiar === "function") {
    await recursos.copiar(dados.url);
    return "copiado";
  }

  throw new Error("O navegador não oferece compartilhamento ou cópia do link.");
}

export { compartilharOuCopiar };
