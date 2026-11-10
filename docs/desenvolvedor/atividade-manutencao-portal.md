# Manutenção do Portal de Bibliotecas

Referência: PR [#49](https://github.com/Gussi-byte/Biblioteca/pull/49),
commits de implementação `ceb11e6` e documentação `45e391a`.

## 1. Solicitação concreta

Adaptar o portal para uso em celulares, com menu lateral, filtros em modal e
cards compactos. Corrigir o fluxo para que login e retorno de uma biblioteca
mantenham o usuário no portal com sua conta global; a entrada na biblioteca
deve ser uma escolha explícita. Centralizar a edição da foto no portal e
preservar a conta global quando um administrador remove um vínculo local.

## 2. Classificação

**Manutenção perfectiva:** melhora de usabilidade e responsividade.
**Manutenção corretiva:** correção dos redirecionamentos e da exclusão indevida
da conta global pela gestão de uma biblioteca.

## 3. Dívida técnica

**Débito:** dependência do perfil global legado para definir o primeiro vínculo
na biblioteca padrão. Evidência: `ServicoVinculoBiblioteca.perfilInicial()`
retorna `usuario.getPerfil()` nessa biblioteca; nas demais, retorna `LEITOR`.
Isso mantém duas fontes de papel institucional e dificulta eliminar a
compatibilidade legada. **Prioridade alta**, antes de ampliar a administração
multibiblioteca. Planejar migração dos perfis para vínculos explícitos e remover
o fallback somente após validar os administradores existentes.

## 4. Análise de impacto

| Área | Componentes e efeitos |
| --- | --- |
| Interface | Templates do portal, fragments de perfil/menu, CSS responsivo e módulos ES de filtros, exibição e avatar. |
| Backend | `PortalBibliotecasController`, configuração e serviços de autenticação, `GestaoUsuarioService`, `ServicoVinculoBiblioteca` e serviços de circulação. |
| Dados | Conta e foto globais preservadas; vínculos, empréstimos, reservas, renovações e histórico tratados por biblioteca. Sem alteração de schema neste lote. |
| APIs | `/api/usuarios/me/foto`: consulta/edição da foto global; `POST /bibliotecas/sair`: retorno ao portal sem encerrar a conta; gestão de usuários: remoção apenas do vínculo local. |
| Testes | `ApplicationContextTest`, `FotoContaPortalHttpTest`, testes de autenticação, gestão, circulação, arquitetura e testes JavaScript de portal, avatar e galeria. |

## 5. Plano de mudança e liberação

1. Mapear contratos, sessão, vínculos e estilos compartilhados.
2. Extrair componentes reutilizáveis e ajustar os fluxos, preservando CSRF e isolamento entre bibliotecas.
3. Revisar código e validar visualmente desktop e mobile com o responsável.
4. Executar testes Java/JavaScript, build CSS, barreiras de integridade e inspeção Verifly do SHA final.
5. Fazer push na `feature/multibiblioteca`, revisar a PR e integrar em `develop` após CI aprovado.
6. Planejar release e deploy em uma etapa posterior; não fazem parte desta integração.

Evidências do lote: 315 testes Java contabilizados, zero falhas/erros e um skip
PostgreSQL local; 106 testes JavaScript aprovados; 13 bundles CSS verificados.
O CI do commit `45e391a` passou com PostgreSQL. O Verifly aprovou suas 14
verificações na execução `20261110T183016Z-a6dec05e`. A inclusão deste documento
gera um novo SHA, que exige nova inspeção antes da integração.
