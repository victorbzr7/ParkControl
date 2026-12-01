package com.parkcontrol.sge.service;

import com.parkcontrol.sge.dao.GerenciadorTransacao;
import com.parkcontrol.sge.dao.jdbc.AdministradorDaoJdbc;
import com.parkcontrol.sge.dao.jdbc.BancoTesteBase;
import com.parkcontrol.sge.dao.jdbc.ConfiguracaoDaoJdbc;
import com.parkcontrol.sge.dao.jdbc.EstadiaDaoJdbc;
import com.parkcontrol.sge.dao.jdbc.GerenciadorTransacaoJdbc;
import com.parkcontrol.sge.dao.jdbc.VeiculoDaoJdbc;
import com.parkcontrol.sge.model.Administrador;
import com.parkcontrol.sge.model.Configuracao;
import com.parkcontrol.sge.model.Estadia;
import com.parkcontrol.sge.model.Veiculo;
import com.parkcontrol.sge.util.HashSenha;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Login, entrada e saída de ponta a ponta no MySQL (banco sge_test). */
class MovimentacaoServiceIntegracaoTest extends BancoTesteBase {

    private static final LocalDateTime INICIO = LocalDateTime.of(2026, 12, 1, 8, 0, 0);

    private final EstadiaDaoJdbc estadiaDao = new EstadiaDaoJdbc();
    private GerenciadorTransacao transacao;
    private Sessao sessao;
    private Fakes.RelogioFake relogio;
    private MovimentacaoService service;
    private Administrador admin;

    @BeforeEach
    void preparar() {
        transacao = new GerenciadorTransacaoJdbc(fabrica);
        sessao = new Sessao();
        relogio = new Fakes.RelogioFake(INICIO);
        service = novoService(sessao);

        Administrador a = novoAdministrador();
        a.setSenhaHash(HashSenha.gerar("senha-teste".toCharArray()));
        admin = new AdministradorDaoJdbc().inserir(conexao, a);
        new AutenticacaoService(transacao, new AdministradorDaoJdbc(), sessao)
                .entrar(admin.getLogin(), "senha-teste".toCharArray());
    }

    private MovimentacaoService novoService(Sessao s) {
        return new MovimentacaoService(transacao, new VeiculoDaoJdbc(), estadiaDao, new ConfiguracaoDaoJdbc(), s,
                relogio, MovimentacaoService::novoTicket);
    }

    @Test
    void entradaESaidaGravamTudoNoBanco() {
        Veiculo v = veiculoSalvo();
        Estadia entrada = service.registrarEntrada(v.getPlaca().toLowerCase());

        Estadia gravada = estadiaDao.buscarPorId(conexao, entrada.getId()).orElseThrow();
        assertTrue(gravada.isAtiva());
        assertEquals(INICIO, gravada.getEntrada());
        assertEquals(admin.getId(), gravada.getAdminEntradaId());
        assertEquals(1, service.listarEstacionados().size());

        relogio.avancarSegundos(3 * 3600 + 1);
        service.registrarSaidaPorPlaca(v.getPlaca());

        gravada = estadiaDao.buscarPorId(conexao, entrada.getId()).orElseThrow();
        assertFalse(gravada.isAtiva());
        assertEquals(180, gravada.getTempoTotalMinutos());
        assertEquals(new BigDecimal("25.00"), gravada.getValorCobrado()); // 4 horas iniciadas
        assertEquals(admin.getId(), gravada.getAdminSaidaId());
        assertTrue(service.listarEstacionados().isEmpty());
    }

    @Test
    void placaSemCadastroNaoCriaVeiculoNemEstadia() {
        RegraNegocioException ex = assertThrows(RegraNegocioException.class, () -> service.registrarEntrada("ZZZ9Z99"));
        assertEquals("Veículo não cadastrado", ex.getMessage());
        assertTrue(new VeiculoDaoJdbc().listarTodos(conexao).isEmpty());
        assertTrue(estadiaDao.listarTodos(conexao).isEmpty());
    }

    @Test
    void entradasSimultaneasNaoUltrapassamACapacidade() throws Exception {
        new ConfiguracaoDaoJdbc().atualizar(conexao, new Configuracao(1, BigDecimal.TEN, BigDecimal.ONE));
        List<String> placas = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            placas.add(veiculoSalvo().getPlaca());
        }

        CountDownLatch largada = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(placas.size());
        try {
            List<Future<Estadia>> resultados = new ArrayList<>();
            for (String placa : placas) {
                Callable<Estadia> tarefa = () -> {
                    largada.await();
                    return service.registrarEntrada(placa);
                };
                resultados.add(pool.submit(tarefa));
            }
            largada.countDown();

            int sucesso = 0;
            int lotado = 0;
            for (Future<Estadia> f : resultados) {
                try {
                    f.get(30, TimeUnit.SECONDS);
                    sucesso++;
                } catch (ExecutionException e) {
                    RegraNegocioException r = assertInstanceOf(RegraNegocioException.class, e.getCause());
                    assertTrue(r.getMessage().startsWith("Estacionamento lotado"), r.getMessage());
                    lotado++;
                }
            }
            assertEquals(1, sucesso);
            assertEquals(3, lotado);
            assertEquals(1, estadiaDao.contarAtivas(conexao));
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void autenticacaoContraOBanco() {
        Sessao outra = new Sessao();
        AutenticacaoService auth = new AutenticacaoService(transacao, new AdministradorDaoJdbc(), outra);
        assertThrows(RegraNegocioException.class, () -> auth.entrar(admin.getLogin(), "errada".toCharArray()));
        assertFalse(outra.isAutenticado());
        assertEquals(admin.getId(), auth.entrar(admin.getLogin(), "senha-teste".toCharArray()).getId());
    }
}
