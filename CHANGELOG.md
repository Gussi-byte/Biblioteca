# Changelog

Este arquivo registra as mudanças relevantes de cada versão da aplicação.

## [0.3.0 Experimental] - 2026-10-29

### Adicionado

- Portal global para localizar bibliotecas públicas, consultar informações da
  instituição e seguir para seus fluxos de autenticação.
- Gestão administrativa de usuários com papéis, suspensão de circulação,
  mensagens e histórico auditável.
- Login persistente opcional e validação de telefones brasileiros.
- Visibilidade pública ou privada e metadados de apresentação por biblioteca.

### Alterado

- Estilos reorganizados em componentes e páginas, compilados com Lightning CSS.
- Login e cadastro refinados para telas móveis e identidade whitelabel.
- Segurança reforçada com proteção contra abuso de login, cookies mais
  restritos e validações automatizadas de arquitetura e recursos.
- Pipeline de deploy preparado para validar o Flyway até V15 e publicar imagem
  de container identificada pela versão e pelo SHA do commit.

### Corrigido

- Usuários suspensos preservam o acesso à conta, mas perdem as operações de
  circulação até a reativação.
- Fluxos de retorno da autenticação e responsividade de login e cadastro.
- Compatibilidade das migrations específicas entre PostgreSQL e H2.

## [0.2.0 Experimental] - 2026-10-23

### Adicionado

- Pesquisa e importação assistida de obras e edições da Open Library.
- Estrutura de catálogo com obras, edições, registros e exemplares físicos.
- Disponibilidade, localização e reserva para retirada na página da obra.

### Alterado

- Cadastro do acervo reorganizado em seções menores e expansíveis.
- Acervo público com identificação de edição, descrições expansíveis e
  paginação funcional.
- Capas e dados bibliográficos externos agora permanecem associados ao item
  importado.
- Estados de reserva e restrições de empréstimo possuem mensagens mais claras.

### Corrigido

- Cancelamento e expiração de reservas vinculados à biblioteca e ao exemplar
  corretos.
- Persistência de capas importadas e apresentação de edições semelhantes.

## [0.1.0 Experimental] - 2026-10-17

### Adicionado

- Escolha, recorte e remoção da foto de perfil.
- Painel de novidades exibido uma vez por versão no navegador.

### Alterado

- O acesso de visitantes agora começa pela tela de cadastro.
- Organização dos módulos JavaScript e dos testes arquiteturais.
- Melhorias gerais de desempenho, estabilidade e experiência de uso.

## [0.0.1]

- Primeira versão de desenvolvimento registrada.
