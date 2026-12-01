package com.parkcontrol.sge.dao.jdbc;

import com.parkcontrol.sge.dao.ViolacaoIntegridadeException;
import com.parkcontrol.sge.model.Configuracao;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ConfiguracaoDaoJdbcTest extends BancoTesteBase {

    private final ConfiguracaoDaoJdbc dao = new ConfiguracaoDaoJdbc();

    @Test
    void obterEAtualizar() {
        Configuracao c = dao.obter(conexao);
        assertEquals(3, c.getCapacidade());
        assertEquals(new BigDecimal("10.00"), c.getTarifaPrimeiraHora());
        assertEquals(new BigDecimal("5.00"), c.getTarifaHoraAdicional());

        dao.atualizar(conexao, new Configuracao(50, new BigDecimal("12.50"), new BigDecimal("4.00")));
        c = dao.obter(conexao);
        assertEquals(50, c.getCapacidade());
        assertEquals(new BigDecimal("12.50"), c.getTarifaPrimeiraHora());
        assertEquals(new BigDecimal("4.00"), c.getTarifaHoraAdicional());
    }

    @Test
    void obterComBloqueioDentroDeTransacao() {
        GerenciadorTransacaoJdbc tx = new GerenciadorTransacaoJdbc(fabrica);
        int capacidade = tx.emTransacao(c -> dao.obterComBloqueio(c).getCapacidade());
        assertEquals(3, capacidade);
    }

    @Test
    void capacidadeDeveSerPositiva() {
        ViolacaoIntegridadeException ex = assertThrows(ViolacaoIntegridadeException.class,
                () -> dao.atualizar(conexao, new Configuracao(0, BigDecimal.TEN, BigDecimal.ONE)));
        assertEquals("ck_configuracao_capacidade", ex.getRestricao());
    }
}
