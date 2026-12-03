# 🚗 ParkControl — Sistema de Gerenciamento de Estacionamento (SGE)

[![Testes automatizados](https://github.com/victorbzr7/ParkControl/actions/workflows/tests.yml/badge.svg)](https://github.com/victorbzr7/ParkControl/actions/workflows/tests.yml)

Aplicação desktop em **Java + MySQL** para controlar a entrada e a saída de veículos de um
estacionamento: login de administrador, registro de entrada por placa, saída com cálculo
automático de permanência e valor, e lista dos veículos estacionados.

Os requisitos vêm de [docs/Estacionamento_SGE_4.pdf](docs/Estacionamento_SGE_4.pdf). O que
já foi atendido, requisito por requisito, está em [docs/STATUS.md](docs/STATUS.md).

> **Projeto acadêmico.** Use apenas dados fictícios. Não use em um estacionamento real.

## Funcionalidades

| Recurso | Situação |
| --- | --- |
| Login de administrador, com senha guardada como hash PBKDF2 | ✅ |
| Entrada por placa (somente veículo cadastrado), com ticket único | ✅ |
| Saída pela placa ou pela lista, com tempo e valor calculados | ✅ |
| Lista de estacionados, com permanência e valor parcial | ✅ |
| Capacidade e tarifas configuráveis no banco (tabela `configuracao`) | ✅ |
| Bloqueio de entrada duplicada e de lotação, garantido também pelo banco | ✅ |
| Camada de dados (CRUD) de administradores, donos e veículos | ✅ |
| Tela de cadastro de administradores | ✅ |
| Telas de cadastro de donos e veículos | 🔜 Em desenvolvimento pela equipe |
| Relatórios em PDF | 🔜 Em desenvolvimento pela equipe |

Tarifa: toda hora iniciada é cobrada (mínimo de 1 hora). São **R$ 10,00 na primeira hora** e
**R$ 5,00 por hora adicional**, sem tolerância. Os valores ficam na tabela `configuracao`.

## Tecnologias

- **Java 17** (Eclipse Temurin), interface **Swing** com [FlatLaf](https://www.formdev.com/flatlaf/)
- **MySQL 8.4 LTS** com **JDBC puro** (mysql-connector-j)
- **JUnit 5**: testes unitários e de integração com MySQL real
- **Maven Wrapper** (`mvnw`/`mvnw.cmd`): não é preciso instalar o Maven
- Arquitetura em camadas **View → Service → DAO**

## Como executar (Windows)

Pré-requisitos: JDK 17 com `JAVA_HOME` configurado e MySQL 8.4 rodando na porta 3306.

```powershell
git clone https://github.com/victorbzr7/ParkControl.git
cd ParkControl

# 1. Cria os bancos sge e sge_test, o usuário sge_app e o config/db.properties
#    (pede a senha do root do MySQL, que não é gravada)
powershell -ExecutionPolicy Bypass -File scripts\setup-db.ps1

# 2. Testes (unitários + integração no banco sge_test)
.\mvnw.cmd test

# 3. Gera e roda a aplicação (na raiz do projeto)
.\mvnw.cmd package "-DskipTests"
java -jar target\parkcontrol-sge.jar
```

Login de desenvolvimento do seed: **`admin` / `admin123`**. O seed também cadastra donos e
veículos fictícios (placas `TST1A11`, `TST2B22`, `TST3333`, `TST4D44`, `TST5555`).

Se a aplicação não abrir, veja o terminal e o arquivo `logs\parkcontrol.log`. O guia
[docs/SETUP-EQUIPE.md](docs/SETUP-EQUIPE.md) traz os códigos de saída e as causas comuns.

## Roteiro de teste manual

1. Entre com `admin` / `admin123`.
2. Digite `TST1A11` e clique em **Registrar entrada** (Alt+E). O veículo aparece na lista e
   o card "Vagas ocupadas" aumenta.
3. Tente registrar a entrada de `TST1A11` de novo. O sistema recusa e mostra o ticket ativo.
4. Tente uma placa sem cadastro, como `ABC1D23`. Aparece "Veículo não cadastrado".
5. Registre a saída de `TST1A11` (Alt+S, ou duplo clique na lista). Aparecem a permanência
   e o valor a pagar. O valor é só calculado, nada é cobrado.

## Organização do projeto

```text
ParkControl/
├── .github/workflows/tests.yml    # CI: Java 17 + MySQL 8.4
├── config/db.properties.example   # modelo; o real é gerado pelo setup e ignorado pelo git
├── docs/                          # especificação, STATUS.md, SETUP-EQUIPE.md
├── scripts/setup-db.ps1           # cria bancos, usuário e configuração local
├── sql/schema.sql                 # tabelas, chaves e restrições
├── sql/seed.sql                   # dados fictícios de desenvolvimento
└── src/
    ├── main/java/com/parkcontrol/sge/
    │   ├── App.java, Diagnostico.java   # inicialização, log e tratamento de falhas
    │   ├── model/                       # entidades
    │   ├── dao/                         # interfaces dos DAOs e exceções de persistência
    │   ├── dao/jdbc/                    # implementações JDBC
    │   ├── service/                     # regras de negócio, sessão e tarifa
    │   ├── view/                        # telas Swing e tema visual
    │   └── util/                        # CPF, placa e hash de senha
    └── test/java/...                    # testes unitários e de integração
```

## Equipe

Quem vai desenvolver os cadastros e os relatórios deve começar por
[docs/SETUP-EQUIPE.md](docs/SETUP-EQUIPE.md): branch de trabalho, banco, testes, onde fica
cada DAO e as regras de integridade. Para contribuir, veja [CONTRIBUTING.md](CONTRIBUTING.md).

## Segurança e privacidade

- As credenciais do banco ficam em `config/db.properties`, gerado localmente e **nunca
  versionado**. O usuário `sge_app` só tem SELECT/INSERT/UPDATE/DELETE.
- Senhas de administrador são guardadas como hash PBKDF2 com salt, nunca em texto puro.
- Use apenas dados fictícios: placas, CPFs e nomes de teste.

Leia [SECURITY.md](SECURITY.md).

## Licença

Este projeto é distribuído sob a **GNU Affero General Public License v3 (AGPL v3)**, porque o
módulo de relatórios em PDF usará o iText, que tem essa mesma licença. O texto completo está em
[LICENSE](LICENSE).

---

**ParkControl — Engenharia de Software**
