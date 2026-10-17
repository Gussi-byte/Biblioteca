# Arquitetura

## Visão geral

A aplicação é um monólito Spring Boot organizado por domínio. Cada domínio
mantém junto o código HTTP, as regras de negócio e a persistência relacionada.

O fluxo mais comum é:

```text
requisição → controller → service → repository → PostgreSQL
                         ↘ model
```

- **Controller:** recebe HTTP, valida a entrada e devolve a resposta.
- **Service:** executa o caso de uso e controla a transação.
- **Repository:** consulta ou grava dados.
- **Model:** representa o domínio e protege regras do próprio objeto.
- **DTO:** define os dados aceitos ou devolvidos pela API.

Controllers não devem conter consultas ao banco ou regras extensas. Repositories
não decidem permissões. Services coordenam essas partes sem assumir detalhes de
HTML ou HTTP.

## Domínios

| Pacote | Responsabilidade |
| --- | --- |
| `acervo` | Obras, autores, categorias e capas |
| `biblioteca` | Instituição, vínculo do usuário e biblioteca ativa |
| `usuario` | Conta, cadastro, login local e Google |
| `emprestimo` | Empréstimos e renovações |
| `reserva` | Solicitação e ciclo de vida de reservas |
| `notificacao` | Avisos e tarefas de lembrete |
| `preferencia` | Tema, marca e identidade visual |
| `compartilhado` | Erros e componentes usados por mais de um domínio |
| `configuracao` | Segurança, web, senha e agendamento |

## Multibiblioteca

`Usuario` é a conta global. `VinculoUsuarioBiblioteca` informa em quais
bibliotecas essa pessoa participa e qual é seu perfil em cada uma.

`Biblioteca` é a dona dos dados institucionais. A V4 já associa `Obra` a uma
biblioteca. Durante a transição, `ServicoBibliotecaAtual` resolve a Biblioteca
Municipal pelo slug configurado.

`ServicoVinculoBiblioteca` cria vínculos ausentes nos novos cadastros e exige um
vínculo ativo nos fluxos de autenticação. A V5 reconcilia os usuários criados
depois da V2 sem alterar vínculos que já existam.

Ainda falta permitir seleção por domínio, subdomínio ou sessão e completar o
isolamento dos fluxos de circulação. Até isso ser concluído, o projeto não deve
ser apresentado como totalmente isolado para múltiplas instituições.

## Segurança

Spring Security protege rotas por perfil. O login pode usar senha local ou
Google. Ambos carregam o perfil do vínculo com a biblioteca ativa. O perfil
global de `Usuario` continua no modelo somente durante a migração gradual.

Uma operação institucional nunca deve aceitar um `bibliotecaId` enviado pelo
cliente como autorização. O servidor resolve a biblioteca e verifica o vínculo.

## Banco e arquivos

Flyway controla o schema e Hibernate usa `ddl-auto=validate`. Uploads ficam fora
do classpath, no diretório configurado por `UPLOAD_DIR`.
