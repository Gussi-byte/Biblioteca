# Changelog

Este arquivo registra as mudanças relevantes de cada versão da aplicação.

## [0.5.4 Experimental] - Em preparação

### Segurança da imagem
- Atualização dos pacotes OpenSSL e BusyBox para corrigir os alertas encontrados na análise da imagem candidata.

### Novidades

- Quem administra o portal pode acompanhar acessos, tempo de uso, retornos e
  o caminho percorrido até uma solicitação de reserva no painel de engajamento.
- A proposta dos Termos de Uso pode ser consultada pelo cadastro e pelo FAQ.
  A marcação é demonstrativa e ainda não registra aceite contratual.

### Melhorias

- Indicadores, gráficos e mapa de acessos adaptados para celular e computador.
- Sincronização e impressão dos painéis, com componentes compartilhados com Logs.
- Favicon do portal atualizado e correção dos avisos de nulabilidade no engajamento.
- Coleta com proteção de acesso, limite dos sinais enviados e pausa após falhas.
- Limpeza dos detalhes de uso após 30 dias e dos totais após 90 dias, em lotes.

A candidata acrescenta as migrations V17/V18. Versão do pacote: 0.5.4;
tag/release e publicação somente após aprovação e deploy concluído.

## [0.5.2 Experimental] - 2026-11-22

### Corrigido

- Java do servidor atualizado para a versão corrigida 27.0.1.1+4.
- A publicação passa a conferir a versão do Java antes de trocar a aplicação
  e novamente após a inicialização.
- Contas, acervos, reservas e empréstimos continuam com os mesmos fluxos.

Sem mudança na estrutura do banco de dados. O checkpoint registra o estado
efetivo dos testes e da publicação.

## [0.5.1 Experimental] - 2026-11-20

- Modo claro e escuro no portal, com preferência salva por conta.
- Melhorias de navegação e exibição no celular, incluindo os logs administrativos.
- Proteções para sessões simultâneas e ações feitas em abas diferentes.
- Spring Boot atualizado para 4.1.3.

## [0.5.0 Experimental] - 2026-11-13

### Adicionado

- Um painel só para quem administra o portal, com acesso separado da gestão
  de cada biblioteca.
- Números e gráficos para acompanhar o movimento nas bibliotecas.
- Um histórico para investigar problemas, com busca, filtros e detalhes que
  podem ser copiados para pedir ajuda.
- Mais verificações antes de colocar uma atualização no ar, sem usar dados
  reais nos testes.

### Alterado

- Botões, menu e informações mais organizados, inclusive no celular.
- Mensagens de erro mais claras, com um código para ajudar na investigação.
- Mais cuidados com o acesso às contas, os dados e a recuperação do sistema
  quando uma atualização não funciona como esperado.

### Corrigido

- Leitura do histórico após reiniciar o sistema e exibição de textos longos.
- Bibliotecas usadas pelo servidor atualizadas para corrigir problemas de segurança.
- Avisos no código dos cálculos e testes do painel, mantendo as verificações
  de segurança e os mesmos resultados.
- Organização dos endereços das páginas, sem mudar os links usados pelas pessoas.

A estrutura do banco continua a mesma. As abas Usuários, Bibliotecas e Feedback
do painel ainda estão sendo preparadas. A configuração do monitoramento externo
não faz parte desta entrega.

## [0.3.1 Experimental] - 2026-11-02

### Corrigido

- Navegação interna da biblioteca preserva a página institucional em vez de
  retornar indevidamente ao portal global.
- Vínculos suspensos não podem solicitar renovação e recebem mensagens de
  autorização mais claras nas operações de circulação.
- Exclusão administrativa de contas usa pré-verificação e confirmação próprias,
  evitando confusão com registros que precisam preservar histórico.
- Ações da gestão de usuários deixam de depender de diálogos nativos do
  navegador nos fluxos ajustados.

### Alterado

- Componentes HTML, JavaScript e CSS extensos foram separados por feature e
  responsabilidade, preservando os contratos e o resultado visual validado.
- Documentação técnica foi consolidada e registra a evolução futura para uma
  identidade central no Portal de Bibliotecas.
- Bundles Lightning CSS e testes arquiteturais foram atualizados para refletir
  a estrutura modular do frontend.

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
