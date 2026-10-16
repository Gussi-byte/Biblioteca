# Documentação técnica

Esta pasta documenta a arquitetura e as responsabilidades do sistema em
Markdown, sem ferramentas ou dependências adicionais.

## Conteúdo

- [Arquitetura](arquitetura.md): visão macro da pilha técnica, camadas,
  pacotes, domínios, fluxos e dependências internas
- [Catálogo de classes](catalogo-de-classes.md): visão detalhada de cada classe,
  interface, record e enum, com responsabilidade e link para o código
- [Diagnóstico de qualidade](diagnostico-de-qualidade.md): riscos encontrados,
  convenções de linguagem e plano incremental de refatoração
- [Padrão de nomenclatura](padrao-de-nomenclatura.md): vocabulário em português,
  exceções técnicas e procedimento seguro de migração
- [Evolução multibiblioteca e do acervo](evolucao-multibiblioteca-acervo.md):
  decisões para contexto institucional, obras, edições, exemplares, circulação
  e integração com catálogos externos

Use a arquitetura para entender como o sistema está organizado. Use o catálogo
para localizar um tipo específico e consultar sua função.

## Fontes oficiais

As descrições não devem existir somente nestes documentos:

- O JavaDoc da própria classe define sua responsabilidade
- O arquivo `package-info.java` define a responsabilidade de cada domínio
- O `pom.xml` define versões e dependências da pilha técnica

Ao alterar tecnologias, pacotes ou integrações, revise a arquitetura e o
diagnóstico de qualidade. Ao criar, mover ou remover classes, revise o catálogo
e mantenha os links atualizados.

## Leitura

Os arquivos podem ser abertos diretamente pelo GitHub ou pela prévia Markdown
do VS Code. Não é necessário configurar Python, Jupyter, kernel ou ambiente
virtual.
