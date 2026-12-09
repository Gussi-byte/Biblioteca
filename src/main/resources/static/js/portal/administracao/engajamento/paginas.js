/** Catálogo das páginas completas atuais; modais, partes e aliases não viram novas páginas. */
export const PAGINAS = [
  { id: 'portal-inicio', nome: 'Início do portal', grupo: 'Portal', rota: '/portal', template: 'portal/inicio.html' },
  { id: 'portal-galeria', nome: 'Galeria de bibliotecas', grupo: 'Portal', rota: '/portal/bibliotecas', template: 'portal/bibliotecas/galeria.html' },
  { id: 'portal-criar-biblioteca', nome: 'Criar biblioteca', grupo: 'Portal', rota: '/portal/bibliotecas/criar', template: 'portal/bibliotecas/criar.html' },
  { id: 'portal-suporte', nome: 'Suporte', grupo: 'Portal', rota: '/portal/suporte', template: 'portal/suporte/pagina.html' },
  { id: 'portal-login', nome: 'Login', grupo: 'Portal', rota: '/login', template: 'portal/autenticacao/login.html' },
  { id: 'portal-cadastro', nome: 'Cadastro', grupo: 'Portal', rota: '/cadastro', template: 'portal/autenticacao/cadastro.html' },
  { id: 'portal-administracao', nome: 'Administração do portal', grupo: 'Portal', rota: '/portal/administracao', template: 'portal/administracao/inicio.html' },
  { id: 'portal-relatorios', nome: 'Relatórios do portal', grupo: 'Portal', rota: '/portal/administracao/relatorios', template: 'portal/administracao/relatorios.html' },
  { id: 'portal-logs', nome: 'Logs do sistema', grupo: 'Portal', rota: '/portal/administracao/logs', template: 'portal/administracao/logs.html' },
  { id: 'biblioteca-inicio', nome: 'Início da biblioteca', grupo: 'Biblioteca', rota: '/inicio', template: 'biblioteca/inicio.html' },
  { id: 'biblioteca-acervo', nome: 'Acervo da biblioteca', grupo: 'Biblioteca', rota: '/acervo', template: 'biblioteca/acervo/catalogo.html' },
  { id: 'biblioteca-estante', nome: 'Estante de obras', grupo: 'Biblioteca', rota: '/estante/{id}', template: 'biblioteca/acervo/estante.html' },
  { id: 'biblioteca-perfil', nome: 'Perfil do usuário', grupo: 'Biblioteca', rota: '/perfil', template: 'biblioteca/usuario/perfil/pagina.html' },
  { id: 'biblioteca-emprestimos', nome: 'Empréstimos e devoluções', grupo: 'Biblioteca', rota: '/emprestimos', template: 'biblioteca/circulacao/emprestimos.html' },
  { id: 'biblioteca-usuarios', nome: 'Gestão de usuários', grupo: 'Biblioteca', rota: '/usuarios', template: 'biblioteca/usuario/gestao.html' },
  { id: 'biblioteca-repositorio', nome: 'Gestão do acervo', grupo: 'Biblioteca', rota: '/repositorio', template: 'biblioteca/acervo/administracao/repositorio.html' },
];

/** Mantém páginas sem acessos no ranking e ordena sem alterar a amostra. */
export function listarPaginas(contagens = []) {
  const totais = new Map(contagens);
  return PAGINAS.map(pagina => ({ ...pagina, quantidade: totais.get(pagina.id) ?? 0 }))
    .sort((a, b) => b.quantidade - a.quantidade || a.nome.localeCompare(b.nome, 'pt-BR'));
}
