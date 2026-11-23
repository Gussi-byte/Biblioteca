import { listarUsuarios } from "./api-gestao-usuarios.js";

/** Somente a consulta mais recente pode atualizar a lista e seu estado de carga. */
function criarConsultaUsuarios({ consultar = listarUsuarios, aoIniciar, aoSucesso, aoErro, aoFinalizar }) {
  let controlador;
  let sequencia = 0;

  async function executar(filtros) {
    const atual = ++sequencia;
    controlador?.abort();
    const requisicao = new AbortController();
    controlador = requisicao;
    aoIniciar();
    try {
      const pagina = await consultar(filtros, { signal: requisicao.signal });
      if (atual === sequencia) aoSucesso(pagina);
    } catch (erro) {
      if (atual === sequencia && !requisicao.signal.aborted) aoErro(erro);
    } finally {
      if (atual === sequencia) {
        controlador = undefined;
        aoFinalizar();
      }
    }
  }

  function cancelar() {
    sequencia++;
    controlador?.abort();
    controlador = undefined;
    aoFinalizar();
  }

  return { executar, cancelar };
}

export { criarConsultaUsuarios };
