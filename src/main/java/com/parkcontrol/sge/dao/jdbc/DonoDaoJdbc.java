package com.parkcontrol.sge.dao.jdbc;

import com.parkcontrol.sge.dao.DonoDao;
import com.parkcontrol.sge.model.Dono;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class DonoDaoJdbc implements DonoDao {

    private static final String SELECT = "SELECT id, nome, cpf, telefone, email FROM dono";

    @Override
    public Dono inserir(Connection conexao, Dono d) {
        String sql = "INSERT INTO dono (nome, cpf, telefone, email) VALUES (?, ?, ?, ?)";
        try (PreparedStatement ps = conexao.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            preencher(ps, d);
            ps.executeUpdate();
            d.setId(JdbcUtil.idGerado(ps));
            return d;
        } catch (SQLException e) {
            throw TradutorSql.traduzir("cadastrar dono", e);
        }
    }

    @Override
    public boolean atualizar(Connection conexao, Dono d) {
        String sql = "UPDATE dono SET nome = ?, cpf = ?, telefone = ?, email = ? WHERE id = ?";
        try (PreparedStatement ps = conexao.prepareStatement(sql)) {
            preencher(ps, d);
            ps.setLong(5, JdbcUtil.exigirId(d.getId(), "Dono"));
            return ps.executeUpdate() == 1;
        } catch (SQLException e) {
            throw TradutorSql.traduzir("atualizar dono", e);
        }
    }

    @Override
    public boolean excluir(Connection conexao, long id) {
        try (PreparedStatement ps = conexao.prepareStatement("DELETE FROM dono WHERE id = ?")) {
            ps.setLong(1, id);
            return ps.executeUpdate() == 1;
        } catch (SQLException e) {
            throw TradutorSql.traduzir("excluir dono", e);
        }
    }

    @Override
    public Optional<Dono> buscarPorId(Connection conexao, long id) {
        try (PreparedStatement ps = conexao.prepareStatement(SELECT + " WHERE id = ?")) {
            ps.setLong(1, id);
            return buscarUm(ps);
        } catch (SQLException e) {
            throw TradutorSql.traduzir("buscar dono", e);
        }
    }

    @Override
    public Optional<Dono> buscarPorCpf(Connection conexao, String cpf) {
        try (PreparedStatement ps = conexao.prepareStatement(SELECT + " WHERE cpf = ?")) {
            ps.setString(1, cpf);
            return buscarUm(ps);
        } catch (SQLException e) {
            throw TradutorSql.traduzir("buscar dono por CPF", e);
        }
    }

    @Override
    public List<Dono> listarTodos(Connection conexao) {
        try (PreparedStatement ps = conexao.prepareStatement(SELECT + " ORDER BY nome");
             ResultSet rs = ps.executeQuery()) {
            List<Dono> lista = new ArrayList<>();
            while (rs.next()) {
                lista.add(mapear(rs));
            }
            return lista;
        } catch (SQLException e) {
            throw TradutorSql.traduzir("listar donos", e);
        }
    }

    private static void preencher(PreparedStatement ps, Dono d) throws SQLException {
        ps.setString(1, d.getNome());
        ps.setString(2, d.getCpf());
        JdbcUtil.setTextoOuNulo(ps, 3, d.getTelefone());
        JdbcUtil.setTextoOuNulo(ps, 4, d.getEmail());
    }

    private static Optional<Dono> buscarUm(PreparedStatement ps) throws SQLException {
        try (ResultSet rs = ps.executeQuery()) {
            return rs.next() ? Optional.of(mapear(rs)) : Optional.empty();
        }
    }

    private static Dono mapear(ResultSet rs) throws SQLException {
        return new Dono(rs.getLong("id"), rs.getString("nome"), rs.getString("cpf"),
                rs.getString("telefone"), rs.getString("email"));
    }
}
