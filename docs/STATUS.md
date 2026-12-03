# Status dos requisitos — ParkControl SGE

Situação da branch `main` em relação à especificação
[Estacionamento_SGE_4.pdf](Estacionamento_SGE_4.pdf) (fonte única dos requisitos).

Legenda: ✅ atendido · 🟡 parcial (o que falta está descrito) · ⏳ com a equipe (fora do escopo desta migração) · ➖ não se aplica

Escopo desta migração: banco MySQL, camada de dados (DAOs com CRUD completo de todas as
entidades), login de administrador, tela de movimentação (entrada, saída e lista de
estacionados) e janela principal com menu. As telas de cadastro e os relatórios em PDF
ficaram para depois, sobre os DAOs prontos (ver [SETUP-EQUIPE.md](SETUP-EQUIPE.md)). O cadastro
de administradores (RF01–RF04) já foi entregue; faltam donos, veículos e relatórios.

## Requisitos funcionais

| Req. | Descrição | Situação | Como / o que falta |
|---|---|---|---|
| RF01 | Cadastrar administradores | ✅ | Menu Cadastros → Administradores (`PainelAdministradores` → `AdministradorService.cadastrar` → `AdministradorDaoJdbc.inserir`). Valida campos obrigatórios, CPF, e-mail, tamanhos e senha (mínimo de 8 caracteres, gravada com `HashSenha`); recusa CPF, e-mail e login repetidos. |
| RF02 | Editar administradores | ✅ | `PainelAdministradores` → `AdministradorService.editar` → `AdministradorDaoJdbc.atualizar`. Cada administrador edita só os próprios dados (nome, CPF, e-mail e login); a `Sessao` e o cabeçalho da `TelaPrincipal` são atualizados na hora. A troca de senha não tem tela (`AdministradorDao.atualizarSenha` está pronto). |
| RF03 | Excluir administradores | ✅ | `PainelAdministradores` → `AdministradorService.excluir` → `AdministradorDaoJdbc.excluir`. Não permite excluir a própria conta nem quem já registrou estadias (`fk_estadia_admin_*`). |
| RF04 | Listar administradores | ✅ | Tabela do `PainelAdministradores` → `AdministradorService.listarTodos` → `AdministradorDaoJdbc.listarTodos`. O service devolve cópias sem o hash da senha. |
| RF05 | Cadastrar donos | 🟡 ⏳ | `DonoDao.inserir` pronto; CPF validado com `ValidadorCpf`. Falta a tela. |
| RF06 | Editar donos | 🟡 ⏳ | `atualizar` pronto. Falta a tela. |
| RF07 | Excluir donos | 🟡 ⏳ | `excluir` pronto; bloqueado se o dono tem veículos (`fk_veiculo_dono`). Falta a tela. |
| RF08 | Listar donos | 🟡 ⏳ | `listarTodos`, `buscarPorCpf` prontos. Falta a tela. |
| RF09 | Cadastrar veículos | 🟡 ⏳ | `VeiculoDao.inserir` pronto; dono obrigatório (RN01). Falta a tela. |
| RF10 | Editar veículos | 🟡 ⏳ | `atualizar` pronto. Falta a tela. |
| RF11 | Excluir veículos | 🟡 ⏳ | `excluir` pronto; bloqueado se o veículo tem estadias (`fk_estadia_veiculo`). Falta a tela. |
| RF12 | Listar veículos | 🟡 ⏳ | `listarTodos`, `buscarPorPlaca`, `listarPorDono` prontos. Falta a tela. |
| RF13 | Registrar entrada | ✅ | Tela Movimentação → placa + "Registrar entrada" (Alt+E). Exige veículo cadastrado ("Veículo não cadastrado") e vaga livre; gera ticket único. |
| RF14 | Registrar saída | ✅ | Pela placa ("Registrar saída", Alt+S) ou pela lista (duplo clique / Delete / botão). Mostra resumo com o valor a pagar. |
| RF15 | Calcular tempo de permanência | ✅ | `CalculadoraTarifa`; gravado em `estadia.tempo_total_min`. A lista mostra a permanência em andamento. |
| RF16 | Calcular valor a pagar (opcional) | ✅ | Toda hora iniciada é cobrada, mínimo 1 h: R$ 10,00 a primeira + R$ 5,00 cada adicional, sem tolerância. Valores na tabela `configuracao`; gravado em `estadia.valor_cobrado`. |
| RF17 | Listar veículos estacionados | ✅ | Tabela com ticket, placa, veículo, cor, dono, entrada, permanência e valor parcial; atualiza a cada 30 s e com F5. Cards de capacidade, ocupadas e livres. |
| RF18 | Gerar relatórios em PDF | ⏳ | Equipe. O schema já tem índices em `entrada` e `saida` para consultas por período. Biblioteca de PDF aprovada: iText Core 9.8.1 (`com.itextpdf`, licença AGPL v3), só para o módulo de relatórios (RF18–RF20). Ainda não está no `pom.xml`; entra junto com o módulo. |
| RF19 | Conteúdo do relatório (estacionados por período, tempo médio, receita) | ⏳ | Equipe. Os dados existem em `estadia` (`entrada`, `saida`, `tempo_total_min`, `valor_cobrado`). |
| RF20 | Exportar relatórios | ⏳ | Equipe (menu Relatórios já reservado, marcado como "em desenvolvimento"). |

## Requisitos não funcionais

