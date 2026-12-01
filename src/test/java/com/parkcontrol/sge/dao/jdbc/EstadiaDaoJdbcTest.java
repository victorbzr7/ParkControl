package com.parkcontrol.sge.dao.jdbc;

import com.parkcontrol.sge.dao.ViolacaoIntegridadeException;
import com.parkcontrol.sge.model.Administrador;
import com.parkcontrol.sge.model.Estadia;
import com.parkcontrol.sge.model.Veiculo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EstadiaDaoJdbcTest extends BancoTesteBase {

    private static final LocalDateTime OITO_HORAS = LocalDateTime.of(2026, 12, 1, 8, 0, 0);

    private final EstadiaDaoJdbc dao = new EstadiaDaoJdbc();
    private Administrador admin;
    private Veiculo veiculo;

    @BeforeEach
    void dados() {
        admin = administradorSalvo();
        veiculo = veiculoSalvo();
    }

    @Test
    void registrarEntradaEBuscar() {
        Estadia e = dao.inserir(conexao, novaEntrada(veiculo, admin, OITO_HORAS));
        assertNotNull(e.getId());

        Estadia lida = dao.buscarPorTicket(conexao, e.getTicket()).orElseThrow();
        assertEquals(e.getId(), lida.getId());
        assertEquals(OITO_HORAS, lida.getEntrada());
        assertNull(lida.getSaida());
        assertTrue(lida.isAtiva());
        assertEquals(admin.getId(), lida.getAdminEntradaId());
        assertNull(lida.getAdminSaidaId());
        assertEquals(veiculo.getPlaca(), lida.getVeiculo().getPlaca());
        assertEquals(veiculo.getDono().getNome(), lida.getVeiculo().getDono().getNome());

        assertEquals(e.getId(), dao.buscarAtivaPorVeiculo(conexao, veiculo.getId()).orElseThrow().getId());
        assertEquals(e.getId(), dao.buscarPorId(conexao, e.getId()).orElseThrow().getId());
    }

    @Test
    void rn02SegundaEntradaAtivaRecusadaPeloBanco() {
        dao.inserir(conexao, novaEntrada(veiculo, admin, OITO_HORAS));
        ViolacaoIntegridadeException ex = assertThrows(ViolacaoIntegridadeException.class,
                () -> dao.inserir(conexao, novaEntrada(veiculo, admin, OITO_HORAS.plusHours(1))));
        assertEquals(ViolacaoIntegridadeException.Tipo.DUPLICADO, ex.getTipo());
        assertEquals("uk_estadia_veiculo_ativo", ex.getRestricao());
    }

    @Test
    void registrarSaidaSoUmaVezRn03() {
        Estadia e = dao.inserir(conexao, novaEntrada(veiculo, admin, OITO_HORAS));
        Administrador outroAdmin = administradorSalvo();
        LocalDateTime saida = OITO_HORAS.plusMinutes(130);

        assertTrue(dao.registrarSaida(conexao, e.getId(), saida, 130, new BigDecimal("20.00"), outroAdmin.getId()));
        assertFalse(dao.registrarSaida(conexao, e.getId(), saida.plusHours(1), 190, new BigDecimal("25.00"),
                outroAdmin.getId()), "estadia já encerrada não pode ter nova saída");
        assertFalse(dao.registrarSaida(conexao, -1, saida, 1, BigDecimal.TEN, admin.getId()));

        Estadia lida = dao.buscarPorId(conexao, e.getId()).orElseThrow();
        assertFalse(lida.isAtiva());
        assertEquals(saida, lida.getSaida());
        assertEquals(130, lida.getTempoTotalMinutos());
        assertEquals(new BigDecimal("20.00"), lida.getValorCobrado());
        assertEquals(outroAdmin.getId(), lida.getAdminSaidaId());
        assertTrue(dao.buscarAtivaPorVeiculo(conexao, veiculo.getId()).isEmpty());
    }

    @Test
    void novaEntradaPermitidaAposSaida() {
        Estadia primeira = dao.inserir(conexao, novaEntrada(veiculo, admin, OITO_HORAS));
        dao.registrarSaida(conexao, primeira.getId(), OITO_HORAS.plusHours(1), 60, BigDecimal.TEN, admin.getId());

        Estadia segunda = dao.inserir(conexao, novaEntrada(veiculo, admin, OITO_HORAS.plusHours(2)));
        assertEquals(segunda.getId(), dao.buscarAtivaPorVeiculo(conexao, veiculo.getId()).orElseThrow().getId());
        assertEquals(2, dao.listarTodos(conexao).size());
    }

    @Test
    void saidaAntesDaEntradaRecusadaPeloBanco() {
        Estadia e = dao.inserir(conexao, novaEntrada(veiculo, admin, OITO_HORAS));
        ViolacaoIntegridadeException ex = assertThrows(ViolacaoIntegridadeException.class,
                () -> dao.registrarSaida(conexao, e.getId(), OITO_HORAS.minusMinutes(1), 0, BigDecimal.ZERO,
                        admin.getId()));
        assertEquals(ViolacaoIntegridadeException.Tipo.CHECK, ex.getTipo());
        assertEquals("ck_estadia_periodo", ex.getRestricao());
    }

    @Test
    void listarAtivasEContar() {
        Veiculo v2 = veiculoSalvo();
        Veiculo v3 = veiculoSalvo();
        Estadia tarde = dao.inserir(conexao, novaEntrada(v2, admin, OITO_HORAS.plusHours(2)));
        Estadia cedo = dao.inserir(conexao, novaEntrada(veiculo, admin, OITO_HORAS));
        Estadia encerrada = dao.inserir(conexao, novaEntrada(v3, admin, OITO_HORAS.plusHours(1)));
        dao.registrarSaida(conexao, encerrada.getId(), OITO_HORAS.plusHours(3), 120, BigDecimal.TEN, admin.getId());

        List<Estadia> ativas = dao.listarAtivas(conexao);
        assertEquals(List.of(cedo.getId(), tarde.getId()), ativas.stream().map(Estadia::getId).toList());
        assertEquals(2, dao.contarAtivas(conexao));
    }

    @Test
    void ticketUnico() {
        Estadia e = dao.inserir(conexao, novaEntrada(veiculo, admin, OITO_HORAS));
        Estadia outra = novaEntrada(veiculoSalvo(), admin, OITO_HORAS);
        outra.setTicket(e.getTicket());
        ViolacaoIntegridadeException ex = assertThrows(ViolacaoIntegridadeException.class,
                () -> dao.inserir(conexao, outra));
        assertEquals("uk_estadia_ticket", ex.getRestricao());
    }

    @Test
    void entradaExigeAdministradorExistenteRn05() {
        Administrador fantasma = novoAdministrador();
        fantasma.setId(999_999L);
        ViolacaoIntegridadeException ex = assertThrows(ViolacaoIntegridadeException.class,
                () -> dao.inserir(conexao, novaEntrada(veiculo, fantasma, OITO_HORAS)));
        assertEquals("fk_estadia_admin_entrada", ex.getRestricao());
    }

    @Test
    void atualizarEExcluir() {
        Estadia e = dao.inserir(conexao, novaEntrada(veiculo, admin, OITO_HORAS));
        e.setEntrada(OITO_HORAS.minusMinutes(30));
        e.setSaida(OITO_HORAS.plusMinutes(30));
        e.setTempoTotalMinutos(60);
        e.setValorCobrado(new BigDecimal("10.00"));
        e.setAdminSaidaId(admin.getId());
        assertTrue(dao.atualizar(conexao, e));

        Estadia lida = dao.buscarPorId(conexao, e.getId()).orElseThrow();
        assertEquals(OITO_HORAS.minusMinutes(30), lida.getEntrada());
        assertEquals(60, lida.getTempoTotalMinutos());

        assertTrue(dao.excluir(conexao, e.getId()));
        assertFalse(dao.excluir(conexao, e.getId()));
        assertTrue(dao.listarTodos(conexao).isEmpty());
    }

    @Test
    void fechamentoIncompletoRecusadoPeloBanco() {
        Estadia e = dao.inserir(conexao, novaEntrada(veiculo, admin, OITO_HORAS));
        e.setSaida(OITO_HORAS.plusHours(1)); // sem tempo, valor e admin de saída
        ViolacaoIntegridadeException ex = assertThrows(ViolacaoIntegridadeException.class,
                () -> dao.atualizar(conexao, e));
        assertEquals("ck_estadia_fechamento", ex.getRestricao());
    }
}
