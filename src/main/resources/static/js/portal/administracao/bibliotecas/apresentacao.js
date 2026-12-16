/** Dados institucionais são texto literal; ações futuras não simulam comandos. */
import { formatarDataHora } from '../../../compartilhado/utilitarios/datas.js';

export function desenharBibliotecas(lista, itens) {
  const doc = lista.ownerDocument;
  const fragmento = doc.createDocumentFragment();
  const texto = (tag, conteudo = '', classe) => {
    const elemento = doc.createElement(tag);
    elemento.textContent = conteudo;
    if (classe) elemento.className = classe;
    return elemento;
  };
  const icone = classe => {
    const elemento = texto('i', '', classe);
    elemento.setAttribute('aria-hidden', 'true');
    return elemento;
  };
  const decorarIdentidade = () => {
    const svg = doc.createElementNS('http://www.w3.org/2000/svg', 'svg');
    svg.setAttribute('class', 'admin-libraries__identity-art');
    svg.setAttribute('width', '0');
    svg.setAttribute('height', '0');
    svg.setAttribute('viewBox', '0 0 300 100');
    svg.setAttribute('preserveAspectRatio', 'none');
    svg.setAttribute('fill', 'none');
    svg.setAttribute('stroke', 'currentColor');
    svg.setAttribute('stroke-width', '1');
    svg.setAttribute('stroke-linecap', 'round');
    svg.setAttribute('aria-hidden', 'true');
    svg.setAttribute('focusable', 'false');
    const linhas = doc.createElementNS('http://www.w3.org/2000/svg', 'path');
    linhas.setAttribute('vector-effect', 'non-scaling-stroke');
    linhas.setAttribute('d', 'M24 4H12Q4 4 4 12V28M276 4H288Q296 4 296 12V28M4 72V88Q4 96 12 96H24M296 72V88Q296 96 288 96H276');
    svg.append(linhas);
    return svg;
  };
  for (const item of itens) {
    const card = texto('article', '', 'admin-libraries__card');
    const topo = texto('div', '', 'admin-libraries__card-top');
    const selecao = texto('input', '', 'admin-libraries__selection');
    selecao.type = 'checkbox';
    selecao.disabled = true;
    selecao.title = 'Seleção de bibliotecas: em breve';
    selecao.setAttribute('aria-label', 'Selecionar ' + item.nome + ': em breve');
    const tags = texto('div', '', 'admin-libraries__tags');
    tags.setAttribute('aria-label', 'Visibilidade e situação');
    tags.append(
      texto('span', item.visibilidade === 'PUBLICA' ? 'Pública' : 'Privada',
        item.visibilidade === 'PUBLICA' ? 'admin-libraries__tag--public' : 'admin-libraries__tag--private'),
      texto('span', item.ativa ? 'Ativa' : 'Inativa',
        item.ativa ? 'admin-libraries__tag--active' : 'admin-libraries__tag--inactive'));
    const favorito = texto('button', '', 'admin-libraries__favorite');
    favorito.type = 'button';
    favorito.disabled = true;
    favorito.title = 'Favoritos: em breve';
    favorito.setAttribute('aria-label', 'Favoritar ' + item.nome + ': em breve');
    favorito.append(icone('fa-regular fa-star'));
    topo.append(selecao, tags, favorito);

    const identidade = texto('div', '', 'admin-libraries__card-heading');
    const copia = texto('div', '', 'admin-libraries__identity');
    const local = texto('p', '', 'admin-libraries__location');
    local.append(icone('fa-solid fa-location-dot'),
      texto('span', [item.cidade, item.pais].filter(Boolean).join(' · ') || 'Localização não informada'));
    copia.append(texto('h4', item.nome), local,
      texto('span', ({MUNICIPAL:'Municipal', UNIVERSITARIA:'Universitária', ESCOLAR:'Escolar', COMUNITARIA:'Comunitária', PESSOAL:'Pessoal', OUTRA:'Outra'})[item.classificacao] || 'Sem classificação', 'admin-libraries__type'));
    identidade.append(decorarIdentidade(), copia);

    const responsavel = texto('p', '', 'admin-libraries__owner');
    responsavel.append(icone('fa-regular fa-user'), texto('span', item.responsavel || 'Responsável não informado'));
    const indicadores = texto('div', '', 'admin-libraries__statistics');
    indicadores.setAttribute('aria-label', 'Contagens de obras e usuários ainda não integradas');
    indicadores.title = 'Contagens de obras e usuários: em breve';
    const obras = texto('span');
    obras.append(icone('fa-solid fa-book-open'), texto('strong', '—'), texto('span', 'obras'));
    const usuarios = texto('span');
    usuarios.append(icone('fa-solid fa-users'), texto('strong', '—'), texto('span', 'usuários'));
    indicadores.append(obras, usuarios);
    const data = texto('p', '', 'admin-libraries__updated');
    data.append(icone('fa-regular fa-calendar-days'),
      texto('span', 'Atualizada em ' + formatarDataHora(item.atualizadoEm, 'data não informada')));

    const rodape = texto('div', '', 'admin-libraries__card-footer');
    const menu = texto('details', '', 'admin-libraries__menu');
    const abrir = texto('summary', '', 'admin-libraries__menu-trigger');
    abrir.id = 'library-actions-' + item.id;
    abrir.setAttribute('aria-label', 'Ações de ' + item.nome);
    abrir.append(icone('fa-solid fa-ellipsis'), texto('span', 'Ações'), icone('fa-solid fa-chevron-down'));
    const opcoes = texto('div', '', 'admin-libraries__menu-panel');
    opcoes.setAttribute('role', 'group');
    opcoes.setAttribute('aria-labelledby', abrir.id);
    const acao = (rotulo, simbolo, pendente = true, destrutiva = false) => {
      const botao = texto('button', '', 'admin-libraries__menu-item' + (destrutiva ? ' admin-libraries__menu-item--danger' : ''));
      botao.type = 'button';
      botao.disabled = pendente;
      botao.append(icone(simbolo), texto('span', rotulo));
      if (pendente) botao.append(texto('small', 'Em breve', 'admin-libraries__menu-soon'));
      return botao;
    };
    const detalhes = acao('Ver detalhes', 'fa-regular fa-eye', false);
    detalhes.setAttribute('data-library-details', String(item.id));
    detalhes.setAttribute('aria-label', 'Ver detalhes de ' + item.nome);
    opcoes.append(detalhes, acao('Editar', 'fa-solid fa-pen'),
      acao('Enviar mensagem', 'fa-regular fa-comment-dots'),
      acao('Gerenciar usuários', 'fa-solid fa-users-gear'), texto('hr'),
      acao(item.ativa ? 'Desativar' : 'Ativar', item.ativa ? 'fa-solid fa-pause' : 'fa-solid fa-play'),
      acao('Remover', 'fa-regular fa-trash-can', true, true));
    menu.append(abrir, opcoes);
    rodape.append(menu);
    card.append(topo, identidade, responsavel, indicadores, data, rodape);
    fragmento.append(card);
  }
  lista.replaceChildren(fragmento);
}
