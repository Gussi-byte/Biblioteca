/** Uma página por consulta. Resposta antiga ou abortada nunca substitui o painel atual. */
function criarNavegacaoReservas({ consultar, situacao, painel }) {
  let pagina = 0;
  let carregado = false;
  let sequencia = 0;
  let controle;

  async function carregar(destino = pagina, { focar = false } = {}) {
    controle?.abort();
    controle = new AbortController();
    const atual = ++sequencia;
    pagina = destino;
    painel.mostrarCarregando();
    try {
      const dados = await consultar({ pagina: destino, tamanho: 20, situacao, signal: controle.signal });
      if (atual !== sequencia) return;
      pagina = dados.pagina;
      carregado = true;
      painel.renderizar(dados, { focar });
    } catch (erro) {
      if (atual === sequencia && erro?.name !== "AbortError") {
        carregado = false;
        painel.mostrarErro({ focar });
      }
    }
  }
  function invalidar() {
    sequencia++;
    controle?.abort();
    carregado = false;
  }
  return { carregar, invalidar, abrir: () => carregado ? Promise.resolve() : carregar() };
}
export { criarNavegacaoReservas };
