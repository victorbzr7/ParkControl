package com.parkcontrol.sge.service;

import com.parkcontrol.sge.model.Administrador;
import com.parkcontrol.sge.model.Dono;
import com.parkcontrol.sge.model.Estadia;
import com.parkcontrol.sge.model.Veiculo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Regras de entrada e saída com DAOs em memória (sem MySQL). */
class MovimentacaoServiceTest {

    private static final LocalDateTime INICIO = LocalDateTime.of(2026, 12, 1, 8, 0, 0);

    private Fakes.TransacaoFake transacao;
    private Fakes.VeiculoDaoFake veiculoDao;
    private Fakes.EstadiaDaoFake estadiaDao;
    private Fakes.ConfiguracaoDaoFake configuracaoDao;
    private Fakes.RelogioFake relogio;
    private Sessao sessao;
    private MovimentacaoService service;
    private Administrador admin;

    @BeforeEach
    void preparar() {
        transacao = new Fakes.TransacaoFake();
        veiculoDao = new Fakes.VeiculoDaoFake();
        estadiaDao = new Fakes.EstadiaDaoFake();
        configuracaoDao = new Fakes.ConfiguracaoDaoFake(); // capacidade 2, R$ 10 + R$ 5
        relogio = new Fakes.RelogioFake(INICIO);
        sessao = new Sessao();
        AtomicInteger tickets = new AtomicInteger();
        service = new MovimentacaoService(transacao, veiculoDao, estadiaDao, configuracaoDao, sessao, relogio,
                () -> String.format("TICKET%012d", tickets.incrementAndGet()));

        Dono dono = new Dono(1L, "Ana Exemplo", "52998224725", null, null);
        veiculoDao.inserir(null, new Veiculo(null, "TST1A11", "Onix", "Chevrolet", "Prata", dono));
        veiculoDao.inserir(null, new Veiculo(null, "TST2B22", "HB20", "Hyundai", "Branco", dono));
        veiculoDao.inserir(null, new Veiculo(null, "TST3333", "Gol", "Volkswagen", "Preto", dono));

        admin = new Administrador(7L, "Maria Admin", "52998224725", "m@example.com", "maria", null);
        sessao.iniciar(admin);
    }

    // ---------------- entrada ----------------

    @Test
    void registraEntradaComTicketHorarioEAdmin() {
        Estadia e = service.registrarEntrada("tst-1a11");

        assertNotNull(e.getId());
        assertEquals("TICKET000000000001", e.getTicket());
        assertEquals("TST1A11", e.getVeiculo().getPlaca());
        assertEquals(INICIO, e.getEntrada());
        assertEquals(7L, e.getAdminEntradaId());
        assertTrue(e.isAtiva());
        assertEquals(1, configuracaoDao.leiturasComBloqueio, "a entrada deve bloquear a configuração");
        assertEquals(1, transacao.transacoes);
    }

    @Test
    void entradaDescartaFracoesDeSegundo() {
        Fakes.RelogioFake comNanos = new Fakes.RelogioFake(INICIO.plusNanos(700_000_000));
        MovimentacaoService s = new MovimentacaoService(transacao, veiculoDao, estadiaDao, configuracaoDao, sessao,
                comNanos, () -> "T1");
        assertEquals(INICIO, s.registrarEntrada("TST1A11").getEntrada());
    }

    @Test
    void placaNaoCadastradaNaoCriaNada() {
        RegraNegocioException ex = assertThrows(RegraNegocioException.class,
                () -> service.registrarEntrada("ZZZ9Z99"));
        assertEquals("Veículo não cadastrado", ex.getMessage());
        assertEquals(3, veiculoDao.dados.size(), "não pode cadastrar veículo automaticamente (RN01)");
        assertTrue(estadiaDao.dados.isEmpty());
    }

    @Test
    void placaInvalidaOuVazia() {
        assertEquals("Informe a placa do veículo.",
                assertThrows(RegraNegocioException.class, () -> service.registrarEntrada("  ")).getMessage());
        assertTrue(assertThrows(RegraNegocioException.class, () -> service.registrarEntrada("XYZ12"))
                .getMessage().startsWith("Placa inválida"));
    }

    @Test
    void rn02NaoPermiteSegundaEntradaAtiva() {
        Estadia primeira = service.registrarEntrada("TST1A11");
        RegraNegocioException ex = assertThrows(RegraNegocioException.class,
                () -> service.registrarEntrada("TST1A11"));
        assertTrue(ex.getMessage().contains("já está no estacionamento"));
        assertTrue(ex.getMessage().contains(primeira.getTicket()));
        assertEquals(1, estadiaDao.dados.size());
    }

    @Test
    void naoPermiteEntradaComEstacionamentoLotado() {
        service.registrarEntrada("TST1A11");
        service.registrarEntrada("TST2B22");
        RegraNegocioException ex = assertThrows(RegraNegocioException.class,
                () -> service.registrarEntrada("TST3333"));
        assertTrue(ex.getMessage().startsWith("Estacionamento lotado"));

        service.registrarSaidaPorPlaca("TST1A11");
        assertEquals("TST3333", service.registrarEntrada("TST3333").getVeiculo().getPlaca());
    }

    // ---------------- saída ----------------

