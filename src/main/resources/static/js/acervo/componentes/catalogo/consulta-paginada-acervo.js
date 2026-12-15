import { listarObrasDoAcervo } from "../../api/api-acervo-publico.js";
import { listarReservasNoAcervo } from "../../../reserva/api/api-minhas-reservas.js";
import { vincularReservasDoAcervo, marcarReservasDesconhecidas } from "../../regras/regras-reserva-acervo.js";

/** Uma resposta anterior nunca substitui a consulta mais recente. Não repete comandos. */
export function criarConsultaPaginadaAcervo({
  converter, aoCarregar, aoResultado, aoFalhar, autenticado = false,
  consultar = listarObrasDoAcervo, reservas = listarReservasNoAcervo,
}) {
  let sequencia = 0;
  let controle;
  let ultimaPagina;
  let ultimasObras = [];

  async function carregar(filtros) {
    const atual = ++sequencia;
    controle?.abort();
    controle = new AbortController();
    const signal = globalThis.AbortSignal?.any
      ? AbortSignal.any([controle.signal, AbortSignal.timeout(20000)]) : controle.signal;
    let entregue = false;
    aoCarregar?.();
    try {
      const pagina = await consultar({ ...filtros, signal });
      if (atual !== sequencia) return;
      const obras = pagina.itens.map(converter);
      let erroReservas;
      try {
        const pessoais = autenticado && obras.length
          ? await reservas(obras.map(obra => obra.id), { signal }) : [];
        if (atual !== sequencia) return;
        vincularReservasDoAcervo(obras, pessoais);
      } catch (erro) {
        if (atual !== sequencia) return;
        marcarReservasDesconhecidas(obras);
        erroReservas = erro;
      }
      ultimaPagina = pagina;
      ultimasObras = obras;
      entregue = true;
      aoResultado({ ...pagina, itens: obras });
      if (erroReservas) throw new Error("Não foi possível verificar suas reservas. Atualize o acervo para conferir suas ações.");
      return pagina;
    } catch (erro) {
      if (atual !== sequencia) return;
      marcarReservasDesconhecidas(ultimasObras);
      if (!entregue && ultimaPagina) aoResultado({ ...ultimaPagina, itens: ultimasObras, desatualizado: true });
      aoFalhar?.(erro);
      throw erro;
    }
  }

  function invalidar() {
    sequencia++;
    controle?.abort();
    marcarReservasDesconhecidas(ultimasObras);
    if (ultimaPagina) aoResultado({ ...ultimaPagina, itens: ultimasObras, desatualizado: true });
  }

  return { carregar, invalidar };
}
