# Segurança — ParkControl

**O ParkControl é um projeto acadêmico, não preparado para uso em um estacionamento real.**

## O que já existe

- Acesso somente com login de administrador; entradas e saídas registram quem as fez.
- Senhas guardadas como hash PBKDF2-HMAC-SHA256 com salt e 600 mil iterações.
- Usuário do banco da aplicação (`sge_app`) com privilégios mínimos
  (SELECT/INSERT/UPDATE/DELETE); a senha do `root` não é gravada em lugar nenhum.
- Credenciais locais em `config/db.properties`, fora do controle de versão.
- Consultas com `PreparedStatement` (sem SQL montado com texto do usuário).
- Integridade garantida pelo banco (chaves estrangeiras, `UNIQUE`, `CHECK`).

## Limitações conhecidas

- Não há perfis de acesso: todo administrador pode tudo.
- Não há bloqueio de conta após tentativas de login erradas.
- A conexão com o MySQL local não usa TLS obrigatório.
- O seed tem um login de desenvolvimento conhecido (`admin`/`admin123`). Troque a senha
  ou remova esse usuário em qualquer instalação que não seja de desenvolvimento.
- Nenhum pagamento é processado; o valor é apenas calculado.

**Não use dados pessoais reais.**

## Comunicar um problema

Não publique credenciais ou detalhes de exploração em issues. Use a opção privada
Security → Report a vulnerability, se estiver habilitada, ou um canal privado combinado
com o mantenedor.
