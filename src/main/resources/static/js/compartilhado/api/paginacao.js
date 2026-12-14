function validarPagina(dados, maximo = 36, mensagem = "O servidor retornou uma página de acervo inválida.") {
  if (!dados || !Array.isArray(dados.itens)
      || !Number.isSafeInteger(dados.pagina) || dados.pagina < 0
      || !Number.isSafeInteger(dados.tamanho) || dados.tamanho < 1 || dados.tamanho > maximo
      || !Number.isSafeInteger(dados.totalItens) || dados.totalItens < dados.itens.length
      || !Number.isSafeInteger(dados.totalPaginas) || dados.totalPaginas < 1
      || dados.pagina >= dados.totalPaginas || dados.itens.length > dados.tamanho) {
    throw new Error(mensagem);
  }
  return dados;
}

export { validarPagina };
