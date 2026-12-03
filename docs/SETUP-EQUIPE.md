# Setup da equipe — ParkControl SGE (Java + MySQL)

Guia rápido para quem vai desenvolver os CRUDs e os relatórios sobre a base da
branch `main`. Requisitos: [Estacionamento_SGE_4.pdf](Estacionamento_SGE_4.pdf).
O que já está pronto e o que falta, por requisito: [STATUS.md](STATUS.md).

## 1. Pré-requisitos

- **JDK 17** (recomendado: Eclipse Temurin 17), com `JAVA_HOME` apontando para ele.
  Confira com `java -version`, `javac -version` e `echo $env:JAVA_HOME`.
- **MySQL 8.4 LTS** rodando como serviço na porta 3306, com acesso ao usuário `root`.
- **Maven não precisa ser instalado**: o projeto usa o Maven Wrapper (`mvnw.cmd`),
  que baixa o Maven 3.9.16 na primeira execução.

## 2. Branch de trabalho

Cada pessoa cria **a própria branch a partir da `main`** atualizada:

```powershell
git checkout main
git pull
git checkout -b crud-dono   # use um nome que descreva a sua parte
```

Abra o pull request da sua branch **contra a `main`**. A `main` é protegida: o merge exige
o CI "Java 17 + MySQL 8.4" verde e uma aprovação.

**Todo PR precisa da aprovação do Vitor (`@victorbzr7`)**, mesmo que outro colega já tenha
aprovado. O arquivo `.github/CODEOWNERS` aponta essa conta como responsável por todo o repositório,
e o GitHub pede a revisão automaticamente quando o PR é aberto.

