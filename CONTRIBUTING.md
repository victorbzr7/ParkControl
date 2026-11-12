# Como contribuir com ParkControl

## Antes de começar

Instale Node.js 20+ e execute:

~~~bash
npm test
npm start
~~~

O sistema de demonstração estará disponível em http://localhost:3000.

## Fluxo de trabalho

1. Confira o [roadmap](https://github.com/victorbzr7/ParkControl/issues/1).
2. Use uma branch descritiva, como feat/mapa-vagas ou fix/saida-veiculo.
3. Registre a alteração em uma issue e desenvolva uma funcionalidade de cada vez.
4. Adicione testes sempre que alterar as regras de negócio.
5. Execute npm test antes de enviar um pull request.
6. Descreva o que foi alterado e como validar.

## Cuidados

- Use dados fictícios nos testes. Nunca commite credenciais ou dados pessoais.
- Não exponha o servidor sem autenticação à internet.
- A busca por placa deve exigir autorização antes de qualquer implantação.
- Pagamentos e abertura de cancelas exigem validações adicionais.
