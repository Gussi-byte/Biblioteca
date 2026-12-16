/** Atualiza a página visível preservando as linhas que não mudaram. */
function criarListaUsuarios({ lista, criarLinha }) {
  const linhas = new Map();

  function atualizar(usuarios) {
    const presentes = new Set();
    usuarios.forEach((usuario, indice) => {
      const id = String(usuario.id);
      const dados = JSON.stringify(usuario);
      const anterior = linhas.get(id);
      presentes.add(id);

      let linha = anterior?.linha;
      if (!anterior || anterior.dados !== dados) {
        linha = criarLinha(usuario);
        if (anterior) anterior.linha.replaceWith(linha);
        linhas.set(id, { dados, linha });
      }

      const posicao = lista.children[indice];
      if (posicao !== linha) lista.insertBefore(linha, posicao ?? null);
    });

    for (const [id, { linha }] of linhas) {
      if (!presentes.has(id)) {
        linha.remove();
        linhas.delete(id);
      }
    }
  }

  function limpar() {
    lista.replaceChildren();
    linhas.clear();
  }

  return Object.freeze({ atualizar, limpar });
}

export { criarListaUsuarios };