    @Test
    void registraSaidaCalculandoTempoEValor() {
        service.registrarEntrada("TST1A11");
        relogio.avancarSegundos(2 * 3600 + 5 * 60); // 2 h 05 min

        Estadia e = service.registrarSaidaPorPlaca("TST1A11");

        assertFalse(e.isAtiva());
        assertEquals(INICIO.plusMinutes(125), e.getSaida());
        assertEquals(125, e.getTempoTotalMinutos());
        assertEquals(new BigDecimal("20.00"), e.getValorCobrado()); // 3 horas iniciadas
        assertEquals(7L, e.getAdminSaidaId());

        Estadia gravada = estadiaDao.dados.get(e.getId());
        assertEquals(125, gravada.getTempoTotalMinutos());
        assertEquals(new BigDecimal("20.00"), gravada.getValorCobrado());
    }

    @Test
    void saidaPeloIdDaEstadia() {
        Estadia entrada = service.registrarEntrada("TST2B22");
        relogio.avancarSegundos(1800);
        Estadia saida = service.registrarSaida(entrada.getId());
        assertEquals(30, saida.getTempoTotalMinutos());
        assertEquals(new BigDecimal("10.00"), saida.getValorCobrado());
    }

    @Test
    void rn03SaidaSemEntradaAtiva() {
        RegraNegocioException ex = assertThrows(RegraNegocioException.class,
                () -> service.registrarSaidaPorPlaca("TST1A11"));
        assertEquals("Não há entrada ativa para o veículo TST1A11.", ex.getMessage());

        assertEquals("Veículo não cadastrado",
                assertThrows(RegraNegocioException.class, () -> service.registrarSaidaPorPlaca("ZZZ9Z99")).getMessage());
        assertEquals("Estadia não encontrada.",
                assertThrows(RegraNegocioException.class, () -> service.registrarSaida(999)).getMessage());
    }

    @Test
    void rn03NaoRegistraSaidaDuasVezes() {
        Estadia entrada = service.registrarEntrada("TST1A11");
        service.registrarSaida(entrada.getId());
        assertThrows(RegraNegocioException.class, () -> service.registrarSaida(entrada.getId()));
        assertThrows(RegraNegocioException.class, () -> service.registrarSaidaPorPlaca("TST1A11"));
    }

    @Test
    void saidaEncerradaPorOutraSessaoNoMeioDoCaminho() {
        Estadia entrada = service.registrarEntrada("TST1A11");
        estadiaDao.simularSaidaConcorrente = true;
        assertThrows(RegraNegocioException.class, () -> service.registrarSaida(entrada.getId()));
    }

    @Test
    void relogioAtrasadoNaoGeraSaidaAntesDaEntrada() {
        Estadia entrada = service.registrarEntrada("TST1A11");
        relogio.voltarSegundos(60);
        RegraNegocioException ex = assertThrows(RegraNegocioException.class,
                () -> service.registrarSaida(entrada.getId()));
        assertTrue(ex.getMessage().contains("relógio"));
        assertTrue(estadiaDao.dados.get(entrada.getId()).isAtiva());
    }

    @Test
    void permiteNovaEntradaDepoisDaSaida() {
        service.registrarEntrada("TST1A11");
        service.registrarSaidaPorPlaca("TST1A11");
        relogio.avancarSegundos(60);
        Estadia segunda = service.registrarEntrada("TST1A11");
        assertTrue(segunda.isAtiva());
        assertEquals(2, estadiaDao.dados.size());
    }

    // ---------------- lista e ocupação ----------------

    @Test
    void listaEstacionadosEOcupacao() {
        service.registrarEntrada("TST2B22");
        relogio.avancarSegundos(60);
        service.registrarEntrada("TST1A11");

        List<String> placas = service.listarEstacionados().stream().map(e -> e.getVeiculo().getPlaca()).toList();
        assertEquals(List.of("TST2B22", "TST1A11"), placas);

        Ocupacao o = service.consultarOcupacao();
        assertEquals(2, o.getCapacidade());
        assertEquals(2, o.getOcupadas());
        assertEquals(0, o.getLivres());
        assertTrue(o.isLotado());
        assertEquals(new BigDecimal("10.00"), service.consultarConfiguracao().getTarifaPrimeiraHora());
    }

    // ---------------- RN05 ----------------

    @Test
    void rn05TudoExigeAdministradorLogado() {
        Estadia entrada = service.registrarEntrada("TST1A11");
        sessao.encerrar();

        assertThrows(RegraNegocioException.class, () -> service.registrarEntrada("TST2B22"));
        assertThrows(RegraNegocioException.class, () -> service.registrarSaidaPorPlaca("TST1A11"));
        assertThrows(RegraNegocioException.class, () -> service.registrarSaida(entrada.getId()));
        assertThrows(RegraNegocioException.class, service::listarEstacionados);
        assertThrows(RegraNegocioException.class, service::consultarOcupacao);
        assertTrue(estadiaDao.dados.get(entrada.getId()).isAtiva());
    }

    @Test
    void ticketPadraoTem18CaracteresHexadecimais() {
        String t = MovimentacaoService.novoTicket();
        assertTrue(t.matches("[0-9A-F]{18}"), t);
    }
}
