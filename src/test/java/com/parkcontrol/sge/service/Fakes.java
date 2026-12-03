package com.parkcontrol.sge.service;

import com.parkcontrol.sge.dao.AdministradorDao;
import com.parkcontrol.sge.dao.ConfiguracaoDao;
import com.parkcontrol.sge.dao.EstadiaDao;
import com.parkcontrol.sge.dao.GerenciadorTransacao;
import com.parkcontrol.sge.dao.TrabalhoBanco;
import com.parkcontrol.sge.dao.VeiculoDao;
import com.parkcontrol.sge.dao.ViolacaoIntegridadeException;
import com.parkcontrol.sge.model.Administrador;
import com.parkcontrol.sge.model.Configuracao;
import com.parkcontrol.sge.model.Estadia;
import com.parkcontrol.sge.model.Veiculo;

import java.math.BigDecimal;
import java.sql.Connection;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Implementações em memória das interfaces de persistência, para testar os services sem MySQL. */
final class Fakes {

    private Fakes() {
    }

    /** Executa o trabalho sem conexão real; conta as transações abertas. */
    static final class TransacaoFake implements GerenciadorTransacao {
        int transacoes;

        @Override
        public <T> T emTransacao(TrabalhoBanco<T> trabalho) {
            transacoes++;
            return trabalho.executar(null);
        }

        @Override
        public <T> T semTransacao(TrabalhoBanco<T> trabalho) {
            return trabalho.executar(null);
        }
    }

    /** Relógio que o teste pode avançar. */
    static final class RelogioFake extends Clock {
        private Instant agora;

        RelogioFake(LocalDateTime inicio) {
            this.agora = inicio.toInstant(ZoneOffset.UTC);
        }

        void avancarSegundos(long segundos) {
            agora = agora.plusSeconds(segundos);
        }

        void voltarSegundos(long segundos) {
            agora = agora.minusSeconds(segundos);
        }

        @Override public ZoneId getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(ZoneId zone) { return this; }
        @Override public Instant instant() { return agora; }
    }

    static final class AdministradorDaoFake implements AdministradorDao {
        final Map<Long, Administrador> dados = new LinkedHashMap<>();
        ViolacaoIntegridadeException violacaoNaInsercao;
        ViolacaoIntegridadeException violacaoNaAtualizacao;
        private long proximoId = 1;

        @Override
        public Administrador inserir(Connection c, Administrador a) {
            if (violacaoNaInsercao != null) {
                throw violacaoNaInsercao;
            }
            a.setId(proximoId++);
            dados.put(a.getId(), a);
            return a;
        }

        @Override
        public Optional<Administrador> buscarPorLogin(Connection c, String login) {
            return dados.values().stream()
                    .filter(a -> a.getLogin().equals(login))
                    .findFirst();
        }

        @Override
        public Optional<Administrador> buscarPorCpf(Connection c, String cpf) {
            return dados.values().stream()
                    .filter(a -> a.getCpf().equals(cpf))
                    .findFirst();
        }

        @Override
        public Optional<Administrador> buscarPorId(Connection c, long id) {
            return Optional.ofNullable(dados.get(id));
        }

        @Override
        public boolean atualizarSenha(Connection c, long id, String h) {
            Administrador admin = dados.get(id);

            if (admin == null) {
                return false;
            }

            admin.setSenhaHash(h);
            return true;
        }

        @Override
        public boolean atualizar(Connection c, Administrador a) {
            if (violacaoNaAtualizacao != null) {
                throw violacaoNaAtualizacao;
            }
            if (!dados.containsKey(a.getId())) {
                return false;
            }

            dados.put(a.getId(), a);
            return true;
        }

        @Override
        public boolean excluir(Connection c, long id) {
            return dados.remove(id) != null;
        }

        @Override
        public List<Administrador> listarTodos(Connection c) {
            return new ArrayList<>(dados.values());
        }
    }

    static final class VeiculoDaoFake implements VeiculoDao {
        final Map<Long, Veiculo> dados = new LinkedHashMap<>();
        private long proximoId = 1;

        @Override
        public Veiculo inserir(Connection c, Veiculo v) {
            v.setId(proximoId++);
            dados.put(v.getId(), v);
            return v;
        }

