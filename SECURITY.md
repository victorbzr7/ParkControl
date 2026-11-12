# Segurança — ParkControl

**O MVP v0.1 é um protótipo local, não preparado para produção.**

## Limitações conhecidas

- APIs sem autenticação ou autorização.
- Pesquisa de vaga por placa sem verificação do ticket.
- Persistência JSON local sem proteção transacional ou criptografia.
- Saída simulada sem verificação de pagamento.
- Ausência de integração segura com cancelas e câmeras.

**Não exponha o serviço à internet e não utilize dados pessoais reais.**

## Comunicar um problema

Não publique credenciais ou informações de exploração em issues. Use a opção privada Security → Report a vulnerability se estiver habilitada, ou um canal privado acordado com o mantenedor.

## Antes de uma implantação comercial

Adicionar autenticação, perfis, banco transacional, logs de auditoria, proteções LGPD, backups, gestão de segredos, integração segura com hardware e testes completos.
