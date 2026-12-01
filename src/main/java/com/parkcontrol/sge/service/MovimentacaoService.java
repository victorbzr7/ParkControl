package com.parkcontrol.sge.service;

import com.parkcontrol.sge.dao.ConfiguracaoDao;
import com.parkcontrol.sge.dao.EstadiaDao;
import com.parkcontrol.sge.dao.GerenciadorTransacao;
import com.parkcontrol.sge.dao.VeiculoDao;
import com.parkcontrol.sge.dao.ViolacaoIntegridadeException;
import com.parkcontrol.sge.model.Administrador;
import com.parkcontrol.sge.model.Configuracao;
import com.parkcontrol.sge.model.Estadia;
import com.parkcontrol.sge.model.Veiculo;
import com.parkcontrol.sge.util.ValidadorPlaca;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.sql.Connection;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.HexFormat;
import java.util.List;
import java.util.function.Supplier;

/**
 * Controle de entrada e saída de veículos (RF13-RF17, UC02 e UC03).
 *
 * <ul>
 *   <li>RN01/RNF10: a entrada exige veículo já cadastrado (com dono); nada é criado automaticamente.</li>
 *   <li>RN02: um veículo não pode ter duas entradas ativas.</li>
 *   <li>RN03: a saída só é registrada sobre uma entrada ativa.</li>
 *   <li>RN04: tempo e valor são calculados automaticamente na saída.</li>
 *   <li>RN05: todas as operações exigem administrador logado, que fica gravado na estadia.</li>
 * </ul>
 */
public class MovimentacaoService {

    static final String VEICULO_NAO_CADASTRADO = "Veículo não cadastrado";

    private static final SecureRandom RANDOM = new SecureRandom();

    private final GerenciadorTransacao transacao;
    private final VeiculoDao veiculoDao;
    private final EstadiaDao estadiaDao;
    private final ConfiguracaoDao configuracaoDao;
    private final Sessao sessao;
    private final Clock relogio;
    private final Supplier<String> geradorTicket;

    public MovimentacaoService(GerenciadorTransacao transacao, VeiculoDao veiculoDao, EstadiaDao estadiaDao,
                               ConfiguracaoDao configuracaoDao, Sessao sessao) {
        this(transacao, veiculoDao, estadiaDao, configuracaoDao, sessao, Clock.systemDefaultZone(),
                MovimentacaoService::novoTicket);
    }

    /** Construtor completo, com relógio e gerador de ticket substituíveis (usado nos testes). */
    public MovimentacaoService(GerenciadorTransacao transacao, VeiculoDao veiculoDao, EstadiaDao estadiaDao,
                               ConfiguracaoDao configuracaoDao, Sessao sessao, Clock relogio,
                               Supplier<String> geradorTicket) {
        this.transacao = transacao;
        this.veiculoDao = veiculoDao;
        this.estadiaDao = estadiaDao;
        this.configuracaoDao = configuracaoDao;
        this.sessao = sessao;
        this.relogio = relogio;
        this.geradorTicket = geradorTicket;
    }

    /**
     * Registra a entrada do veículo com a placa informada (RF13, UC02).
     *
     * @return a estadia criada, com ticket, horário de entrada e veículo/dono
     * @throws RegraNegocioException placa inválida, veículo não cadastrado, entrada
     *                               já ativa (RN02), estacionamento lotado ou sem login
     */
    public Estadia registrarEntrada(String placa) {
        Administrador admin = sessao.exigirAdministrador();
        String placaNormalizada = normalizarPlaca(placa);
        try {
            return transacao.emTransacao(c -> {
                // Bloqueia a linha de configuração: entradas simultâneas são serializadas
                // e a contagem abaixo não fica desatualizada (capacidade nunca é ultrapassada).
                Configuracao configuracao = configuracaoDao.obterComBloqueio(c);
                Veiculo veiculo = buscarVeiculo(c, placaNormalizada);
                estadiaDao.buscarAtivaPorVeiculo(c, veiculo.getId()).ifPresent(ativa -> {
                    throw new RegraNegocioException("O veículo " + veiculo.getPlaca()
                            + " já está no estacionamento (ticket " + ativa.getTicket() + ").");
                });
                if (estadiaDao.contarAtivas(c) >= configuracao.getCapacidade()) {
                    throw new RegraNegocioException("Estacionamento lotado (capacidade de "
                            + configuracao.getCapacidade() + " vagas).");
                }
                Estadia estadia = new Estadia();
                estadia.setTicket(geradorTicket.get());
                estadia.setVeiculo(veiculo);
                estadia.setEntrada(agora());
                estadia.setAdminEntradaId(admin.getId());
                return estadiaDao.inserir(c, estadia);
            });
        } catch (ViolacaoIntegridadeException e) {
            if (e.isRestricao("uk_estadia_veiculo_ativo")) {
                throw new RegraNegocioException("O veículo " + placaNormalizada + " já está no estacionamento.", e);
            }
            throw e;
        }
    }

