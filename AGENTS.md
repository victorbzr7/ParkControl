# Guia para agentes de IA — ParkControl SGE

Vale para qualquer IA que trabalhe neste repositório (Codex, Claude Code e outras).

## O projeto

Sistema de Gerenciamento de Estacionamento (SGE): aplicação desktop da disciplina de
Programação Orientada a Objetos (POO), feita em equipe.

- Especificação, fonte única dos requisitos (RF/RNF/RN): `docs/Estacionamento_SGE_4.pdf`.
- O que está pronto e o que falta: `docs/STATUS.md`.
- Guia da equipe: `docs/SETUP-EQUIPE.md`. **Leia antes de programar.**

## Stack e restrições

- Java 17, Swing, JDBC puro, MySQL 8.4 e Maven Wrapper (`mvnw.cmd`; não use Maven instalado).
- Dependências permitidas: `mysql-connector-j`, JUnit 5 e FlatLaf. iText, só no módulo de relatórios.
- **Proibido** Spring, Hibernate/JPA, Lombok ou qualquer outra dependência sem aprovação.

## Arquitetura

Pacote base: `com.parkcontrol.sge`. Fluxo: `view` → `service` → `dao` (interfaces) ← `dao/jdbc`.

| Pacote | Pode | Não pode |
|---|---|---|
| `model` | Entidades simples | Depender de outra camada, SQL ou Swing |
| `dao` | Interfaces dos DAOs e exceções de persistência | Ter SQL ou regra de negócio |
| `dao/jdbc` | SQL com `PreparedStatement`, usando a `Connection` recebida | Ter regra de negócio, abrir transação dentro de um DAO ou montar SQL com texto do usuário |
| `service` | Validações, regras de negócio e transações (`GerenciadorTransacao`); lançar `RegraNegocioException` | Usar Swing, conter SQL ou depender de `dao/jdbc` |
| `view` | Telas Swing; chamar services por `ExecutorUi` | Chamar DAOs, conter SQL ou regra de negócio |
| `util` | Funções sem estado (CPF, placa, hash de senha) | Depender de outra camada |

`App.montarContexto` liga as implementações JDBC aos services; as telas recebem o `ContextoAplicacao`.

## Comandos (PowerShell, na raiz do projeto)

```powershell
# Cria os bancos e o config/db.properties. Pede a senha do root: deixe o usuário rodar.
powershell -ExecutionPolicy Bypass -File scripts\setup-db.ps1

.\mvnw.cmd test                                    # unitários + integração (MySQL, banco sge_test)
.\mvnw.cmd test "-DexcludedGroups=integracao"      # só unitários, sem MySQL
.\mvnw.cmd package                                 # testa e gera o jar
java -jar target\parkcontrol-sge.jar               # abre a aplicação (janela Swing)
```

`setup-db.ps1 -Recriar` **apaga todos os dados**: só com pedido explícito do usuário.

## Git e padrões

Não estão repetidos aqui; siga o `docs/SETUP-EQUIPE.md`:

- fluxo de branches e PR: [seção 2](docs/SETUP-EQUIPE.md#2-branch-de-trabalho);
- regras de Git da equipe: [seção 8](docs/SETUP-EQUIPE.md#8-regras-de-git-da-equipe);
- padrões dos CRUDs: [seção 9](docs/SETUP-EQUIPE.md#9-padrões-para-os-cruds).

## NUNCA

- Commitar `config/db.properties` ou qualquer senha.
- Alterar `sql/schema.sql` ou `sql/seed.sql` sem pedir.
- Mexer em `Sessao`, `MovimentacaoService` ou `Tema` sem pedir.
- Trabalhar direto na `main`.
- Fazer push ou merge sem o usuário pedir.
- Criar cores fora da classe `Tema`.

## Definição de pronto

- `.\mvnw.cmd test` passando, com testes para o que mudou.
- Compilação sem warnings (o `pom.xml` usa `-Xlint:all`).
- Código formatado conforme o `.editorconfig` (Java com 4 espaços, UTF-8).
- PR para a `main` com descrição do que mudou e de como testar, aberto quando o usuário pedir.