Antes de abrir o PR, veja as [regras de Git da equipe](#8-regras-de-git-da-equipe).

## 3. Banco de dados

Na raiz do projeto, em um PowerShell:

```powershell
powershell -ExecutionPolicy Bypass -File scripts\setup-db.ps1
```

O script pede a senha do `root` (sem exibi-la) e:

- cria os bancos `sge` (aplicação) e `sge_test` (testes de integração);
- cria o usuário `sge_app@localhost`, com apenas SELECT/INSERT/UPDATE/DELETE nos dois bancos;
- aplica `sql/schema.sql` nos dois e `sql/seed.sql` (dados fictícios) só no `sge`;
- grava `config/db.properties` com a senha gerada do `sge_app`. **Esse arquivo é
  ignorado pelo git e nunca deve ser commitado.**

Se os bancos já tiverem tabelas, o script para sem alterar nada. Para apagar e
recriar tudo (**perde os dados**), use `-Recriar`.

Login de desenvolvimento do seed: **`admin` / `admin123`** (apenas para desenvolvimento local).

## 4. Testes

```powershell
.\mvnw.cmd test
```

Roda os testes unitários e os de integração, que usam o banco `sge_test` e o
limpam antes de cada teste. Eles se recusam a rodar se o nome do banco não
terminar em `_test`. Para rodar só os unitários (sem MySQL):

```powershell
.\mvnw.cmd test "-DexcludedGroups=integracao"
```

Testes de integração novos devem estender `BancoTesteBase`
(`src/test/java/com/parkcontrol/sge/dao/jdbc/`), que já abre a conexão, limpa o
banco e oferece fábricas de dados (`donoSalvo()`, `veiculoSalvo()`, ...).

O GitHub Actions (`.github/workflows/tests.yml`) roda os mesmos testes, com um MySQL 8.4
temporário, em todo pull request contra a `main` e a cada push na `main` e nas branches
`feature/**`. Em branches com outro nome (ex.: `crud-dono`), o CI só roda depois que o PR
é aberto.

## 5. Rodar a aplicação

Na raiz do projeto (o programa lê `config/db.properties` a partir dela):

```powershell
.\mvnw.cmd package "-DskipTests"
java -jar target\parkcontrol-sge.jar
```

Entre com `admin` / `admin123`. Pela IDE, rode a classe `com.parkcontrol.sge.App`
com o diretório de trabalho na raiz do projeto.

### Se a aplicação não abrir

O terminal mostra cada etapa (`[ParkControl] Banco: ...`, `Conexão com o banco OK.`,
`Aguardando login...`). Qualquer erro aparece no terminal, em um diálogo e, com a
stack trace completa, em `logs\parkcontrol.log` (na pasta de onde o programa foi
iniciado). Código de saída (`echo $LASTEXITCODE`):

| Código | Significado |
|---|---|
| 0 | Encerrado pelo usuário (inclusive login cancelado; o terminal avisa) |
| 1 | Erro ao iniciar: configuração, conexão com o MySQL ou erro inesperado |
| 2 | Sem ambiente gráfico (ex.: `-Djava.awt.headless=true`) |

Causas comuns: rodar fora da raiz do projeto (`config\db.properties` não encontrado),
MySQL parado (`Get-Service MySQL84`) ou senha do `sge_app` diferente da do banco
(rode `scripts\setup-db.ps1 -Recriar` ou corrija `config\db.properties`).

### Adicionar o seu módulo ao menu

1. Crie um `JPanel` em `view/` que receba o `ContextoAplicacao` (ele traz a `Sessao`
   e o `GerenciadorTransacao`).
2. Em `TelaPrincipal.montarMenu()`, troque o item "(em desenvolvimento)" do seu módulo
   (marcado com `EQUIPE:`) por:
   ```java
   cadastros.add(item("Donos de veículos", KeyEvent.VK_D, null,
           () -> abrirModulo("donos", "Donos de veículos", () -> new PainelDonos(contexto))));
   ```
3. Rode as operações de banco com `ExecutorUi.executar(...)`: a tela não congela e as
   exceções viram mensagens amigáveis (`RegraNegocioException` → aviso; erro de banco → erro).
4. **Visual: use a classe `view/Tema`, não cores nem fontes soltas** (nada de
   `new Color(...)`/`new Font(...)` nas telas). O tema (FlatLaf claro com a paleta do
   ParkControl) já é aplicado uma vez no `App.main`; não chame `UIManager.setLookAndFeel`.
   - Cores: `Tema.FUNDO` (fundo da tela), `Tema.CARD`, `Tema.BORDA`, `Tema.DESTAQUE`,
     `Tema.TEXTO`, `Tema.TEXTO_SECUNDARIO`, `Tema.SUCESSO`, `Tema.ERRO`.
   - Fábricas: `Tema.criarCard(layout)`, `Tema.criarBotaoPrimario("Salvar")`,
     `Tema.criarBotaoSecundario("Cancelar")`, `Tema.criarTitulo(...)`,
     `Tema.criarTituloPagina(...)`, `Tema.criarTextoSecundario(...)`, `Tema.criarRotuloCampo(...)`.
   - Modelo de tela: `PainelMovimentacao` (fundo `Tema.FUNDO`, cards brancos, tabela zebrada).

## 6. Onde está cada coisa

Pacote base: `src/main/java/com/parkcontrol/sge/`

| O quê | Onde | Observação |
|---|---|---|
| Entidades | `model/` | `Administrador`, `Dono`, `Veiculo` (contém o `Dono`), `Estadia`, `Configuracao` |
| Interfaces dos DAOs | `dao/` | `CrudDao<T>`: `inserir`, `atualizar`, `excluir`, `buscarPorId`, `listarTodos` |
| Implementações JDBC | `dao/jdbc/` | `AdministradorDaoJdbc`, `DonoDaoJdbc`, `VeiculoDaoJdbc`, `EstadiaDaoJdbc`, `ConfiguracaoDaoJdbc` |
| Conexão e transação | `dao/jdbc/FabricaConexao`, `dao/jdbc/GerenciadorTransacaoJdbc` | Os DAOs recebem a `Connection`; use `emTransacao(...)` / `semTransacao(...)` |
| Erros do banco | `dao/PersistenciaException`, `dao/ViolacaoIntegridadeException` | Ver seção 7 |
| Validador de CPF | `util/ValidadorCpf` | `isValido`, `normalizar` (11 dígitos para gravar), `formatar`, `gerar` |
| Validador de placa | `util/ValidadorPlaca` | `isValida`, `normalizar` (`abc-1d23` → `ABC1D23`) |
| Hash de senha | `util/HashSenha` | No service, ao cadastrar admin: `admin.setSenhaHash(HashSenha.gerar(senha))`; para trocar: `administradorDao.atualizarSenha(c, id, HashSenha.gerar(senha))` |
| Visual (cores, fontes, cards, botões) | `view/Tema` | Única fonte de cores e fontes das telas; usa o FlatLaf (`com.formdev:flatlaf`) |
| Admin logado | `service/Sessao` | Instância única criada na inicialização e passada às telas: `sessao.exigirAdministrador()` devolve o admin logado (sem o hash) ou lança `RegraNegocioException` se ninguém estiver logado |

Exemplo de uso de um DAO:

```java
GerenciadorTransacao tx = new GerenciadorTransacaoJdbc(
        new FabricaConexao(ConfiguracaoBanco.daAplicacao()));
DonoDao donoDao = new DonoDaoJdbc();

List<Dono> donos = tx.semTransacao(c -> donoDao.listarTodos(c));
```

## 7. Regras importantes para os CRUDs

- **CPF**: valide com `ValidadorCpf.isValido` e grave `ValidadorCpf.normalizar(cpf)`
  (o banco aceita só 11 dígitos).
- **Placa**: gravada em maiúsculas e sem hífen (`ABC1234` ou `ABC1D23`); o banco
  recusa outros formatos.
- **Senha do administrador**: `AdministradorDao.atualizar` **não** altera a senha;
  use `atualizarSenha`. A senha nunca é gravada em texto puro (RNF06).
- **Exclusões bloqueadas pelo banco** (`ViolacaoIntegridadeException`, tipo `REGISTRO_EM_USO`):
  - dono com veículos (`fk_veiculo_dono`);
  - veículo com estadias (`fk_estadia_veiculo`);
  - administrador que registrou estadias (`fk_estadia_admin_entrada` / `fk_estadia_admin_saida`).
- **Duplicados** (tipo `DUPLICADO`): `uk_administrador_cpf`, `uk_administrador_email`,
  `uk_administrador_login`, `uk_dono_cpf`, `uk_veiculo_placa`.

Converta a violação em `RegraNegocioException` **no service**; o `ExecutorUi` mostra a
mensagem na tela:

```java
try {
    tx.emTransacao(c -> donoDao.excluir(c, id));
} catch (ViolacaoIntegridadeException e) {
    if (e.isRestricao("fk_veiculo_dono")) {
        throw new RegraNegocioException(
                "Este dono possui veículos cadastrados e não pode ser excluído.", e);
    }
    throw e; // outra violação: não esconda o erro
}
```

## 8. Regras de Git da equipe

- **Nunca trabalhe direto na `main`**: todo trabalho vai em uma branch própria (seção 2).
- **Antes de abrir o PR**, na sua branch, traga a `main`, resolva os conflitos e rode os testes:
  ```powershell
  git pull origin main
  .\mvnw.cmd test
  ```
- **Na `TelaPrincipal`, mexa só na linha do seu item de menu** (seção 5), para não
  conflitar com os módulos dos colegas.
- **Não altere `sql/schema.sql` nem `sql/seed.sql` sem avisar a equipe.**
- **Nunca commite `config/db.properties`**: confira com `git status` antes de cada commit.

## 9. Padrões para os CRUDs

Todos os cadastros seguem o mesmo critério:

- **CPF**: valide com `ValidadorCpf.isValido` e grave o resultado de `ValidadorCpf.normalizar`
  (nessa ordem: `normalizar` lança `IllegalArgumentException` se o CPF for inválido).
- **E-mail**: aplique `trim()` e valide um formato simples (`texto@texto.texto`).
- **Tamanhos**: respeite os limites do `sql/schema.sql` e valide **no service**, não só na
  tela: nome 100, e-mail 150, login 50, telefone 20, modelo e marca 60, cor 30.
- **Duplicidade**: trate a `ViolacaoIntegridadeException` do tipo `DUPLICADO` pelo nome da
  constraint (ex.: `e.isRestricao("uk_dono_cpf")`) e converta em `RegraNegocioException` com
  mensagem amigável (ex.: "Já existe um dono com este CPF."). Os nomes estão na seção 7.
- **Exclusão bloqueada por FK** (tipo `REGISTRO_EM_USO`): também vira `RegraNegocioException`
  com mensagem amigável, como no exemplo da seção 7.
- **Senha de administrador**: mínimo de 8 caracteres, validada no service e gravada com
  `HashSenha.gerar`.
- **Na tela**: leia os campos (`getText()`, `getPassword()`, seleção da tabela) **antes** do
  `ExecutorUi.executar`, nunca dentro da tarefa, que roda fora da thread da interface.
  Desabilite os botões durante a operação e reabilite no `aoFinal`, que roda com ou sem erro:
  ```java
  String placa = campoPlaca.getText();
  habilitarOperacoes(false);
  ExecutorUi.executar(this, () -> movimentacao.registrarEntrada(placa),
          this::sucesso, this::falhou, this::reabilitar);
  ```
  Modelo completo: `PainelMovimentacao`.
- **Objetos devolvidos pelo DAO**: nunca os altere só para esconder dados (ex.: apagar o hash
  da senha). Devolva uma cópia sem o dado, como faz `Sessao.iniciar`.
