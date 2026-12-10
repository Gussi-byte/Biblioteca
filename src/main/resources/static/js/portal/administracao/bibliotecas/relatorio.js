/** Relatório da página consultada, sem buscar ou expor instituições de outras páginas. */
import { imprimirSecao } from '../../componentes/impressao-secao.js';

export function resumoRelatorio(dados, filtros, instante = new Date()) {
  const visibilidade = { PUBLICA: 'Públicas', PRIVADA: 'Privadas' }[filtros.get('visibilidade')] || 'Todas';
  const situacao = { true: 'Ativas', false: 'Inativas' }[filtros.get('ativa')] || 'Todas';
  const consulta = instante.toLocaleString('pt-BR');
  const pagina = dados.pagina < dados.paginas
    ? 'Página ' + (dados.pagina + 1) + ' de ' + dados.paginas
    : 'Página fora do resultado atual';
  return 'Consulta: ' + consulta + '. Visibilidade: ' + visibilidade + '. Situação: ' + situacao
    + '. ' + pagina + ': ' + dados.itens.length
    + ' bibliotecas exibidas de ' + dados.total + ' encontradas. Ordenação: nome, de A a Z.';
}

export function imprimirBibliotecas(raiz, ambiente = window) {
  imprimirSecao(raiz, { classePagina: 'admin-libraries-print', classeSecao: 'admin-libraries--printing' }, ambiente);
}
