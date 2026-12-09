export const DIAS = ['Domingo', 'Segunda-feira', 'Terça-feira', 'Quarta-feira', 'Quinta-feira', 'Sexta-feira', 'Sábado'];
export const LIMITE_IMAGEM = 5 * 1024 * 1024;
const TIPOS = ['image/jpeg', 'image/png', 'image/webp'];
/** Validação local da prévia; o futuro upload deverá validar novamente no servidor. */
export function validarArquivo(arquivo, assinatura) {
  if (!arquivo || !TIPOS.includes(arquivo.type)) return 'Escolha uma imagem JPEG, PNG ou WebP.';
  if (arquivo.size <= 0 || arquivo.size > LIMITE_IMAGEM) return 'A imagem deve ter até 5 MB e não pode estar vazia.';
  if (!assinatura) return '';
  const b = assinatura;
  const jpeg = b[0] === 255 && b[1] === 216 && b[2] === 255;
  const png = [137,80,78,71,13,10,26,10].every((v, i) => b[i] === v);
  const webp = [82,73,70,70].every((v, i) => b[i] === v) && [87,69,66,80].every((v, i) => b[i + 8] === v);
  return (arquivo.type === 'image/jpeg' && jpeg) || (arquivo.type === 'image/png' && png)
    || (arquivo.type === 'image/webp' && webp) ? '' : 'O conteúdo do arquivo não corresponde ao formato da imagem.';
}
export function resumirHorarios(horarios) {
  if (!horarios.length) return 'Horário não informado';
  if (horarios.some(h => !h.inicio || !h.fim || h.fim <= h.inicio)) return 'Confira os horários';
  const iguais = horarios.every(h => h.inicio === horarios[0].inicio && h.fim === horarios[0].fim);
  const semana = horarios.map(h => h.dia).join(',') === '1,2,3,4,5';
  if (iguais && (semana || horarios.length === 7 || horarios.length === 1)) {
    const dias = semana ? 'Seg–Sex' : horarios.length === 7 ? 'Todos os dias' : DIAS[horarios[0].dia];
    return dias + ' · ' + horarios[0].inicio + '–' + horarios[0].fim;
  }
  return horarios.length + (horarios.length === 1 ? ' dia de funcionamento' : ' dias de funcionamento');
}
export function montarPrevia(dados) {
  const texto = v => String(v ?? '').trim();
  return {
    nome: texto(dados.nome) || 'Nome da sua biblioteca',
    descricao: texto(dados.descricao) || 'Uma breve apresentação do seu espaço aparecerá aqui.',
    localizacao: [texto(dados.cidade), texto(dados.regiao)].filter(Boolean).join(' · ') || 'Cidade e região',
    endereco: texto(dados.endereco) || 'Não informado',
    pais: texto(dados.pais) || 'Não informado',
    privada: dados.visibilidade === 'PRIVADA',
    horarios: resumirHorarios(dados.horarios || []),
  };
}
