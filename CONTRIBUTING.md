# Como contribuir com o ParkControl

## Antes de começar

Siga o [guia de setup da equipe](docs/SETUP-EQUIPE.md): JDK 17, MySQL 8.4,
`scripts\setup-db.ps1` e `.\mvnw.cmd test`.

## Fluxo de trabalho

1. Crie a sua branch a partir da `main` atualizada (`git checkout main`, `git pull`,
   `git checkout -b crud-dono`), com um nome que descreva a sua parte. Nunca trabalhe
   direto na `main`.
2. Desenvolva uma funcionalidade por vez, ligada a um requisito da especificação
   (RF/RN/RNF); atualize o [docs/STATUS.md](docs/STATUS.md) quando concluir.
3. Siga as camadas: a tela (`view/`) chama o serviço (`service/`), que chama o DAO
   (`dao/`). A tela não acessa o banco diretamente.
4. Use a classe `view/Tema` para cores, fontes e componentes; não use cores soltas.
5. Adicione testes ao mudar regras de negócio ou DAOs. Testes de integração estendem
   `BancoTesteBase` e usam somente o banco `sge_test`.
6. Antes de abrir o pull request, rode `git pull origin main` na sua branch, resolva os
   conflitos e rode `.\mvnw.cmd test`.
7. Abra o pull request contra a `main`, descrevendo o que mudou e como validar. O merge
   exige o CI "Java 17 + MySQL 8.4" verde e a aprovação do Vitor.

As demais regras estão em
[Regras de Git da equipe](docs/SETUP-EQUIPE.md#8-regras-de-git-da-equipe).

## Cuidados

- **Nunca commite `config/db.properties`** nem qualquer senha. O arquivo já está no
  `.gitignore`; confira com `git status` antes de cada commit.
- Use apenas dados fictícios (o `ValidadorCpf.gerar()` cria CPFs válidos para testes).
- Não adicione dependências sem aprovação. As permitidas são mysql-connector-j, FlatLaf,
  JUnit 5 e, **só no módulo de relatórios (RF18–RF20)**, iText Core 9.8.1 (`com.itextpdf`).
  O iText usa a licença [AGPL v3](https://www.gnu.org/licenses/agpl-3.0.html), que exige
  manter o código-fonte do projeto disponível; este repositório é público.
- Mudanças no `sql/schema.sql` precisam ser combinadas: elas exigem recriar os bancos
  (`setup-db.ps1 -Recriar`) em todas as máquinas.
