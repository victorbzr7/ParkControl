-- =====================================================================
-- ParkControl - SGE: esquema do banco (MySQL 8.4)
-- Aplicar em um banco vazio: sge (aplicação) e sge_test (testes).
-- Referência: docs/Estacionamento_SGE_4.pdf (seções 4, 6 e 7).
-- =====================================================================

-- Configuração do estacionamento (não consta na especificação; pedido do
-- time para guardar capacidade e tarifas). Sempre uma única linha (id = 1).
CREATE TABLE configuracao (
    id                     TINYINT       NOT NULL,
    capacidade             INT           NOT NULL,
    tarifa_primeira_hora   DECIMAL(10,2) NOT NULL,
    tarifa_hora_adicional  DECIMAL(10,2) NOT NULL,
    CONSTRAINT pk_configuracao PRIMARY KEY (id),
    CONSTRAINT ck_configuracao_linha_unica CHECK (id = 1),
    CONSTRAINT ck_configuracao_capacidade CHECK (capacidade > 0),
    CONSTRAINT ck_configuracao_tarifas CHECK (tarifa_primeira_hora >= 0 AND tarifa_hora_adicional >= 0)
) ENGINE = InnoDB;

-- 4.1 Administrador (RF01-RF04). Senha guardada como hash PBKDF2 com salt (RNF06).
CREATE TABLE administrador (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    nome        VARCHAR(100) NOT NULL,
    cpf         CHAR(11)     NOT NULL,
    email       VARCHAR(150) NOT NULL,
    login       VARCHAR(50)  NOT NULL,
    senha_hash  VARCHAR(255) NOT NULL,
    CONSTRAINT pk_administrador PRIMARY KEY (id),
    CONSTRAINT uk_administrador_cpf UNIQUE (cpf),
    CONSTRAINT uk_administrador_email UNIQUE (email),
    CONSTRAINT uk_administrador_login UNIQUE (login),
    CONSTRAINT ck_administrador_cpf CHECK (REGEXP_LIKE(cpf, '^[0-9]{11}$', 'c'))
) ENGINE = InnoDB;

-- 4.2 Dono de veículo (RF05-RF08).
CREATE TABLE dono (
    id        BIGINT       NOT NULL AUTO_INCREMENT,
    nome      VARCHAR(100) NOT NULL,
    cpf       CHAR(11)     NOT NULL,
    telefone  VARCHAR(20)  NULL,
    email     VARCHAR(150) NULL,
    CONSTRAINT pk_dono PRIMARY KEY (id),
    CONSTRAINT uk_dono_cpf UNIQUE (cpf),
    CONSTRAINT ck_dono_cpf CHECK (REGEXP_LIKE(cpf, '^[0-9]{11}$', 'c'))
) ENGINE = InnoDB;

-- 4.3 Veículo (RF09-RF12). RN01: todo veículo tem exatamente um dono.
-- Placa normalizada sem hífen: AAA9999 (antiga) ou AAA9A99 (Mercosul).
CREATE TABLE veiculo (
    id       BIGINT      NOT NULL AUTO_INCREMENT,
    placa    CHAR(7)     NOT NULL,
    modelo   VARCHAR(60) NOT NULL,
    marca    VARCHAR(60) NOT NULL,
    cor      VARCHAR(30) NOT NULL,
    dono_id  BIGINT      NOT NULL,
    CONSTRAINT pk_veiculo PRIMARY KEY (id),
    CONSTRAINT uk_veiculo_placa UNIQUE (placa),
    CONSTRAINT ck_veiculo_placa CHECK (REGEXP_LIKE(placa, '^[A-Z]{3}[0-9][A-Z0-9][0-9]{2}$', 'c')),
    CONSTRAINT fk_veiculo_dono FOREIGN KEY (dono_id) REFERENCES dono (id)
        ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE = InnoDB;

-- 4.4 Estadia (RF13-RF17).
--   RN02: no máximo uma estadia aberta por veículo, garantida pelo índice
--         único sobre a coluna gerada veiculo_ativo (NULL quando encerrada).
--   RN03: saída só existe sobre uma entrada (mesma linha; saida >= entrada).
--   RN05: entrada e saída registram o administrador responsável.
CREATE TABLE estadia (
    id                BIGINT        NOT NULL AUTO_INCREMENT,
    ticket            CHAR(18)      NOT NULL,
    veiculo_id        BIGINT        NOT NULL,
    entrada           DATETIME      NOT NULL,
    saida             DATETIME      NULL,
    tempo_total_min   INT           NULL,
    valor_cobrado     DECIMAL(10,2) NULL,
    admin_entrada_id  BIGINT        NOT NULL,
    admin_saida_id    BIGINT        NULL,
    veiculo_ativo     BIGINT GENERATED ALWAYS AS (IF(saida IS NULL, veiculo_id, NULL)) STORED,
    CONSTRAINT pk_estadia PRIMARY KEY (id),
    CONSTRAINT uk_estadia_ticket UNIQUE (ticket),
    CONSTRAINT uk_estadia_veiculo_ativo UNIQUE (veiculo_ativo),
    CONSTRAINT fk_estadia_veiculo FOREIGN KEY (veiculo_id) REFERENCES veiculo (id)
        ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_estadia_admin_entrada FOREIGN KEY (admin_entrada_id) REFERENCES administrador (id)
        ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_estadia_admin_saida FOREIGN KEY (admin_saida_id) REFERENCES administrador (id)
        ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT ck_estadia_periodo CHECK (saida IS NULL OR saida >= entrada),
    CONSTRAINT ck_estadia_fechamento CHECK (
        (saida IS NULL AND tempo_total_min IS NULL AND valor_cobrado IS NULL AND admin_saida_id IS NULL)
        OR
        (saida IS NOT NULL AND tempo_total_min IS NOT NULL AND tempo_total_min >= 0
            AND valor_cobrado IS NOT NULL AND valor_cobrado >= 0 AND admin_saida_id IS NOT NULL)
    )
) ENGINE = InnoDB;

-- Consultas de relatório por período e lista de estacionados.
CREATE INDEX ix_estadia_entrada ON estadia (entrada);
CREATE INDEX ix_estadia_saida ON estadia (saida);