| Req. | Descrição | Situação | Como / observação |
|---|---|---|---|
| RNF01 | Desenvolvido em Java | ✅ | Java 17 (Temurin), build com Maven Wrapper. |
| RNF02 | Banco MySQL | ✅ | MySQL 8.4 LTS; `sql/schema.sql`, `sql/seed.sql`, `scripts/setup-db.ps1`. |
| RNF03 | JDBC ou JPA | ✅ | JDBC puro (`dao/jdbc/`), sem ORM. |
| RNF04 | Responder em até 2 s | 🟡 | Não há teste de desempenho formal. Nos testes de integração, as operações de banco levam milissegundos; o login leva cerca de 0,3 s de propósito (PBKDF2 com 600 mil iterações). Operações de banco rodam fora da thread da interface (`ExecutorUi`), e a conexão tem timeout de 5 s. |
| RNF05 | Autenticação de administradores | ✅ | Tela de login modal; `AutenticacaoService` + `Sessao`. Sem login não há acesso ao sistema. |
| RNF06 | Senhas criptografadas | ✅ | Hash PBKDF2-HMAC-SHA256 com salt aleatório e 600 mil iterações (`HashSenha`, só JDK). É hash irreversível, a forma recomendada de guardar senhas; a senha nunca é gravada em texto puro. |
| RNF07 | Interface simples e intuitiva | ✅ | Swing com FlatLaf e a paleta do painel web anterior (`view/Tema`); telas de login e movimentação com mensagens claras. |
| RNF08 | Navegação rápida | ✅ | Menu com atalhos (Ctrl+M movimentação, Ctrl+L trocar usuário, Ctrl+Q sair) e atalhos na tela (Alt+E, Alt+S, F5, Delete). Módulos abertos ficam em memória (troca instantânea). |
| RNF09 | Tratamento de exceções | ✅ | `PersistenciaException`, `ViolacaoIntegridadeException` (com o nome da restrição), `RegraNegocioException`; mensagens amigáveis na tela; erros de inicialização no terminal, em diálogo e em `logs/parkcontrol.log` (`Diagnostico`). |
| RNF10 | Integridade dos dados | ✅ | FKs com `ON DELETE RESTRICT`, `UNIQUE` (CPF, e-mail, login, placa, ticket), `CHECK` (CPF, placa, período, fechamento da estadia), transações e bloqueio `SELECT ... FOR UPDATE` na lotação (testado com entradas concorrentes). |

## Regras de negócio

| Regra | Descrição | Situação | Como |
|---|---|---|---|
| RN01 | Veículo vinculado a um único dono | ✅ | `veiculo.dono_id` NOT NULL + `fk_veiculo_dono`. |
| RN02 | No máximo uma entrada ativa por veículo | ✅ | Verificada no serviço (mensagem com o ticket ativo) e garantida no banco: coluna gerada `veiculo_ativo` + `uk_estadia_veiculo_ativo`. |
| RN03 | Saída só com entrada correspondente | ✅ | A saída procura a estadia ativa; o `UPDATE` exige `saida IS NULL`; `ck_estadia_fechamento` exige tempo, valor e admin de saída. |
| RN04 | Cálculo automático da permanência | ✅ | Calculada na saída a partir do relógio do sistema; o operador não digita tempo nem valor. |
| RN05 | Apenas administradores registram entrada e saída | ✅ | Todo método de `MovimentacaoService` chama `sessao.exigirAdministrador()`; `estadia.admin_entrada_id` é NOT NULL e `admin_saida_id` é obrigatório no fechamento. |

## Casos de uso

| UC | Situação | Observação |
|---|---|---|
| UC01 Cadastrar veículo | ⏳ | `VeiculoDao` pronto; tela com a equipe. |
| UC02 Registrar entrada | ✅ | O veículo é selecionado pela placa. |
| UC03 Registrar saída | ✅ | Pela placa ou selecionando na lista; calcula tempo e valor. |
| UC04 Gerar relatório | ⏳ | Equipe (ver RF18–RF20). |

## Modelo de dados, integração e arquitetura

| Item | Situação | Observação |
|---|---|---|
| Administrador, Dono, Veículo, Estadia com os atributos da especificação | ✅ | `sql/schema.sql` e `model/`. |
| Dono (1)–(N) Veículo, Veículo (1)–(N) Estadia | ✅ | `fk_veiculo_dono`, `fk_estadia_veiculo`. |
| Integração com MySQL | ✅ | mysql-connector-j. |
| Biblioteca de PDF (iText/JasperReports) | ⏳ | iText Core 9.8.1 (AGPL v3) aprovado, só para os relatórios; será adicionado com o módulo (equipe). |
| Arquitetura em camadas (View, Service, DAO) | ✅ | `view/` → `service/` → `dao/` (interfaces) → `dao/jdbc/`. |

## Além da especificação

- **Tabela `configuracao`**: capacidade e tarifas (primeira hora e hora adicional), pedida pela equipe para tirar esses valores do código.
- **Ticket** único por estadia (18 caracteres hexadecimais), mantido do MVP anterior.
- **Controle de lotação**: a entrada é recusada quando as vagas acabam.
- **Gravação do administrador** que registrou a entrada e a saída.
- **Diagnóstico de inicialização**: log em arquivo e códigos de saída (0, 1, 2).

## Removido do MVP anterior (Node.js)

- Vaga e localização do veículo por vaga: fora da especificação, removidas por decisão da equipe.
- Servidor web, API REST e armazenamento em JSON: substituídos pela aplicação desktop Java + MySQL.

## Testes

166 testes automatizados (JUnit 5): unitários (validadores, hash, tarifa, serviços com
dados em memória, tema) e de integração com MySQL real no banco `sge_test` (DAOs,
transações, restrições do schema e concorrência na lotação). O CI do GitHub Actions roda
tudo com Java 17 e um MySQL 8.4 temporário.
