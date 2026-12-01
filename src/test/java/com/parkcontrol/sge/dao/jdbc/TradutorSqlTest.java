package com.parkcontrol.sge.dao.jdbc;

import com.parkcontrol.sge.dao.PersistenciaException;
import com.parkcontrol.sge.dao.ViolacaoIntegridadeException;
import org.junit.jupiter.api.Test;

import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;

/** Teste unitário (sem banco) da extração do nome da constraint nas mensagens do MySQL. */
class TradutorSqlTest {

    @Test
    void extraiNomeDaRestricao() {
        assertEquals("uk_estadia_veiculo_ativo",
                TradutorSql.restricao("Duplicate entry '900' for key 'estadia.uk_estadia_veiculo_ativo'"));
        assertEquals("fk_veiculo_dono", TradutorSql.restricao("Cannot add or update a child row: a foreign key "
                + "constraint fails (`sge_test`.`veiculo`, CONSTRAINT `fk_veiculo_dono` FOREIGN KEY (`dono_id`) "
                + "REFERENCES `dono` (`id`))"));
        assertEquals("ck_estadia_periodo", TradutorSql.restricao("Check constraint 'ck_estadia_periodo' is violated."));
        assertEquals("dono_id", TradutorSql.restricao("Column 'dono_id' cannot be null"));
        assertNull(TradutorSql.restricao("outra mensagem"));
        assertNull(TradutorSql.restricao(null));
    }

    @Test
    void classificaPorCodigoDeErro() {
        PersistenciaException dup = TradutorSql.traduzir("x",
                new SQLException("Duplicate entry 'A' for key 'veiculo.uk_veiculo_placa'", "23000", 1062));
        ViolacaoIntegridadeException v = assertInstanceOf(ViolacaoIntegridadeException.class, dup);
        assertEquals(ViolacaoIntegridadeException.Tipo.DUPLICADO, v.getTipo());
        assertEquals("uk_veiculo_placa", v.getRestricao());

        PersistenciaException check = TradutorSql.traduzir("x",
                new SQLException("Check constraint 'ck_dono_cpf' is violated.", "HY000", 3819));
        assertEquals(ViolacaoIntegridadeException.Tipo.CHECK,
                assertInstanceOf(ViolacaoIntegridadeException.class, check).getTipo());

        PersistenciaException conexao = TradutorSql.traduzir("x",
                new SQLException("Communications link failure", "08S01", 0));
        assertFalse(conexao instanceof ViolacaoIntegridadeException);
    }
}
