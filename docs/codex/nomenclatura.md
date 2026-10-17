# Nomenclatura

## Idioma

Use português brasileiro para conceitos do negócio, nomes criados pelo projeto,
mensagens e comentários. Mantenha nomes exigidos por frameworks e termos
conhecidos, como `DTO`, `REST`, `OAuth`, `OIDC`, `Flyway` e `PostgreSQL`.

Exemplos:

```text
Biblioteca
VinculoUsuarioBiblioteca
ServicoBibliotecaAtual
TarefaExpiracaoReserva
```

Não use acentos em identificadores Java, nomes de arquivo, propriedades ou
objetos do banco.

## Nomes claros

- Classe: substantivo ou papel — `Reserva`, `ReservaService`.
- Método: ação — `aprovarReserva`, `localizarPorBiblioteca`.
- Booleano: pergunta — `ativo`, `possuiVinculo`, `podeRenovar`.
- Teste: comportamento esperado — `deveNegarObraDeOutraBiblioteca`.
- Migration: descrição curta — `V6__vincula_preferencias_a_biblioteca.sql`.
- Branch: tipo e objetivo — `feature/preferencias-por-biblioteca`.

Evite nomes genéricos como `Util`, `Helper`, `Manager`, `dados`, `item` e
`processar` quando houver um termo de domínio mais preciso.

## Código legado

O projeto ainda mistura sufixos em inglês (`Service`, `Repository`,
`Controller`) e nomes em português (`Servico`, `Repositorio`, `Controlador`).
Não faça uma renomeação ampla junto de uma mudança funcional.

Ao criar código dentro de um domínio existente, siga o padrão predominante
desse domínio. Uma padronização maior deve ser um refactor próprio, incluindo
testes e referências, sem alterar rotas, JSON ou schema por acidente.

## Comentários

Comente decisões, riscos ou motivos. Não descreva literalmente a linha seguinte.
Prefira JavaDoc curto na classe quando a responsabilidade não for óbvia.
