import { imprimirSecao } from '../../componentes/impressao-secao.js';

export function resumoImpressao(dados, parametros) {
  const nomes = { de: 'Início', ate: 'Fim', nivel: 'Nível', metodo: 'Método HTTP', codigo: 'Código', evento: 'ID', origem: 'Origem', busca: 'Busca' };
  const filtros = [...parametros.entries()].filter(([nome, valor]) => nomes[nome] && valor)
    .map(([nome, valor]) => `${nomes[nome]}: ${nome === 'de' || nome === 'ate' ? new Date(valor).toLocaleString('pt-BR') : valor}`);
  return `Consulta: ${new Date(dados.consultadoEm).toLocaleString('pt-BR')}. ${filtros.join(' · ')}. Página ${dados.pagina + 1} de ${dados.paginas}: ${dados.itens.length} registros impressos de ${dados.total} encontrados. Indicadores da janela disponível nesta instância; não é o histórico completo.`;
}

export function alternarMetricas(grupos, botao) {
  const exibir = botao.getAttribute('aria-expanded') !== 'true';
  grupos.forEach(grupo => { grupo.hidden = !exibir; });
  botao.setAttribute('aria-expanded', String(exibir));
  botao.querySelector('span').textContent = exibir ? 'Ocultar métricas' : 'Exibir métricas';
}

export function imprimirLogs(raiz, ambiente = window) {
  imprimirSecao(raiz, { classePagina: 'ops-logs-print', classeSecao: 'ops-logs--printing' }, ambiente);
}
