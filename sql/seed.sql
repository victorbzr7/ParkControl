-- =====================================================================
-- ParkControl - SGE: dados iniciais de DESENVOLVIMENTO (aplicar só em sge)
--
-- DADOS FICTÍCIOS. Nomes, telefones, e-mails (example.com) e placas
-- (prefixo TST) são inventados. Os CPFs foram GERADOS ALEATORIAMENTE com
-- dígitos verificadores válidos (ValidadorCpf.gerar()), para que os
-- registros possam ser editados pelos CRUDs que validam o CPF. Eles não
-- se referem a nenhuma pessoa conhecida e não devem ser usados fora do
-- ambiente de desenvolvimento.
--
-- NÃO usar em produção: o administrador abaixo tem senha conhecida.
-- =====================================================================

-- Capacidade e tarifas que antes estavam fixas no código do MVP.
INSERT INTO configuracao (id, capacidade, tarifa_primeira_hora, tarifa_hora_adicional)
VALUES (1, 100, 10.00, 5.00);

-- Login: admin / Senha: admin123 (hash PBKDF2-HMAC-SHA256, 600.000 iterações)
INSERT INTO administrador (nome, cpf, email, login, senha_hash) VALUES
('Administrador de Desenvolvimento', '32206671042', 'admin@example.com', 'admin',
 'pbkdf2_sha256$600000$Qcq7vJbRbe5aKnKlSi+Q5g$b2DaH7JOXFnmq/4DN2BDx/I2ias22VAaxswc2bxXn6Y');

INSERT INTO dono (nome, cpf, telefone, email) VALUES
('Ana Exemplo',      '75451780765', '(85) 90000-0001', 'ana.exemplo@example.com'),
('Bruno Teste',      '40210358939', '(85) 90000-0002', 'bruno.teste@example.com'),
('Carla Fictícia',   '04095819332', '(85) 90000-0003', NULL),
('Davi Demonstração','33432374771', NULL,              'davi.demo@example.com');

INSERT INTO veiculo (placa, modelo, marca, cor, dono_id) VALUES
('TST1A11', 'Onix',  'Chevrolet',  'Prata',    (SELECT id FROM dono WHERE cpf = '75451780765')),
('TST2B22', 'HB20',  'Hyundai',    'Branco',   (SELECT id FROM dono WHERE cpf = '75451780765')),
('TST3333', 'Gol',   'Volkswagen', 'Preto',    (SELECT id FROM dono WHERE cpf = '40210358939')),
('TST4D44', 'Argo',  'Fiat',       'Vermelho', (SELECT id FROM dono WHERE cpf = '04095819332')),
('TST5555', 'Kwid',  'Renault',    'Cinza',    (SELECT id FROM dono WHERE cpf = '33432374771'));