        @Override
        public Optional<Veiculo> buscarPorPlaca(Connection c, String placa) {
            return dados.values().stream().filter(v -> v.getPlaca().equals(placa)).findFirst();
        }

        @Override public Optional<Veiculo> buscarPorId(Connection c, long id) { return Optional.ofNullable(dados.get(id)); }
        @Override public List<Veiculo> listarPorDono(Connection c, long donoId) { throw naoUsado(); }
        @Override public boolean atualizar(Connection c, Veiculo v) { throw naoUsado(); }
        @Override public boolean excluir(Connection c, long id) { throw naoUsado(); }
        @Override public List<Veiculo> listarTodos(Connection c) { return new ArrayList<>(dados.values()); }
    }

    static final class EstadiaDaoFake implements EstadiaDao {
        final Map<Long, Estadia> dados = new LinkedHashMap<>();
        private long proximoId = 1;
        /** Simula outra sessão encerrando a estadia antes deste UPDATE. */
        boolean simularSaidaConcorrente;

        @Override
        public Estadia inserir(Connection c, Estadia e) {
            e.setId(proximoId++);
            dados.put(e.getId(), copia(e));
            return e;
        }

        @Override
        public Optional<Estadia> buscarPorId(Connection c, long id) {
            return Optional.ofNullable(dados.get(id)).map(Fakes::copia);
        }

        @Override
        public Optional<Estadia> buscarAtivaPorVeiculo(Connection c, long veiculoId) {
            return dados.values().stream()
                    .filter(e -> e.isAtiva() && e.getVeiculo().getId() == veiculoId)
                    .findFirst().map(Fakes::copia);
        }

        @Override
        public List<Estadia> listarAtivas(Connection c) {
            return dados.values().stream().filter(Estadia::isAtiva)
                    .sorted(Comparator.comparing(Estadia::getEntrada)).map(Fakes::copia).toList();
        }

        @Override
        public int contarAtivas(Connection c) {
            return (int) dados.values().stream().filter(Estadia::isAtiva).count();
        }

        @Override
        public boolean registrarSaida(Connection c, long id, LocalDateTime saida, int minutos, BigDecimal valor,
                                      long adminSaidaId) {
            Estadia e = dados.get(id);
            if (e == null || !e.isAtiva() || simularSaidaConcorrente) {
                return false;
            }
            e.setSaida(saida);
            e.setTempoTotalMinutos(minutos);
            e.setValorCobrado(valor);
            e.setAdminSaidaId(adminSaidaId);
            return true;
        }

        @Override public Optional<Estadia> buscarPorTicket(Connection c, String t) { throw naoUsado(); }
        @Override public boolean atualizar(Connection c, Estadia e) { throw naoUsado(); }
        @Override public boolean excluir(Connection c, long id) { throw naoUsado(); }
        @Override public List<Estadia> listarTodos(Connection c) { return new ArrayList<>(dados.values()); }
    }

    static final class ConfiguracaoDaoFake implements ConfiguracaoDao {
        Configuracao configuracao = new Configuracao(2, new BigDecimal("10.00"), new BigDecimal("5.00"));
        int leiturasComBloqueio;

        @Override public Configuracao obter(Connection c) { return configuracao; }

        @Override
        public Configuracao obterComBloqueio(Connection c) {
            leiturasComBloqueio++;
            return configuracao;
        }

        @Override public void atualizar(Connection c, Configuracao nova) { configuracao = nova; }
    }

    private static Estadia copia(Estadia o) {
        Estadia e = new Estadia();
        e.setId(o.getId());
        e.setTicket(o.getTicket());
        e.setVeiculo(o.getVeiculo());
        e.setEntrada(o.getEntrada());
        e.setSaida(o.getSaida());
        e.setTempoTotalMinutos(o.getTempoTotalMinutos());
        e.setValorCobrado(o.getValorCobrado());
        e.setAdminEntradaId(o.getAdminEntradaId());
        e.setAdminSaidaId(o.getAdminSaidaId());
        return e;
    }

    private static UnsupportedOperationException naoUsado() {
        return new UnsupportedOperationException("não usado nos testes de service");
    }
}
