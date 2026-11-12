# 🚗 ParkControl

[![Testes automatizados](https://github.com/victorbzr7/ParkControl/actions/workflows/tests.yml/badge.svg)](https://github.com/victorbzr7/ParkControl/actions/workflows/tests.yml)

**Sistema inteligente de gerenciamento de estacionamentos**, com controle de entrada e saída, tickets digitais e localização de veículos por placa. O projeto será expandido para incluir leitura automática de placas (LPR/ANPR), mapa de vagas, QR Code e integração com cancelas.

> **MVP v0.1 — demonstração local.** Nesta versão, a placa e a vaga são informadas manualmente. Não há câmera, pagamento real, login ou cancela conectada. **Não publicar na internet ou utilizar em um estacionamento real.**

## Funcionalidades

| Recurso | Situação |
| --- | --- |
| Registrar entrada por placa e emitir ticket digital | ✅ Implementado |
| Registrar data/hora da entrada e da saída | ✅ Implementado |
| Prevenir entradas duplicadas e vagas duplicadas | ✅ Implementado |
| Definir vaga manualmente e localizar o carro por placa | ✅ Demonstração local |
| Painel de ocupação e vagas disponíveis | ✅ Implementado |
| Simulação de tarifa por hora iniciada | ✅ Implementado |
| PostgreSQL, autenticação e auditoria | 🔜 Planejado |
| Tickets QR Code / RFID e pagamento confirmado | 🔜 Planejado |
| Mapa visual das vagas | 🔜 Planejado |
| Reconhecimento de placas por câmera (LPR/ANPR) | 🔜 Planejado |
| Integração com cancelas e sensores | 🔜 Planejado |

## Tecnologias e arquitetura

- **Node.js 20+** com API REST em JavaScript, sem bibliotecas externas no MVP.
- **HTML, CSS e JavaScript** na interface administrativa.
- **Armazenamento JSON local** durante a fase de protótipo (futuramente PostgreSQL).
- **Testes automatizados** pelo módulo nativo do Node.js e GitHub Actions (Node 20/22).

## Como executar no VS Code

Instale o Node.js LTS e Git. No terminal do VS Code, execute:

~~~bash
git clone https://github.com/victorbzr7/ParkControl.git
cd ParkControl
npm start
~~~

Abra **http://localhost:3000** no navegador do próprio computador. O servidor escuta apenas em **127.0.0.1**.

Para testar o código:

~~~bash
npm test
~~~

Não é necessário instalar pacotes de terceiros neste MVP. Os testes são executados automaticamente nos pushes e pull requests para a branch main por meio do [workflow do GitHub Actions](.github/workflows/tests.yml).

## Roteiro simples de testes manuais

1. Registre a entrada com uma placa **fictícia**, por exemplo ABC1D23.
2. Verifique se o sistema criou um ticket e atualizou o número de vagas ocupadas.
3. Escolha a vaga B-047.
4. Pesquise ABC1D23 em Localizar veículo e verifique a vaga.
5. Tente adicionar novamente a mesma placa: o sistema deve impedir duas estadias abertas.
6. Registre a saída: o valor é apenas calculado, **não é cobrado**.

## Organização do projeto

~~~text
ParkControl/
├── .github/
│   ├── workflows/tests.yml
│   ├── ISSUE_TEMPLATE/
│   └── PULL_REQUEST_TEMPLATE.md
├── public/             # Interface do painel
├── src/core.js         # Regras de negócio
├── src/server.js       # API e servidor local
├── test/core.test.js   # Testes de domínio
├── CONTRIBUTING.md
├── SECURITY.md
├── package.json
└── README.md
~~~

## API (uso local)

| Método | Endpoint | Descrição |
| --- | --- | --- |
| GET | /api/stats | Ocupação |
| GET | /api/stays | Movimentações |
| POST | /api/stays | Entrada: placa e modelo |
| PATCH | /api/stays/:id/spot | Definir vaga |
| POST | /api/stays/:id/exit | Registrar saída e simular tarifa |
| GET | /api/locate?plate=ABC1D23 | Localização por placa (somente demo) |

As tarifas demonstrativas são **R$ 10 na primeira hora** e **R$ 5 por hora adicional iniciada**.

## Próximas etapas

Consulte a [Issue #1 — Roadmap de desenvolvimento](https://github.com/victorbzr7/ParkControl/issues/1).

- PostgreSQL, login e perfis de acesso.
- Impressão/validação de tickets e cobrança efetiva.
- Localização com validação de ticket e mapa visual.
- Identificação automática da placa e hardware de controle de acesso.
- Conformidade com a LGPD, auditoria, backups e testes de integração.

## Segurança e privacidade

O protótipo **não possui autenticação**. A busca por placa permite ver a vaga e o horário de entrada; por isso só pode ser usada no ambiente local de demonstração. Em produção, será necessário autenticar o usuário e/ou validar o ticket. Não insira placas reais, informações pessoais nem credenciais de clientes. O banco JSON local não oferece as garantias de concorrência ou durabilidade necessárias para operação comercial. Nenhum pagamento é validado e nenhuma cancela é liberada.

Leia [SECURITY.md](SECURITY.md) e [CONTRIBUTING.md](CONTRIBUTING.md).

---

**ParkControl — Engenharia de Software · MVP v0.1**
