package com.parkcontrol.sge.dao.jdbc;

import com.parkcontrol.sge.dao.VeiculoDao;
import com.parkcontrol.sge.model.Dono;
import com.parkcontrol.sge.model.Veiculo;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class VeiculoDaoJdbc implements VeiculoDao {

    private static final String SELECT =
            "SELECT v.id, v.placa, v.modelo, v.marca, v.cor, "
            + "d.id AS dono_id, d.nome AS dono_nome, d.cpf AS dono_cpf, d.telefone AS dono_telefone, d.email AS dono_email "
            + "FROM veiculo v JOIN dono d ON d.id = v.dono_id";

    @Override
    public Veiculo inserir(Connection conexao, Veiculo v) {
        String sql = "INSERT INTO veiculo (placa, modelo, marca, cor, dono_id) VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conexao.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            preencher(ps, v);
            ps.executeUpdate();
            v.setId(JdbcUtil.idGerado(ps));
            return v;
        } catch (SQLException e) {
            throw TradutorSql.traduzir("cadastrar veículo", e);
        }
    }

    @Override
    public boolean atualizar(Connection conexao, Veiculo v) {
        String sql = "UPDATE veiculo SET placa = ?, modelo = ?, marca = ?, cor = ?, dono_id = ? WHERE id = ?";
        try (PreparedStatement ps = conexao.prepareStatement(sql)) {
            preencher(ps, v);
            ps.setLong(6, JdbcUtil.exigirId(v.getId(), "Veículo"));
            return ps.executeUpdate() == 1;
        } catch (SQLException e) {
            throw TradutorSql.traduzir("atualizar veículo", e);
        }
    }

    @Override
    public boolean excluir(Connection conexao, long id) {
        try (PreparedStatement ps = conexao.prepareStatement("DELETE FROM veiculo WHERE id = ?")) {
            ps.setLong(1, id);
            return ps.executeUpdate() == 1;
        } catch (SQLException e) {
            throw TradutorSql.traduzir("excluir veículo", e);
        }
    }

    @Override
    public Optional<Veiculo> buscarPorId(Connection conexao, long id) {
        try (PreparedStatement ps = conexao.prepareStatement(SELECT + " WHERE v.id = ?")) {
            ps.setLong(1, id);
            return buscarUm(ps);
        } catch (SQLException e) {
            throw TradutorSql.traduzir("buscar veículo", e);
        }
    }

    @Override
    public Optional<Veiculo> buscarPorPlaca(Connection conexao, String placa) {
        try (PreparedStatement ps = conexao.prepareStatement(SELECT + " WHERE v.placa = ?")) {
            ps.setString(1, placa);
            return buscarUm(ps);
        } catch (SQLException e) {
            throw TradutorSql.traduzir("buscar veículo por placa", e);
        }
    }

    @Override
    public List<Veiculo> listarPorDono(Connection conexao, long donoId) {
        try (PreparedStatement ps = conexao.prepareStatement(SELECT + " WHERE v.dono_id = ? ORDER BY v.placa")) {
            ps.setLong(1, donoId);
            return listar(ps);
        } catch (SQLException e) {
            throw TradutorSql.traduzir("listar veículos do dono", e);
        }
    }

    @Override
    public List<Veiculo> listarTodos(Connection conexao) {
        try (PreparedStatement ps = conexao.prepareStatement(SELECT + " ORDER BY v.placa")) {
            return listar(ps);
        } catch (SQLException e) {
            throw TradutorSql.traduzir("listar veículos", e);
        }
    }

    private static void preencher(PreparedStatement ps, Veiculo v) throws SQLException {
        if (v.getDono() == null || v.getDono().getId() == null) {
            throw new IllegalArgumentException("Veículo sem dono (RN01).");
        }
        ps.setString(1, v.getPlaca());
        ps.setString(2, v.getModelo());
        ps.setString(3, v.getMarca());
        ps.setString(4, v.getCor());
        ps.setLong(5, v.getDono().getId());
    }

    private static Optional<Veiculo> buscarUm(PreparedStatement ps) throws SQLException {
        try (ResultSet rs = ps.executeQuery()) {
            return rs.next() ? Optional.of(mapear(rs)) : Optional.empty();
        }
    }

    private static List<Veiculo> listar(PreparedStatement ps) throws SQLException {
        try (ResultSet rs = ps.executeQuery()) {
            List<Veiculo> lista = new ArrayList<>();
            while (rs.next()) {
                lista.add(mapear(rs));
            }
            return lista;
        }
    }

    private static Veiculo mapear(ResultSet rs) throws SQLException {
        Dono dono = new Dono(rs.getLong("dono_id"), rs.getString("dono_nome"), rs.getString("dono_cpf"),
                rs.getString("dono_telefone"), rs.getString("dono_email"));
        return new Veiculo(rs.getLong("id"), rs.getString("placa"), rs.getString("modelo"),
                rs.getString("marca"), rs.getString("cor"), dono);
    }
}
