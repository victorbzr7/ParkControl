-- =====================================================================
-- ParkControl - SGE: dados iniciais de DESENVOLVIMENTO (aplicar só em sge)
-- Todos os dados são fictícios: CPFs sem dígito verificador válido,
-- e-mails em example.com e placas de teste com prefixo TST.
-- NÃO usar em produção: o administrador abaixo tem senha conhecida.
-- =====================================================================

-- Capacidade e tarifas que antes estavam fixas no código do MVP.
INSERT INTO configuracao (id, capacidade, tarifa_primeira_hora, tarifa_hora_adicional)
VALUES (1, 100, 10.00, 5.00);

-- Login: admin / Senha: admin123 (hash PBKDF2-HMAC-SHA256, 600.000 iterações)
INSERT INTO administrador (nome, cpf, email, login, senha_hash) VALUES
('Administrador de Desenvolvimento', '00000000001', 'admin@example.com', 'admin',
 'pbkdf2_sha256$600000$Qcq7vJbRbe5aKnKlSi+Q5g$b2DaH7JOXFnmq/4DN2BDx/I2ias22VAaxswc2bxXn6Y');

INSERT INTO dono (nome, cpf, telefone, email) VALUES
('Ana Exemplo',      '00000000101', '(85) 90000-0001', 'ana.exemplo@example.com'),
('Bruno Teste',      '00000000202', '(85) 90000-0002', 'bruno.teste@example.com'),
('Carla Fictícia',   '00000000303', '(85) 90000-0003', NULL),
('Davi Demonstração','00000000404', NULL,              'davi.demo@example.com');

INSERT INTO veiculo (placa, modelo, marca, cor, dono_id) VALUES
('TST1A11', 'Onix',  'Chevrolet',  'Prata',    (SELECT id FROM dono WHERE cpf = '00000000101')),
('TST2B22', 'HB20',  'Hyundai',    'Branco',   (SELECT id FROM dono WHERE cpf = '00000000101')),
('TST3333', 'Gol',   'Volkswagen', 'Preto',    (SELECT id FROM dono WHERE cpf = '00000000202')),
('TST4D44', 'Argo',  'Fiat',       'Vermelho', (SELECT id FROM dono WHERE cpf = '00000000303')),
('TST5555', 'Kwid',  'Renault',    'Cinza',    (SELECT id FROM dono WHERE cpf = '00000000404'));
