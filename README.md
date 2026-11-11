# ParkControl — MVP v0.1

Protótipo acadêmico de gerenciamento de estacionamento: registro de entrada/saída por placa, ticket digital, identificação manual de vaga, busca por placa e cálculo de valor de estadia.

## Executar

Requer **Node.js 20+**, sem dependências externas.

~~~bash
npm start
~~~

Acesse **http://localhost:3000**. Os dados ficam salvos localmente em data/parking.json (ignorado pelo Git).

~~~bash
npm test
~~~

## Recursos disponíveis
- Entrada de veículos com validação de placas brasileiras (antigas e Mercosul).
- Ticket único por estadia; prevenção de entradas duplicadas.
- Definição manual de vaga e prevenção de alocação simultânea.
- Busca simples por placa para demonstração local.
- Saída com horário e cálculo de tarifa (primeira hora R$ 10; adicionais iniciadas R$ 5).
- Painel de ocupação com capacidade inicial de 100 vagas.
- API REST básica e testes automatizados do domínio.

## Próximas etapas
1. PostgreSQL e migrações; autenticação e perfis.
2. QR Code ou leitor de cartões e emissão/impressão de ticket.
3. Cobrança real com conciliação e confirmação antes de liberar saída.
4. Mapa visual de vagas e confirmação segura de localização.
5. LPR/ANPR e integração com câmeras e cancelas usando hardware de teste.
6. Auditoria, LGPD, contingência, backups, observabilidade e implantações.

## Segurança e limitações
**Não usar em estacionamento real nem publicar diretamente na internet.** É uma demonstração sem login, pagamento, criptografia de dados em repouso ou antifraude. A rota /api/locate retorna dados por placa para testar o conceito, mas em produção **deve exigir autenticação e comprovação de posse do ticket**; apenas a placa não pode revelar a localização. A saída **não confirma pagamento e não abre cancela**. O armazenamento JSON só é adequado a protótipo local de um processo; não é apropriado a múltiplos operadores simultâneos. Use dados fictícios nos testes.

## API
- GET /api/stats
- GET /api/stays
- POST /api/stays — { "plate": "ABC1D23", "model": "Onix" }
- PATCH /api/stays/:id/spot — { "spot": "B-047" }
- POST /api/stays/:id/exit
- GET /api/locate?plate=ABC1D23 — **somente demo local**
