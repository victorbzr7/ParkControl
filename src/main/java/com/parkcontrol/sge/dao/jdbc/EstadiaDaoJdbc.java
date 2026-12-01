package com.parkcontrol.sge.dao.jdbc;

import com.parkcontrol.sge.dao.EstadiaDao;
import com.parkcontrol.sge.model.Dono;
import com.parkcontrol.sge.model.Estadia;
import com.parkcontrol.sge.model.Veiculo;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class EstadiaDaoJdbc implements EstadiaDao {

    private static final String SELECT =
            "SELECT e.id, e.ticket, e.entrada, e.saida, e.tempo_total_min, e.valor_cobrado, "
            + "e.admin_entrada_id, e.admin_saida_id, "
            + "v.id AS v_id, v.placa AS v_placa, v.modelo AS v_modelo, v.marca AS v_marca, v.cor AS v_cor, "
            + "d.id AS d_id, d.nome AS d_nome, d.cpf AS d_cpf, d.telefone AS d_telefone, d.email AS d_email "
            + "FROM estadia e "
            + "JOIN veiculo v ON v.id = e.veiculo_id "
            + "JOIN dono d ON d.id = v.dono_id";

    @Override
    public Estadia inserir(Connection conexao, Estadia e) {
        String sql = "INSERT INTO estadia (ticket, veiculo_id, entrada, saida, tempo_total_min, valor_cobrado, "
                + "admin_entrada_id, admin_saida_id) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conexao.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            preencher(ps, e);
            ps.executeUpdate();
            e.setId(JdbcUtil.idGerado(ps));
            return e;
        } catch (SQLException ex) {
            throw TradutorSql.traduzir("registrar entrada", ex);
        }
    }

    @Override
    public boolean atualizar(Connection conexao, Estadia e) {
        String sql = "UPDATE estadia SET ticket = ?, veiculo_id = ?, entrada = ?, saida = ?, tempo_total_min = ?, "
                + "valor_cobrado = ?, admin_entrada_id = ?, admin_saida_id = ? WHERE id = ?";
        try (PreparedStatement ps = conexao.prepareStatement(sql)) {
            preencher(ps, e);
            ps.setLong(9, JdbcUtil.exigirId(e.getId(), "Estadia"));
            return ps.executeUpdate() == 1;
        } catch (SQLException ex) {
            throw TradutorSql.traduzir("atualizar estadia", ex);
        }
    }

    @Override
    public boolean registrarSaida(Connection conexao, long estadiaId, LocalDateTime saida,
                                  int tempoTotalMinutos, BigDecimal valorCobrado, long adminSaidaId) {
        String sql = "UPDATE estadia SET saida = ?, tempo_total_min = ?, valor_cobrado = ?, admin_saida_id = ? "
                + "WHERE id = ? AND saida IS NULL";
        try (PreparedStatement ps = conexao.prepareStatement(sql)) {
            ps.setObject(1, saida);
            ps.setInt(2, tempoTotalMinutos);
            ps.setBigDecimal(3, valorCobrado);
            ps.setLong(4, adminSaidaId);
            ps.setLong(5, estadiaId);
            return ps.executeUpdate() == 1;
        } catch (SQLException ex) {
            throw TradutorSql.traduzir("registrar saída", ex);
        }
    }

    @Override
    public boolean excluir(Connection conexao, long id) {
        try (PreparedStatement ps = conexao.prepareStatement("DELETE FROM estadia WHERE id = ?")) {
            ps.setLong(1, id);
            return ps.executeUpdate() == 1;
        } catch (SQLException ex) {
            throw TradutorSql.traduzir("excluir estadia", ex);
        }
    }

    @Override
    public Optional<Estadia> buscarPorId(Connection conexao, long id) {
        try (PreparedStatement ps = conexao.prepareStatement(SELECT + " WHERE e.id = ?")) {
            ps.setLong(1, id);
            return buscarUm(ps);
        } catch (SQLException ex) {
            throw TradutorSql.traduzir("buscar estadia", ex);
        }
    }

    @Override
    public Optional<Estadia> buscarPorTicket(Connection conexao, String ticket) {
        try (PreparedStatement ps = conexao.prepareStatement(SELECT + " WHERE e.ticket = ?")) {
            ps.setString(1, ticket);
            return buscarUm(ps);
        } catch (SQLException ex) {
            throw TradutorSql.traduzir("buscar estadia por ticket", ex);
        }
    }

    @Override
    public Optional<Estadia> buscarAtivaPorVeiculo(Connection conexao, long veiculoId) {
        try (PreparedStatement ps = conexao.prepareStatement(SELECT + " WHERE e.veiculo_id = ? AND e.saida IS NULL")) {
            ps.setLong(1, veiculoId);
            return buscarUm(ps);
        } catch (SQLException ex) {
            throw TradutorSql.traduzir("buscar estadia ativa do veículo", ex);
        }
    }

    @Override
    public List<Estadia> listarAtivas(Connection conexao) {
        try (PreparedStatement ps = conexao.prepareStatement(SELECT + " WHERE e.saida IS NULL ORDER BY e.entrada, e.id")) {
            return listar(ps);
        } catch (SQLException ex) {
            throw TradutorSql.traduzir("listar veículos estacionados", ex);
        }
    }

    @Override
    public int contarAtivas(Connection conexao) {
        try (PreparedStatement ps = conexao.prepareStatement("SELECT COUNT(*) FROM estadia WHERE saida IS NULL");
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getInt(1);
        } catch (SQLException ex) {
            throw TradutorSql.traduzir("contar veículos estacionados", ex);
        }
    }

    @Override
    public List<Estadia> listarTodos(Connection conexao) {
        try (PreparedStatement ps = conexao.prepareStatement(SELECT + " ORDER BY e.entrada DESC, e.id DESC")) {
            return listar(ps);
        } catch (SQLException ex) {
            throw TradutorSql.traduzir("listar estadias", ex);
        }
    }

    private static void preencher(PreparedStatement ps, Estadia e) throws SQLException {
        if (e.getVeiculo() == null || e.getVeiculo().getId() == null) {
            throw new IllegalArgumentException("Estadia sem veículo.");
        }
        ps.setString(1, e.getTicket());
        ps.setLong(2, e.getVeiculo().getId());
        ps.setObject(3, e.getEntrada());
        ps.setObject(4, e.getSaida());
        JdbcUtil.setIntOuNulo(ps, 5, e.getTempoTotalMinutos());
        ps.setBigDecimal(6, e.getValorCobrado());
        JdbcUtil.setLongOuNulo(ps, 7, e.getAdminEntradaId());
        JdbcUtil.setLongOuNulo(ps, 8, e.getAdminSaidaId());
    }

    private static Optional<Estadia> buscarUm(PreparedStatement ps) throws SQLException {
        try (ResultSet rs = ps.executeQuery()) {
            return rs.next() ? Optional.of(mapear(rs)) : Optional.empty();
        }
    }

    private static List<Estadia> listar(PreparedStatement ps) throws SQLException {
        try (ResultSet rs = ps.executeQuery()) {
            List<Estadia> lista = new ArrayList<>();
            while (rs.next()) {
                lista.add(mapear(rs));
            }
            return lista;
        }
    }

    private static Estadia mapear(ResultSet rs) throws SQLException {
        Dono dono = new Dono(rs.getLong("d_id"), rs.getString("d_nome"), rs.getString("d_cpf"),
                rs.getString("d_telefone"), rs.getString("d_email"));
        Veiculo veiculo = new Veiculo(rs.getLong("v_id"), rs.getString("v_placa"), rs.getString("v_modelo"),
                rs.getString("v_marca"), rs.getString("v_cor"), dono);
        Estadia e = new Estadia();
        e.setId(rs.getLong("id"));
        e.setTicket(rs.getString("ticket"));
        e.setVeiculo(veiculo);
        e.setEntrada(JdbcUtil.getDataHora(rs, "entrada"));
        e.setSaida(JdbcUtil.getDataHora(rs, "saida"));
        e.setTempoTotalMinutos(JdbcUtil.getIntOuNulo(rs, "tempo_total_min"));
        e.setValorCobrado(rs.getBigDecimal("valor_cobrado"));
        e.setAdminEntradaId(JdbcUtil.getLongOuNulo(rs, "admin_entrada_id"));
        e.setAdminSaidaId(JdbcUtil.getLongOuNulo(rs, "admin_saida_id"));
        return e;
    }
}
