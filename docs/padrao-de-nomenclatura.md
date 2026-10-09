# Padrão de nomenclatura

## Objetivo

O código mantido pela equipe deve usar português brasileiro em nomes de classes,
métodos, variáveis, pacotes, testes e comentários. A tradução deve melhorar a
leitura sem romper contratos consumidos fora do processo da aplicação.

## O que deve ficar em português

- conceitos do domínio, casos de uso e regras de negócio;
- nomes de classes, métodos, campos, parâmetros e variáveis criados no projeto;
- pacotes que representam camadas ou responsabilidades internas;
- nomes de testes e auxiliares de teste;
- mensagens, JavaDocs e comentários destinados à equipe.

Nomes devem ser descritivos, sem acentos e sem abreviações ocasionais. Siglas
consolidadas, como `DTO`, `HTTP`, `REST`, `JSON`, `OAuth` e `OIDC`, são mantidas.

## O que não deve ser traduzido

- assinaturas exigidas por Java ou frameworks, como `main`, `loadUser` e
  `addResourceHandlers`;
- classes e métodos pertencentes a bibliotecas externas;
- marcas, protocolos e tecnologias, como Google, Spring, OAuth e PostgreSQL;
- rotas HTTP, propriedades de configuração, campos JSON e nomes do banco durante
  uma simples refatoração interna.

Alterar um contrato externo exige uma migração própria, compatibilidade temporária
e testes específicos. Não deve ser consequência acidental de renomear código.

## Vocabulário arquitetural

| Inglês legado | Padrão em português | Exemplo |
| --- | --- | --- |
| `config` / `Config` | `configuracao` / `Configuracao` | `ConfiguracaoSeguranca` |
| `service` / `Service` | `servico` / `Servico` | `ServicoEmprestimo` |
| `repository` / `Repository` | `repositorio` / `Repositorio` | `RepositorioObra` |
| `controller` / `Controller` | `controlador` / `Controlador` | `ControladorRestObra` |
| `model` | `modelo` | `emprestimo.modelo` |
| `security` | `seguranca` | `usuario.seguranca` |
| `scheduling` / `Job` | `agendamento` / `Tarefa` | `TarefaExpiracaoReserva` |
| `mapper` / `Mapper` | `mapeador` / `Mapeador` | `MapeadorReserva` |
| `shared` | `compartilhado` | `compartilhado.excecao` |

`DTO`, `REST` e os nomes das anotações e interfaces de framework permanecem como
termos técnicos reconhecíveis.

## Procedimento de migração

1. Migrar um pacote ou fluxo coeso por vez.
2. Renomear também testes, imports, documentação e variáveis relacionadas.
3. Preservar rotas, JSON, propriedades e esquema do banco.
4. Procurar referências ao nome antigo antes da validação.
5. Executar `clean verify` e conferir o relatório de cobertura.

Substituições globais sem delimitação não são aceitas: palavras iguais podem
representar contratos externos, APIs de framework ou conceitos diferentes.

## Sequência da migração

1. **Concluído:** inicialização, configurações e tarefas agendadas.
2. **Concluído:** componentes compartilhados, tratamento de exceções e
   segurança interna.
3. **Em andamento:** migrar um domínio por vez — `notificacao` está concluído;
   serviços, repositórios, controladores, modelos e mapeadores seguem sempre
   junto de seus testes.
4. JavaScript por funcionalidade, preservando ou migrando atomicamente os
   seletores usados em HTML e CSS.
5. Contratos externos somente quando houver uma decisão explícita de versão ou
   migração de API e banco.