    /**
     * Registra a saída do veículo com a placa informada (RF14, UC03).
     *
     * @throws RegraNegocioException placa inválida, veículo não cadastrado ou sem entrada ativa (RN03)
     */
    public Estadia registrarSaidaPorPlaca(String placa) {
        Administrador admin = sessao.exigirAdministrador();
        String placaNormalizada = normalizarPlaca(placa);
        return transacao.emTransacao(c -> {
            Veiculo veiculo = buscarVeiculo(c, placaNormalizada);
            Estadia estadia = estadiaDao.buscarAtivaPorVeiculo(c, veiculo.getId())
                    .orElseThrow(() -> semEntradaAtiva(veiculo.getPlaca()));
            return encerrar(c, estadia, admin);
        });
    }

    /**
     * Registra a saída de uma estadia escolhida na lista de estacionados (RF14, UC03).
     *
     * @throws RegraNegocioException se a estadia não existir ou já estiver encerrada (RN03)
     */
    public Estadia registrarSaida(long estadiaId) {
        Administrador admin = sessao.exigirAdministrador();
        return transacao.emTransacao(c -> {
            Estadia estadia = estadiaDao.buscarPorId(c, estadiaId)
                    .orElseThrow(() -> new RegraNegocioException("Estadia não encontrada."));
            if (!estadia.isAtiva()) {
                throw semEntradaAtiva(estadia.getVeiculo().getPlaca());
            }
            return encerrar(c, estadia, admin);
        });
    }

    /** Veículos estacionados agora (RF17), da entrada mais antiga para a mais recente. */
    public List<Estadia> listarEstacionados() {
        sessao.exigirAdministrador();
        return transacao.semTransacao(estadiaDao::listarAtivas);
    }

    public Ocupacao consultarOcupacao() {
        sessao.exigirAdministrador();
        return transacao.semTransacao(c ->
                new Ocupacao(configuracaoDao.obter(c).getCapacidade(), estadiaDao.contarAtivas(c)));
    }

    /** Tarifas vigentes, para a tela mostrar o valor parcial das estadias em andamento. */
    public Configuracao consultarConfiguracao() {
        sessao.exigirAdministrador();
        return transacao.semTransacao(configuracaoDao::obter);
    }

    /** Horário atual, sem frações de segundo (a coluna DATETIME guarda segundos). */
    public LocalDateTime agora() {
        return LocalDateTime.now(relogio).truncatedTo(ChronoUnit.SECONDS);
    }

    private Estadia encerrar(Connection c, Estadia estadia, Administrador admin) {
        Configuracao configuracao = configuracaoDao.obter(c);
        LocalDateTime saida = agora();
        if (saida.isBefore(estadia.getEntrada())) {
            // Relógio do computador atrasado em relação à entrada: não grava saída inválida.
            throw new RegraNegocioException("O horário atual é anterior ao da entrada. Verifique o relógio do sistema.");
        }
        int minutos = CalculadoraTarifa.minutos(estadia.getEntrada(), saida);
        BigDecimal valor = CalculadoraTarifa.valor(estadia.getEntrada(), saida, configuracao);
        if (!estadiaDao.registrarSaida(c, estadia.getId(), saida, minutos, valor, admin.getId())) {
            // Outra sessão encerrou a mesma estadia entre a leitura e a atualização.
            throw semEntradaAtiva(estadia.getVeiculo().getPlaca());
        }
        estadia.setSaida(saida);
        estadia.setTempoTotalMinutos(minutos);
        estadia.setValorCobrado(valor);
        estadia.setAdminSaidaId(admin.getId());
        return estadia;
    }

    private Veiculo buscarVeiculo(Connection c, String placa) {
        return veiculoDao.buscarPorPlaca(c, placa)
                .orElseThrow(() -> new RegraNegocioException(VEICULO_NAO_CADASTRADO));
    }

    private static String normalizarPlaca(String placa) {
        if (placa == null || placa.isBlank()) {
            throw new RegraNegocioException("Informe a placa do veículo.");
        }
        try {
            return ValidadorPlaca.normalizar(placa);
        } catch (IllegalArgumentException e) {
            throw new RegraNegocioException(e.getMessage(), e);
        }
    }

    private static RegraNegocioException semEntradaAtiva(String placa) {
        return new RegraNegocioException("Não há entrada ativa para o veículo " + placa + ".");
    }

    /** Ticket de 18 caracteres hexadecimais (72 bits aleatórios), como no MVP anterior. */
    static String novoTicket() {
        byte[] bytes = new byte[9];
        RANDOM.nextBytes(bytes);
        return HexFormat.of().withUpperCase().formatHex(bytes);
    }
}
