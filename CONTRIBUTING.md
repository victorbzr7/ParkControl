# Como contribuir com o ParkControl

## Antes de começar

Siga o [guia de setup da equipe](docs/SETUP-EQUIPE.md): JDK 17, MySQL 8.4,
`scripts\setup-db.ps1` e `.\mvnw.cmd test`.

## Fluxo de trabalho

1. Crie a sua branch a partir de `feature/migracao-java-mysql` (enquanto a migração não
   for integrada à `main`), com um nome descritivo, como `feature/crud-donos`.
2. Desenvolva uma funcionalidade por vez, ligada a um requisito da especificação
   (RF/RN/RNF); atualize o [docs/STATUS.md](docs/STATUS.md) quando concluir.
3. Siga as camadas: a tela (`view/`) chama o serviço (`service/`), que chama o DAO
   (`dao/`). A tela não acessa o banco diretamente.
4. Use a classe `view/Tema` para cores, fontes e componentes; não use cores soltas.
5. Adicione testes ao mudar regras de negócio ou DAOs. Testes de integração estendem
   `BancoTesteBase` e usam somente o banco `sge_test`.
6. Rode `.\mvnw.cmd test` antes de abrir o pull request.
7. Abra o pull request contra a branch de onde você partiu, descrevendo o que mudou e
   como validar.

## Cuidados

- **Nunca commite `config/db.properties`** nem qualquer senha. O arquivo já está no
  `.gitignore`; confira com `git status` antes de cada commit.
- Use apenas dados fictícios (o `ValidadorCpf.gerar()` cria CPFs válidos para testes).
- Não adicione dependências sem combinar com a equipe. Hoje são só mysql-connector-j,
  FlatLaf e JUnit 5.
- Mudanças no `sql/schema.sql` precisam ser combinadas: elas exigem recriar os bancos
  (`setup-db.ps1 -Recriar`) em todas as máquinas.
